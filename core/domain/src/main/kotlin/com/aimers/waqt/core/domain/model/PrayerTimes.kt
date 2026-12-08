// Calculated prayer times: a single prayer's window (start–end), one day's windows, and
// PrayerMoment (current prayer, next prayer, time left) for the Home hero.

package com.aimers.waqt.core.domain.model

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One prayer's time range: [start] inclusive, [end] exclusive (FR-PT-06). */
data class PrayerWindow(
    val prayer: Prayer,
    val start: Instant,
    val end: Instant,
) {
    init {
        require(end.isAfter(start)) { "$prayer window must end after it starts ($start..$end)" }
    }

    val duration: Duration get() = Duration.between(start, end)

    operator fun contains(instant: Instant): Boolean = !instant.isBefore(start) && instant.isBefore(end)
}

/**
 * Prayer windows for one local [date] at a location, in daily order (Fajr … Isha).
 * Calculated on demand and never stored.
 */
data class DailyPrayerTimes(
    val date: LocalDate,
    val zoneId: ZoneId,
    val windows: List<PrayerWindow>,
) {
    init {
        require(windows.map { it.prayer } == Prayer.entries) { "Expected one window per prayer, in order" }
    }

    operator fun get(prayer: Prayer): PrayerWindow = windows[prayer.ordinal]

    /** [date] is already the local date at the location, so this is Friday there (FR-HOME-05). */
    val isFriday: Boolean get() = date.dayOfWeek == java.time.DayOfWeek.FRIDAY
}

/**
 * Where "now" sits in the prayer day.
 *
 * @property current the obligatory prayer whose window contains now, or `null`
 *   between sunrise and Dhuhr (no prayer is due).
 * @property next the next obligatory prayer to start (may be tomorrow's Fajr).
 * @property timeUntilNext time from now until [next] starts.
 */
data class PrayerMoment(
    val current: PrayerWindow?,
    val next: PrayerWindow,
    val timeUntilNext: Duration,
)
