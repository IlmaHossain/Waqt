// Use case: the Hijri date at a moment and place. Umm al-Qura (java.time HijrahDate) plus
// the user's −2…+2 day offset; the Hijri day starts at Maghrib, not at midnight.

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.DailyPrayerTimes
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.HijriDate
import com.aimers.waqt.core.domain.model.Prayer
import java.time.Instant
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import javax.inject.Inject

class GetHijriDateUseCase
    @Inject
    constructor(
        private val getPrayerTimesForDate: GetPrayerTimesForDateUseCase,
    ) {
        operator fun invoke(
            now: Instant,
            location: GeoLocation,
            settings: CalculationSettings,
            offsetDays: Int,
        ): HijriDate {
            val localDate = now.atZone(location.zoneId).toLocalDate()
            return invoke(now, getPrayerTimesForDate(localDate, location, settings), offsetDays)
        }

        /** Same, reusing already-calculated [today] times for the local date of [now]. */
        operator fun invoke(
            now: Instant,
            today: DailyPrayerTimes,
            offsetDays: Int,
        ): HijriDate {
            require(
                offsetDays in AppPreferences.HIJRI_OFFSET_RANGE,
            ) { "offset must be in ${AppPreferences.HIJRI_OFFSET_RANGE}" }
            val afterMaghrib = !now.isBefore(today[Prayer.MAGHRIB].start)
            val gregorian =
                today.date
                    .plusDays(if (afterMaghrib) 1 else 0)
                    .plusDays(offsetDays.toLong())
            val hijrah = HijrahDate.from(gregorian)
            return HijriDate(
                year = hijrah.get(ChronoField.YEAR),
                month = hijrah.get(ChronoField.MONTH_OF_YEAR),
                day = hijrah.get(ChronoField.DAY_OF_MONTH),
            )
        }
    }
