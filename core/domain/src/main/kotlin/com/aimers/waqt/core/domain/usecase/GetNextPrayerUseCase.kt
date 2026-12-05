// Use case: find the current and next prayer and the time until the next one, using an
// injected Clock. Drives the Home hero and countdown.

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.PrayerMoment
import java.time.Clock
import java.time.Duration
import javax.inject.Inject

/**
 * Current and next obligatory prayer at the [clock]'s current instant, for the Home hero.
 *
 * "Today" is the date in the location's zone, not the device's (FR-PT-07). Before Fajr the
 * current prayer is yesterday's Isha; after Isha starts the next prayer is tomorrow's Fajr.
 */
class GetNextPrayerUseCase @Inject constructor(
    private val getPrayerTimesForDate: GetPrayerTimesForDateUseCase,
    private val clock: Clock,
) {
    operator fun invoke(location: GeoLocation, settings: CalculationSettings): PrayerMoment {
        val now = clock.instant()
        val today = now.atZone(location.zoneId).toLocalDate()

        val windows = listOf(today.minusDays(1), today, today.plusDays(1))
            .flatMap { getPrayerTimesForDate(it, location, settings).windows }
            .filter { it.prayer.isObligatory }

        val current = windows.lastOrNull { now in it }
        val next = windows.first { it.start.isAfter(now) }
        return PrayerMoment(
            current = current,
            next = next,
            timeUntilNext = Duration.between(now, next.start),
        )
    }
}
