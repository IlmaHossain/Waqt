// Use cases for the calendar and monthly timetable: the month grid with Hijri dates and events
// (FR-CAL-01…05), upcoming events, and a whole month of prayer times (FR-HOME-06, NFR-07).

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.calculation.PrayerTimeCalculator
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.CalendarDay
import com.aimers.waqt.core.domain.model.DailyPrayerTimes
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.HijriDate
import com.aimers.waqt.core.domain.model.IslamicEvent
import com.aimers.waqt.core.domain.model.MonthCalendar
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.PrayerWindow
import com.aimers.waqt.core.domain.model.UpcomingEvent
import java.time.DateTimeException
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import javax.inject.Inject

/** Civil-date Hijri mapping plus the user offset; `null` outside the Umm al-Qura table. */
fun hijriFor(
    date: LocalDate,
    offsetDays: Int,
): HijriDate? =
    try {
        val h = HijrahDate.from(date.plusDays(offsetDays.toLong()))
        HijriDate(h.get(ChronoField.YEAR), h.get(ChronoField.MONTH_OF_YEAR), h.get(ChronoField.DAY_OF_MONTH))
    } catch (e: DateTimeException) {
        null
    }

class GetMonthCalendarUseCase
    @Inject
    constructor() {
        /**
         * @param weekStart first column of the grid: Saturday in both languages, as in Bangladesh
         *   (owner decision D14, 15 Dec 2026).
         */
        operator fun invoke(
            month: YearMonth,
            hijriOffsetDays: Int,
            weekStart: DayOfWeek = DayOfWeek.SATURDAY,
        ): MonthCalendar {
            require(hijriOffsetDays in AppPreferences.HIJRI_OFFSET_RANGE)
            val days =
                (1..month.lengthOfMonth()).map { day ->
                    val date = month.atDay(day)
                    val hijri = hijriFor(date, hijriOffsetDays)
                    val tomorrow = hijriFor(date.plusDays(1), hijriOffsetDays)
                    CalendarDay(
                        date,
                        hijri,
                        hijri?.let(IslamicEvent::on).orEmpty(),
                        tonight = tomorrow?.let(IslamicEvent::on).orEmpty().filter { it.isNight },
                    )
                }
            val leading = (month.atDay(1).dayOfWeek.value - weekStart.value + 7) % 7
            return MonthCalendar(month, weekStart, leading, days)
        }
    }

class GetUpcomingEventsUseCase
    @Inject
    constructor() {
        /** The next [count] events on or after [from], looking up to [horizonDays] ahead. */
        operator fun invoke(
            from: LocalDate,
            hijriOffsetDays: Int,
            count: Int = 3,
            horizonDays: Long = 400,
        ): List<UpcomingEvent> =
            generateSequence(from) { it.plusDays(1) }
                .take(horizonDays.toInt())
                .flatMap { date ->
                    hijriFor(date, hijriOffsetDays)
                        ?.let { h ->
                            IslamicEvent.on(h).map { UpcomingEvent(date, h, it) }
                        }.orEmpty()
                }.take(count)
                .toList()
    }

/**
 * Prayer windows for every day of [month] (FR-HOME-06). Each day's calculation is reused for the
 * previous day's Isha end, so a month costs n + 1 calculations instead of 2n (NFR-07).
 */
class GetMonthPrayerTimesUseCase
    @Inject
    constructor(
        private val calculator: PrayerTimeCalculator,
    ) {
        operator fun invoke(
            month: YearMonth,
            location: GeoLocation,
            settings: CalculationSettings,
        ): List<DailyPrayerTimes> {
            val starts =
                (0..month.lengthOfMonth()).map {
                    calculator.calculate(month.atDay(1).plusDays(it.toLong()), location, settings)
                }
            return (0 until month.lengthOfMonth()).map { i ->
                val today = starts[i]
                val windows =
                    Prayer.entries.map { prayer ->
                        val end =
                            if (prayer ==
                                Prayer.ISHA
                            ) {
                                starts[i + 1].getValue(Prayer.FAJR)
                            } else {
                                today.getValue(
                                    Prayer.entries[
                                        prayer.ordinal +
                                            1,
                                    ],
                                )
                            }
                        PrayerWindow(prayer, today.getValue(prayer), end)
                    }
                DailyPrayerTimes(month.atDay(i + 1), location.zoneId, windows)
            }
        }
    }
