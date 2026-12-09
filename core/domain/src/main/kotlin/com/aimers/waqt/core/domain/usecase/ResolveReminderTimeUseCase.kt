// Use case: turn a stored reminder rule into the exact instant to fire on a given day,
// keeping it inside the prayer window (FR-ADH-02, FR-ADH-04).

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.model.PrayerWindow
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.model.ReminderTrigger
import com.aimers.waqt.core.domain.model.ResolvedReminder
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject

/**
 * Turns a stored [ReminderRule] into a firing instant for one day's [PrayerWindow] (FR-ADH-02).
 *
 * The result always lies in `[start, end − 1 min]`; if the raw time falls outside, it is
 * clamped and [ResolvedReminder.wasClamped] is set so the editor can warn (FR-ADH-04).
 */
class ResolveReminderTimeUseCase
    @Inject
    constructor() {
        operator fun invoke(
            window: PrayerWindow,
            rule: ReminderRule,
            zone: ZoneId,
        ): ResolvedReminder {
            val raw =
                when (val trigger = rule.trigger) {
                    ReminderTrigger.AtStart -> window.start
                    is ReminderTrigger.AfterStart -> window.start.plus(Duration.ofMinutes(trigger.minutes.toLong()))
                    is ReminderTrigger.BeforeEnd -> window.end.minus(Duration.ofMinutes(trigger.minutes.toLong()))
                    is ReminderTrigger.ExactTime -> exactTimeInWindow(window, trigger, zone)
                }
            val latest = maxOf(window.start, window.end.minus(LAST_MINUTE))
            val resolved = raw.coerceIn(window.start, latest)
            return ResolvedReminder(prayer = window.prayer, triggerAt = resolved, wasClamped = resolved != raw)
        }

        /**
         * The clock time on the window's start date, or on the next date when that is earlier
         * than the start. This keeps e.g. 00:30 inside an Isha window that crosses midnight.
         */
        private fun exactTimeInWindow(
            window: PrayerWindow,
            trigger: ReminderTrigger.ExactTime,
            zone: ZoneId,
        ): Instant {
            val startLocal = window.start.atZone(zone)
            val sameDay = startLocal.with(trigger.time).toInstant()
            if (!sameDay.isBefore(window.start)) return sameDay
            val nextDay = startLocal.plusDays(1).with(trigger.time).toInstant()
            return if (nextDay.isBefore(window.end)) nextDay else sameDay
        }

        private companion object {
            val LAST_MINUTE: Duration = Duration.ofMinutes(1)
        }
    }
