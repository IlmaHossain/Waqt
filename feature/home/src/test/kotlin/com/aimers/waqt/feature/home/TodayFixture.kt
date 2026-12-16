// Test fixture: a real TodayState for Dhaka built through ObserveTodayUseCase with in-memory
// ports, so Compose tests show the same data the app would (never hand-typed times).

package com.aimers.waqt.feature.home

import com.aimers.waqt.core.domain.calculation.AdhanPrayerTimeCalculator
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.DefaultReminderRules
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.LocalizedName
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.model.TodayState
import com.aimers.waqt.core.domain.repository.AppPreferencesRepository
import com.aimers.waqt.core.domain.repository.CalculationSettingsRepository
import com.aimers.waqt.core.domain.repository.LocationRepository
import com.aimers.waqt.core.domain.repository.ReminderRuleRepository
import com.aimers.waqt.core.domain.usecase.GetHijriDateUseCase
import com.aimers.waqt.core.domain.usecase.GetPrayerTimesForDateUseCase
import com.aimers.waqt.core.domain.usecase.GetPrayerVirtuesUseCase
import com.aimers.waqt.core.domain.usecase.ObserveTodayUseCase
import com.aimers.waqt.core.domain.usecase.ResolveReminderTimeUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

internal val dhakaLocation =
    GeoLocation(
        latitude = 23.8103,
        longitude = 90.4125,
        zoneId = ZoneId.of("Asia/Dhaka"),
        name = LocalizedName("Dhaka", "ঢাকা"),
        countryCode = "BD",
    )

/** Thursday 3 Dec 2026, 10:00 in Dhaka by default; 4 Dec is a Friday. */
internal fun todayState(
    instant: String = "2026-12-03T10:00:00+06:00",
    rules: List<ReminderRule> = DefaultReminderRules.all,
): TodayState {
    val times = GetPrayerTimesForDateUseCase(AdhanPrayerTimeCalculator())
    val observeToday =
        ObserveTodayUseCase(
            object : LocationRepository {
                override val currentLocation = MutableStateFlow<GeoLocation?>(dhakaLocation)
                override val locationMode = MutableStateFlow(LocationMode.GPS)

                override suspend fun setLocation(
                    location: GeoLocation,
                    mode: LocationMode,
                ) = Unit
            },
            object : CalculationSettingsRepository {
                override val settings = MutableStateFlow(CalculationSettings())

                override suspend fun update(transform: (CalculationSettings) -> CalculationSettings) = Unit
            },
            object : AppPreferencesRepository {
                override val preferences = MutableStateFlow(AppPreferences())

                override suspend fun update(transform: (AppPreferences) -> AppPreferences) = Unit
            },
            object : ReminderRuleRepository {
                override val rules = MutableStateFlow(rules)

                override suspend fun save(rule: ReminderRule) = Unit

                override suspend fun setEnabled(
                    prayer: Prayer,
                    enabled: Boolean,
                ) = Unit
            },
            times,
            GetHijriDateUseCase(times),
            ResolveReminderTimeUseCase(),
            GetPrayerVirtuesUseCase(AdhanPrayerTimeCalculator()),
            Clock.fixed(Instant.parse(instant), ZoneOffset.UTC),
        )
    return runBlocking { observeToday().first()!! }
}
