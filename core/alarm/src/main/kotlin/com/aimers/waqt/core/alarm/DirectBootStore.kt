// A copy of the next booked alarms in device-protected storage, readable before the user first
// unlocks after a reboot (when Room and DataStore are still encrypted). Lets the app rebook
// Fajr after an overnight restart without waiting for an unlock (NFR-04, AT-04). Also keeps the
// outcomes of adhans delivered before that unlock, so they aren't later logged as missed.

package com.aimers.waqt.core.alarm

import android.content.Context
import android.os.UserManager
import com.aimers.waqt.core.domain.model.AdhanOutcome
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import com.aimers.waqt.core.domain.usecase.RecordAdhanOutcomeUseCase
import java.time.Instant

class DirectBootStore internal constructor(
    context: Context,
) {
    private val prefs = context.createDeviceProtectedStorageContext().getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun save(alarms: List<ScheduledAlarm>) {
        prefs.edit().putStringSet(KEY, alarms.map(::encode).toSet()).apply()
    }

    /** Keeps an outcome that can't go into the (still encrypted) adhan log yet. */
    fun savePendingOutcome(
        alarm: ScheduledAlarm,
        outcome: AdhanOutcome,
        at: Instant,
    ) {
        val entry = listOf(encode(alarm), outcome.name, at.toEpochMilli()).joinToString(SEP)
        val all = prefs.getStringSet(KEY_OUTCOMES, emptySet()).orEmpty() + entry
        prefs.edit().putStringSet(KEY_OUTCOMES, all).commit()
    }

    /** The outcomes kept while locked, oldest first; they are removed from the store. */
    fun takePendingOutcomes(): List<PendingOutcome> {
        val all = prefs.getStringSet(KEY_OUTCOMES, emptySet()).orEmpty()
        if (all.isEmpty()) return emptyList()
        prefs.edit().remove(KEY_OUTCOMES).commit()
        return all
            .mapNotNull { entry ->
                val f = entry.split(SEP)
                if (f.size != FIELDS + 2) return@mapNotNull null
                val alarm = decode(f.take(FIELDS).joinToString(SEP)) ?: return@mapNotNull null
                val outcome = AdhanOutcome.entries.firstOrNull { it.name == f[FIELDS] } ?: return@mapNotNull null
                val at = f[FIELDS + 1].toLongOrNull()?.let(Instant::ofEpochMilli) ?: return@mapNotNull null
                PendingOutcome(alarm, outcome, at)
            }.sortedBy { it.at }
    }

    fun load(): List<ScheduledAlarm> =
        prefs
            .getStringSet(KEY, emptySet())
            .orEmpty()
            .mapNotNull(::decode)
            .sortedBy { it.triggerAt }

    private fun encode(a: ScheduledAlarm) =
        listOf(
            a.id,
            a.kind.name,
            a.prayer?.name.orEmpty(),
            a.triggerAt.toEpochMilli(),
            a.sound.name,
            a.fajrVersion,
            a.playOnSilent?.toString().orEmpty(),
            a.clamped,
        ).joinToString(SEP)

    private fun decode(s: String): ScheduledAlarm? {
        val f = s.split(SEP)
        if (f.size != FIELDS) return null
        return ScheduledAlarm(
            id = f[0],
            kind = AlarmKind.entries.firstOrNull { it.name == f[1] } ?: return null,
            prayer = Prayer.entries.firstOrNull { it.name == f[2] },
            triggerAt = Instant.ofEpochMilli(f[3].toLongOrNull() ?: return null),
            sound = AdhanSound.entries.firstOrNull { it.name == f[4] } ?: AdhanSound.MAKKAH,
            fajrVersion = f[5].toBoolean(),
            playOnSilent = f[6].takeIf { it.isNotEmpty() }?.toBoolean(),
            clamped = f[7].toBoolean(),
        )
    }

    companion object {
        private const val FILE = "direct_boot_alarms"
        private const val KEY = "next"
        private const val KEY_OUTCOMES = "pending_outcomes"
        private const val SEP = "|"
        private const val FIELDS = 8

        /** False after a reboot until the user unlocks once: app storage is unreadable then. */
        fun isUserUnlocked(context: Context): Boolean = context.getSystemService(UserManager::class.java).isUserUnlocked
    }
}

/** An adhan outcome kept from before the first unlock, waiting to go into the adhan log. */
data class PendingOutcome(
    val alarm: ScheduledAlarm,
    val outcome: AdhanOutcome,
    val at: Instant,
)

/** Moves outcomes kept while locked into the adhan log; call before anything marks alarms missed. */
internal suspend fun DirectBootStore.flushPendingOutcomes(record: RecordAdhanOutcomeUseCase) {
    takePendingOutcomes().forEach { record(it.alarm, it.outcome, it.at) }
}
