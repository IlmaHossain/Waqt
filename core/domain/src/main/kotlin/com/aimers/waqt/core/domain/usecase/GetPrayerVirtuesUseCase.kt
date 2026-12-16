// Use case: one day's preferred, makruh and excuse-only times for the five prayers, by the
// user's school (FR-PT-09). Worked out on demand from the day's windows; never stored.

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.calculation.PrayerTimeCalculator
import com.aimers.waqt.core.domain.calculation.PrayerTimesUnavailableException
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.DailyPrayerTimes
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.Madhab
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.PrayerVirtue
import com.aimers.waqt.core.domain.model.VirtueBoundary
import com.aimers.waqt.core.domain.model.VirtueMarker
import com.aimers.waqt.core.domain.model.VirtueRules
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/**
 * The [PrayerVirtue] of each obligatory prayer for the day in [DailyPrayerTimes], using the
 * school in `settings.madhab` and the rules in [VirtueRules] (FR-PT-09).
 *
 * A boundary that can't be worked out (the sun never reaches the angle) or that falls outside
 * its prayer's window is left out, so the UI never shows a wrong time.
 */
class GetPrayerVirtuesUseCase
    @Inject
    constructor(
        private val calculator: PrayerTimeCalculator,
    ) {
        operator fun invoke(
            times: DailyPrayerTimes,
            location: GeoLocation,
            settings: CalculationSettings,
        ): List<PrayerVirtue> {
            val context = Context(times, location, settings)
            return Prayer.obligatory.map { prayer ->
                val window = times[prayer]
                val markers =
                    VirtueRules
                        .rulesFor(settings.madhab, prayer)
                        .mapNotNull { rule ->
                            context
                                .instantOf(rule.boundary)
                                ?.takeIf { it.isAfter(window.start) && it.isBefore(window.end) }
                                ?.let { VirtueMarker(rule.kind, it, rule.boundary, rule.needsScholarReview) }
                        }.sortedBy { it.at }
                PrayerVirtue(prayer, markers)
            }
        }

        private inner class Context(
            private val times: DailyPrayerTimes,
            private val location: GeoLocation,
            private val settings: CalculationSettings,
        ) {
            private val sunset: Instant get() = times[Prayer.MAGHRIB].start
            private val nextFajr: Instant get() = times[Prayer.ISHA].end

            fun instantOf(boundary: VirtueBoundary): Instant? =
                when (boundary) {
                    is VirtueBoundary.SunAltitudeBeforeSunset ->
                        calculator.timeAtSunAltitude(times.date, location, boundary.degrees, afternoon = true)
                    is VirtueBoundary.SunAltitudeAfterSunset ->
                        calculator.timeAtSunAltitude(times.date, location, boundary.degrees, afternoon = true)
                    is VirtueBoundary.MinutesBeforeSunrise ->
                        times[Prayer.SUNRISE].start.minus(Duration.ofMinutes(boundary.minutes))
                    is VirtueBoundary.MinutesAfterSunset -> sunset.plus(Duration.ofMinutes(boundary.minutes))
                    is VirtueBoundary.MinutesBeforeNextFajr -> nextFajr.minus(Duration.ofMinutes(boundary.minutes))
                    is VirtueBoundary.NightFraction -> {
                        val night = Duration.between(sunset, nextFajr)
                        sunset.plus(
                            night.multipliedBy(boundary.numerator.toLong()).dividedBy(boundary.denominator.toLong()),
                        )
                    }
                    VirtueBoundary.DoubleShadow -> doubleShadowAsr()
                }

            private fun doubleShadowAsr(): Instant? =
                try {
                    calculator
                        .calculate(times.date, location, settings.copy(madhab = Madhab.HANAFI))[Prayer.ASR]
                } catch (_: PrayerTimesUnavailableException) {
                    null
                }
        }
    }
