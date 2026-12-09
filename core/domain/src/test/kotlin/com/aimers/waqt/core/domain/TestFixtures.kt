// Shared test data: the Dhaka location and time zone, Karachi + Hanafi/Shafi'i settings,
// and helpers to build use cases and Dhaka-local instants.

package com.aimers.waqt.core.domain

import com.aimers.waqt.core.domain.calculation.AdhanPrayerTimeCalculator
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.LocalizedName
import com.aimers.waqt.core.domain.model.Madhab
import com.aimers.waqt.core.domain.usecase.GetPrayerTimesForDateUseCase
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

val DHAKA_ZONE: ZoneId = ZoneId.of("Asia/Dhaka")
val DHAKA =
    GeoLocation(
        latitude = 23.8103,
        longitude = 90.4125,
        zoneId = DHAKA_ZONE,
        name = LocalizedName("Dhaka", "ঢাকা"),
        countryCode = "BD",
    )

/** Bangladesh defaults: Karachi + Hanafi. */
val KARACHI_HANAFI = CalculationSettings()
val KARACHI_SHAFI = CalculationSettings(madhab = Madhab.SHAFI)

fun getPrayerTimesForDate() = GetPrayerTimesForDateUseCase(AdhanPrayerTimeCalculator())

fun dhakaInstant(
    date: String,
    time: String,
): Instant =
    LocalDate
        .parse(date)
        .atTime(LocalTime.parse(time))
        .atZone(DHAKA_ZONE)
        .toInstant()
