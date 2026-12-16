// Calendar models (FR-CAL-01…06): Islamic events by Hijri date, a month grid of Gregorian days
// with their Hijri dates, and upcoming events.

package com.aimers.waqt.core.domain.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

/**
 * Islamic events by Hijri month and day (FR-CAL-05). All are subject to moon sighting.
 *
 * Night events ([isNight]) are listed on their Hijri date, as Islamic Foundation Bangladesh's
 * official list does (e.g. Shab-e-Barat 15 Sha'ban 1448 = 24 Jan 2027). The night itself begins
 * at Maghrib the evening before, so that day is marked "tonight" (see [CalendarDay.tonight]).
 */
enum class IslamicEvent(
    val hijriMonth: Int,
    val hijriDay: Int,
    /** Observed in the night that begins the evening before [hijriDay]. */
    val isNight: Boolean = false,
) {
    ISLAMIC_NEW_YEAR(1, 1),
    ASHURA(1, 10),
    MAWLID(3, 12),
    SACRED_MONTH_RAJAB(7, 1),
    SHAB_E_MIRAJ(7, 27, isNight = true),
    SHAB_E_BARAT(8, 15, isNight = true),
    RAMADAN_BEGINS(9, 1),
    SHAB_E_QADR(9, 27, isNight = true),
    EID_UL_FITR(10, 1),
    DAY_OF_ARAFAH(12, 9),
    EID_UL_ADHA(12, 10),
    ;

    companion object {
        fun on(date: HijriDate): List<IslamicEvent> =
            entries.filter {
                it.hijriMonth == date.month &&
                    it.hijriDay == date.day
            }
    }
}

/**
 * One day in the month grid.
 * @property hijri the civil-date Hijri mapping plus the user offset; `null` outside the Umm
 *   al-Qura table's range. (Only the "current" Hijri date, e.g. on Home, advances at Maghrib.)
 */
data class CalendarDay(
    val date: LocalDate,
    val hijri: HijriDate?,
    val events: List<IslamicEvent>,
    /** Night events whose night begins this evening at Maghrib (their Hijri date is tomorrow). */
    val tonight: List<IslamicEvent> = emptyList(),
) {
    val isFriday: Boolean get() = date.dayOfWeek == DayOfWeek.FRIDAY
}

/**
 * @property leadingBlanks empty cells before the 1st, for a week starting on [weekStart].
 * @property firstHijri / [lastHijri] the Hijri dates of the first and last day, for the header
 *   ("Jumada al-Akhirah – Rajab 1448 AH").
 */
data class MonthCalendar(
    val month: YearMonth,
    val weekStart: DayOfWeek,
    val leadingBlanks: Int,
    val days: List<CalendarDay>,
) {
    val firstHijri: HijriDate? get() = days.firstOrNull()?.hijri
    val lastHijri: HijriDate? get() = days.lastOrNull()?.hijri
}

data class UpcomingEvent(
    val date: LocalDate,
    val hijri: HijriDate,
    val event: IslamicEvent,
) {
    /** For a night event, the evening its night begins (the day before [date]). */
    val nightBegins: LocalDate? get() = if (event.isNight) date.minusDays(1) else null
}

/** Sehri ends at the next Fajr, Iftar is the next Maghrib (FR-HOME-08). */
data class RamadanTimes(
    val sehriEnds: Instant,
    val iftar: Instant,
)
