// Interface for the astronomical engine that turns a date + location + settings into
// the six start times. Use cases depend on this, not on a specific library.

package com.aimers.waqt.core.domain.calculation

import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.Prayer
import java.time.Instant
import java.time.LocalDate

/** Astronomical engine port: start instants of the six times for one local date (FR-PT-01). */
interface PrayerTimeCalculator {
    /**
     * @return a start instant for every [Prayer], rounded to the minute.
     * @throws PrayerTimesUnavailableException if the sun never reaches the needed angle (polar day/night).
     */
    fun calculate(
        date: LocalDate,
        location: GeoLocation,
        settings: CalculationSettings,
    ): Map<Prayer, Instant>

    /**
     * When the sun's centre reaches [altitudeDegrees] (geometric, negative below the horizon) on
     * [date] at [location], after solar noon if [afternoon], else before it. Used for the
     * makruh boundaries (FR-PT-09).
     * @return `null` if the sun never reaches that altitude that day (high latitudes).
     */
    fun timeAtSunAltitude(
        date: LocalDate,
        location: GeoLocation,
        altitudeDegrees: Double,
        afternoon: Boolean,
    ): Instant?
}

class PrayerTimesUnavailableException(
    val date: LocalDate,
    val location: GeoLocation,
    cause: Throwable? = null,
) : IllegalStateException(
        "Prayer times cannot be calculated for $date at (${location.latitude}, ${location.longitude})",
        cause,
    )
