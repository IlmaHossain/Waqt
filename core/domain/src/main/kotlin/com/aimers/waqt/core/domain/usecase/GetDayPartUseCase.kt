// Use case: which part of the day (ভোর … রাত) an instant falls in at a location, by that date's
// prayer times (FR-LANG-03, FR-PT-07). Times are calculated on demand and cached briefly, because
// one screen formats many times from the same day.

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.calculation.PrayerTimesUnavailableException
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.DailyPrayerTimes
import com.aimers.waqt.core.domain.model.DayPart
import com.aimers.waqt.core.domain.model.GeoLocation
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

/**
 * The [DayPart] of an instant at [GeoLocation], using the prayer windows of the instant's local
 * date in the location's zone. Returns `null` when that day's times can't be calculated (polar
 * day or night), so callers can fall back to clock-hour words.
 */
class GetDayPartUseCase
    @Inject
    constructor(
        private val getPrayerTimesForDate: GetPrayerTimesForDateUseCase,
    ) {
        private data class Key(
            val date: LocalDate,
            val location: GeoLocation,
            val settings: CalculationSettings,
        )

        /** A few recent days (a screen shows today, tomorrow and sometimes a month). */
        private val cache =
            object : LinkedHashMap<Key, DailyPrayerTimes?>(CACHE_SIZE, LOAD_FACTOR, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Key, DailyPrayerTimes?>) =
                    size > CACHE_SIZE
            }

        operator fun invoke(
            instant: Instant,
            location: GeoLocation,
            settings: CalculationSettings,
        ): DayPart? {
            val key = Key(instant.atZone(location.zoneId).toLocalDate(), location, settings)
            val times =
                synchronized(cache) {
                    if (cache.containsKey(key)) {
                        cache[key]
                    } else {
                        calculate(key).also { cache[key] = it }
                    }
                }
            return times?.let { DayPart.at(instant, it) }
        }

        private fun calculate(key: Key): DailyPrayerTimes? =
            try {
                getPrayerTimesForDate(key.date, key.location, key.settings)
            } catch (_: PrayerTimesUnavailableException) {
                null
            }

        private companion object {
            const val CACHE_SIZE = 40
            const val LOAD_FACTOR = 0.75f
        }
    }
