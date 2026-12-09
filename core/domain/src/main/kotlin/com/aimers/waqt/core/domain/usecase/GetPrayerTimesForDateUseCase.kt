// Use cases: calculate one day's prayer windows (start and end for each prayer) for a
// location, for a given date or for today. Times are always calculated on demand, never stored.

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.calculation.PrayerTimeCalculator
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.DailyPrayerTimes
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.PrayerWindow
import java.time.LocalDate
import javax.inject.Inject

/**
 * Prayer windows for one local date at a location (FR-PT-01, FR-PT-06, FR-PT-07).
 *
 * Ends: Fajr → Sunrise, Sunrise → Dhuhr, Dhuhr → Asr, Asr → Maghrib, Maghrib → Isha,
 * Isha → next day's Fajr.
 */
class GetPrayerTimesForDateUseCase
    @Inject
    constructor(
        private val calculator: PrayerTimeCalculator,
    ) {
        operator fun invoke(
            date: LocalDate,
            location: GeoLocation,
            settings: CalculationSettings,
        ): DailyPrayerTimes {
            val today = calculator.calculate(date, location, settings)
            val nextFajr = calculator.calculate(date.plusDays(1), location, settings).getValue(Prayer.FAJR)

            val windows =
                Prayer.entries.map { prayer ->
                    val start = today.getValue(prayer)
                    val end =
                        if (prayer ==
                            Prayer.ISHA
                        ) {
                            nextFajr
                        } else {
                            today.getValue(Prayer.entries[prayer.ordinal + 1])
                        }
                    PrayerWindow(prayer, start, end)
                }
            return DailyPrayerTimes(date = date, zoneId = location.zoneId, windows = windows)
        }
    }

/** Today's windows at a location, where "today" is the date in the location's zone (FR-PT-07). */
class GetTodayPrayerTimesUseCase
    @Inject
    constructor(
        private val getPrayerTimesForDate: GetPrayerTimesForDateUseCase,
        private val clock: java.time.Clock,
    ) {
        operator fun invoke(
            location: GeoLocation,
            settings: CalculationSettings,
        ): DailyPrayerTimes =
            getPrayerTimesForDate(clock.instant().atZone(location.zoneId).toLocalDate(), location, settings)
    }
