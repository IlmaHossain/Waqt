// PrayerTimeCalculator implemented with the adhan2 library. This is the only file that
// imports adhan2; swap the engine by replacing this class.

package com.aimers.waqt.core.domain.calculation

import com.aimers.waqt.core.domain.model.CalculationMethod
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.HighLatitudeRule
import com.aimers.waqt.core.domain.model.Prayer
import com.batoulapps.adhan2.CalculationParameters
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.PrayerAdjustments
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.data.DateComponents
import com.batoulapps.adhan2.internal.SolarTime
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import javax.inject.Inject
import kotlin.math.roundToLong
import com.batoulapps.adhan2.CalculationMethod as AdhanMethod
import com.batoulapps.adhan2.HighLatitudeRule as AdhanHighLatitudeRule
import com.batoulapps.adhan2.Madhab as AdhanMadhab
import kotlin.time.Instant as KotlinInstant

/**
 * [PrayerTimeCalculator] backed by the adhan2 library (Batoul Apps). adhan2 types stay
 * inside this file; the rest of the app only sees `java.time` and domain types.
 */
class AdhanPrayerTimeCalculator
    @Inject
    constructor() : PrayerTimeCalculator {
        override fun calculate(
            date: LocalDate,
            location: GeoLocation,
            settings: CalculationSettings,
        ): Map<Prayer, Instant> {
            val times =
                try {
                    PrayerTimes(
                        coordinates = Coordinates(location.latitude, location.longitude),
                        dateComponents = DateComponents(date.year, date.monthValue, date.dayOfMonth),
                        calculationParameters = settings.toParameters(location.latitude),
                    )
                } catch (e: IllegalStateException) {
                    throw PrayerTimesUnavailableException(date, location, e)
                }
            return mapOf(
                Prayer.FAJR to times.fajr.toJava(),
                Prayer.SUNRISE to times.sunrise.toJava(),
                Prayer.DHUHR to times.dhuhr.toJava(),
                Prayer.ASR to times.asr.toJava(),
                Prayer.MAGHRIB to times.maghrib.toJava(),
                Prayer.ISHA to times.isha.toJava(),
            )
        }

        override fun timeAtSunAltitude(
            date: LocalDate,
            location: GeoLocation,
            altitudeDegrees: Double,
            afternoon: Boolean,
        ): Instant? {
            val hours =
                SolarTime(
                    DateComponents(date.year, date.monthValue, date.dayOfMonth),
                    Coordinates(location.latitude, location.longitude),
                ).timeForSolarAngle(altitudeDegrees, afternoon)
            if (hours.isNaN() || hours.isInfinite()) return null
            // adhan2 counts hours from 00:00 UTC of the date, as it does for the prayer times.
            return date
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .plusMillis((hours * MILLIS_PER_HOUR).roundToLong())
        }

        private fun CalculationSettings.toParameters(latitude: Double): CalculationParameters {
            val base =
                when (method) {
                    CalculationMethod.KARACHI -> AdhanMethod.KARACHI.parameters
                    CalculationMethod.MUSLIM_WORLD_LEAGUE -> AdhanMethod.MUSLIM_WORLD_LEAGUE.parameters
                    CalculationMethod.NORTH_AMERICA -> AdhanMethod.NORTH_AMERICA.parameters
                    CalculationMethod.UMM_AL_QURA -> AdhanMethod.UMM_AL_QURA.parameters
                    CalculationMethod.EGYPTIAN -> AdhanMethod.EGYPTIAN.parameters
                    CalculationMethod.DUBAI -> AdhanMethod.DUBAI.parameters
                    CalculationMethod.QATAR -> AdhanMethod.QATAR.parameters
                    CalculationMethod.KUWAIT -> AdhanMethod.KUWAIT.parameters
                    CalculationMethod.SINGAPORE -> AdhanMethod.SINGAPORE.parameters
                    CalculationMethod.TURKEY -> AdhanMethod.TURKEY.parameters
                    CalculationMethod.MOONSIGHTING_COMMITTEE -> AdhanMethod.MOON_SIGHTING_COMMITTEE.parameters
                    CalculationMethod.CUSTOM ->
                        AdhanMethod.OTHER.parameters.copy(
                            fajrAngle = customFajrAngle,
                            ishaAngle = customIshaAngle,
                        )
                }
            val rule = highLatitudeRule ?: HighLatitudeRule.automaticFor(latitude)
            return base.copy(
                madhab =
                    if (madhab.asrShadowFactor == 2) AdhanMadhab.HANAFI else AdhanMadhab.SHAFI,
                highLatitudeRule =
                    when (rule) {
                        HighLatitudeRule.MIDDLE_OF_THE_NIGHT -> AdhanHighLatitudeRule.MIDDLE_OF_THE_NIGHT
                        HighLatitudeRule.SEVENTH_OF_THE_NIGHT -> AdhanHighLatitudeRule.SEVENTH_OF_THE_NIGHT
                        HighLatitudeRule.TWILIGHT_ANGLE -> AdhanHighLatitudeRule.TWILIGHT_ANGLE
                    },
                prayerAdjustments =
                    PrayerAdjustments(
                        fajr = adjustmentFor(Prayer.FAJR),
                        sunrise = adjustmentFor(Prayer.SUNRISE),
                        dhuhr = adjustmentFor(Prayer.DHUHR),
                        asr = adjustmentFor(Prayer.ASR),
                        maghrib = adjustmentFor(Prayer.MAGHRIB),
                        isha = adjustmentFor(Prayer.ISHA),
                    ),
            )
        }

        private fun KotlinInstant.toJava(): Instant = Instant.ofEpochSecond(epochSeconds, nanosecondsOfSecond.toLong())

        private companion object {
            const val MILLIS_PER_HOUR = 3_600_000.0
        }
    }
