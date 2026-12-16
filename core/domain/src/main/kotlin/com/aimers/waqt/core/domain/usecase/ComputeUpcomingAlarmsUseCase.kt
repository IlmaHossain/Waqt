// Use case: the next alarms to book. Resolves every enabled rule against each day's prayer
// window (clamped, FR-ADH-04) plus early heads-ups (FR-ADH-05), from yesterday (Isha may still
// be open after midnight) to two days ahead, and keeps the soonest few.

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.calculation.PrayerTimesUnavailableException
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

class ComputeUpcomingAlarmsUseCase
    @Inject
    constructor(
        private val getPrayerTimesForDate: GetPrayerTimesForDateUseCase,
        private val resolveReminderTime: ResolveReminderTimeUseCase,
    ) {
        /**
         * @param exclude ids that must not be booked again, e.g. the alarm that is firing right now.
         * @return up to [count] alarms strictly after [now], soonest first.
         */
        operator fun invoke(
            now: Instant,
            location: GeoLocation,
            settings: CalculationSettings,
            rules: List<ReminderRule>,
            count: Int = DEFAULT_COUNT,
            exclude: Set<String> = emptySet(),
        ): List<ScheduledAlarm> {
            val enabled = rules.filter { it.enabled }
            if (enabled.isEmpty()) return emptyList()
            val today = now.atZone(location.zoneId).toLocalDate()

            val candidates =
                (-1L..2L).flatMap { offset ->
                    val times =
                        try {
                            getPrayerTimesForDate(today.plusDays(offset), location, settings)
                        } catch (e: PrayerTimesUnavailableException) {
                            return@flatMap emptyList()
                        }
                    enabled.flatMap { rule ->
                        val window = times[rule.prayer]
                        val resolved = resolveReminderTime(window, rule, location.zoneId)
                        val adhan =
                            ScheduledAlarm(
                                id = ScheduledAlarm.idFor(AlarmKind.ADHAN, rule.prayer, window.start),
                                kind = AlarmKind.ADHAN,
                                prayer = rule.prayer,
                                triggerAt = resolved.triggerAt,
                                sound = rule.sound,
                                fajrVersion = rule.prayer == Prayer.FAJR,
                                playOnSilent = null, // per-prayer override deferred to v1.1 (FR-ADH-17)
                                clamped = resolved.wasClamped,
                            )
                        val heads =
                            rule.preReminderMinutes?.let { minutes ->
                                ScheduledAlarm(
                                    id = ScheduledAlarm.idFor(AlarmKind.PRE_REMINDER, rule.prayer, window.start),
                                    kind = AlarmKind.PRE_REMINDER,
                                    prayer = rule.prayer,
                                    triggerAt = window.start.minus(Duration.ofMinutes(minutes.toLong())),
                                    sound = rule.sound,
                                    fajrVersion = false,
                                    playOnSilent = null, // per-prayer override deferred to v1.1 (FR-ADH-17)
                                )
                            }
                        listOfNotNull(adhan, heads)
                    }
                }
            return candidates
                .filter { it.triggerAt.isAfter(now) && it.id !in exclude }
                .distinctBy { it.id }
                .sortedBy { it.triggerAt }
                .take(count)
        }

        companion object {
            /** Keep only the next 1–2 alarms booked (CLAUDE.md "Scheduling"). */
            const val DEFAULT_COUNT = 2
        }
    }
