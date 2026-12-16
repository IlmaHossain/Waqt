// Everything the Home screen shows, recomputed every second by ObserveTodayUseCase:
// today's windows, current/next prayer with countdown, Hijri date, reminder info and, during
// Ramadan, Sehri and Iftar times.

package com.aimers.waqt.core.domain.model

import java.time.Instant

/**
 * @property now the instant this state was computed for.
 * @property times today's windows in the location's zone.
 * @property reminders one entry per prayer: its rule and, when enabled, today's resolved time.
 */
data class TodayState(
    val now: Instant,
    val location: GeoLocation,
    val times: DailyPrayerTimes,
    val moment: PrayerMoment,
    val hijriDate: HijriDate,
    val reminders: Map<Prayer, PrayerReminder>,
    /** Preferred / makruh / excuse-only times of each obligatory prayer, by school (FR-PT-09). */
    val virtues: Map<Prayer, PrayerVirtue> = emptyMap(),
    /** Set while the (Maghrib-aware) Hijri month is Ramadan (FR-HOME-08). */
    val ramadan: RamadanTimes? = null,
) {
    /** Dhuhr is labelled Jumu'ah on Fridays in the location's zone (FR-HOME-05). */
    val isJumuah: Boolean get() = times.isFriday
}

/**
 * @property resolved today's firing time, or `null` when the reminder is off.
 * @property isCustom true when the trigger is not "at start", so Home shows the time (FR-HOME-04).
 */
data class PrayerReminder(
    val rule: ReminderRule,
    val resolved: ResolvedReminder?,
) {
    val isCustom: Boolean get() = rule.trigger != ReminderTrigger.AtStart
}
