// Reminder rules stored in Room's `reminder_rule` table. Missing rows are seeded from
// DefaultReminderRules (FR-ADH-14) the first time the rules are read, so the adhan works
// without the user setting anything.

package com.aimers.waqt.core.data.repository

import com.aimers.waqt.core.database.reminder.ReminderRuleDao
import com.aimers.waqt.core.database.reminder.ReminderRuleEntity
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.DefaultReminderRules
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.model.ReminderTrigger
import com.aimers.waqt.core.domain.repository.ReminderRuleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import java.time.LocalTime
import javax.inject.Inject

class RoomReminderRuleRepository
    @Inject
    constructor(
        private val dao: ReminderRuleDao,
    ) : ReminderRuleRepository {
        override val rules: Flow<List<ReminderRule>> =
            dao
                .observeAll()
                .onStart { dao.insertMissing(DefaultReminderRules.all.map { it.toEntity() }) }
                .map { entities ->
                    val byPrayer = entities.mapNotNull { it.toDomain() }.associateBy { it.prayer }
                    Prayer.entries.map { byPrayer[it] ?: DefaultReminderRules.forPrayer(it) }
                }

        override suspend fun save(rule: ReminderRule) = dao.upsert(rule.toEntity())

        override suspend fun setEnabled(
            prayer: Prayer,
            enabled: Boolean,
        ) {
            dao.insertMissing(DefaultReminderRules.all.map { it.toEntity() })
            dao.setEnabled(prayer.name, enabled)
        }
    }

private const val MINUTES_PER_HOUR = 60

internal fun ReminderRule.toEntity(): ReminderRuleEntity {
    val (type, value) =
        when (val t = trigger) {
            ReminderTrigger.AtStart -> "AT_START" to null
            is ReminderTrigger.AfterStart -> "AFTER_START" to t.minutes
            is ReminderTrigger.BeforeEnd -> "BEFORE_END" to t.minutes
            is ReminderTrigger.ExactTime -> "EXACT_TIME" to t.time.hour * MINUTES_PER_HOUR + t.time.minute
        }
    // The play_on_silent column stays for v1.1's per-prayer override; v1.0 writes null (FR-ADH-17).
    return ReminderRuleEntity(prayer.name, enabled, type, value, sound.name, preReminderMinutes, playOnSilent = null)
}

internal fun ReminderRuleEntity.toDomain(): ReminderRule? {
    val prayer = Prayer.entries.firstOrNull { it.name == this.prayer } ?: return null
    val trigger =
        when (triggerType) {
            "AFTER_START" -> triggerValue?.let { ReminderTrigger.AfterStart(it.coerceAtLeast(0)) }
            "BEFORE_END" -> triggerValue?.let { ReminderTrigger.BeforeEnd(it.coerceAtLeast(0)) }
            "EXACT_TIME" ->
                triggerValue?.let {
                    ReminderTrigger.ExactTime(LocalTime.of((it / MINUTES_PER_HOUR) % 24, it % MINUTES_PER_HOUR))
                }
            else -> ReminderTrigger.AtStart
        } ?: ReminderTrigger.AtStart
    return ReminderRule(
        prayer = prayer,
        enabled = enabled,
        trigger = trigger,
        sound =
            (AdhanSound.entries.firstOrNull { it.name == sound } ?: DefaultReminderRules.forPrayer(prayer).sound)
                // A voice without its own licensed recording yet plays as the recorded one (FR-ADH-06).
                .let { if (it.isFullAdhan && it !in AdhanSound.recordedAdhans) AdhanSound.MAKKAH else it },
        preReminderMinutes = preReminderMinutes?.takeIf { it in ReminderRule.PRE_REMINDER_RANGE },
    )
}
