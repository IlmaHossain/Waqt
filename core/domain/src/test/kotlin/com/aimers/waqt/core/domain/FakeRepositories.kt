// In-memory fakes of the domain's repository ports for unit tests, plus a Clock that
// follows the coroutine test scheduler's virtual time.

package com.aimers.waqt.core.domain

import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.City
import com.aimers.waqt.core.domain.model.DefaultReminderRules
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.repository.AppLanguageRepository
import com.aimers.waqt.core.domain.repository.AppPreferencesRepository
import com.aimers.waqt.core.domain.repository.CalculationSettingsRepository
import com.aimers.waqt.core.domain.repository.CityRepository
import com.aimers.waqt.core.domain.repository.DeviceLocationProvider
import com.aimers.waqt.core.domain.repository.LocationRepository
import com.aimers.waqt.core.domain.repository.ReminderRuleRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestCoroutineScheduler
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class FakeCalculationSettingsRepository(
    initial: CalculationSettings = KARACHI_HANAFI,
) : CalculationSettingsRepository {
    override val settings = MutableStateFlow(initial)

    override suspend fun update(transform: (CalculationSettings) -> CalculationSettings) = settings.update(transform)
}

class FakeAppPreferencesRepository(
    initial: AppPreferences = AppPreferences(),
) : AppPreferencesRepository {
    override val preferences = MutableStateFlow(initial)

    override suspend fun update(transform: (AppPreferences) -> AppPreferences) = preferences.update(transform)
}

class FakeLocationRepository(
    initial: GeoLocation? = null,
) : LocationRepository {
    override val currentLocation = MutableStateFlow(initial)
    override val locationMode = MutableStateFlow(LocationMode.MANUAL)

    override suspend fun setLocation(
        location: GeoLocation,
        mode: LocationMode,
    ) {
        currentLocation.value = location
        locationMode.value = mode
    }
}

class FakeReminderRuleRepository : ReminderRuleRepository {
    override val rules = MutableStateFlow(DefaultReminderRules.all)

    override suspend fun save(rule: ReminderRule) =
        rules.update { list -> list.map { if (it.prayer == rule.prayer) rule else it } }

    override suspend fun setEnabled(
        prayer: Prayer,
        enabled: Boolean,
    ) = rules.update { list -> list.map { if (it.prayer == prayer) it.copy(enabled = enabled) else it } }
}

class FakeCityRepository(
    private val cities: List<City>,
) : CityRepository {
    override suspend fun search(
        query: String,
        limit: Int,
    ) = cities.filter { it.name.en.startsWith(query, ignoreCase = true) }.take(limit)

    override suspend fun nearest(
        latitude: Double,
        longitude: Double,
    ) = cities.minByOrNull {
        (it.latitude - latitude) * (it.latitude - latitude) + (it.longitude - longitude) * (it.longitude - longitude)
    }
}

class FakeDeviceLocationProvider(
    var permission: Boolean = true,
    var coordinates: Pair<Double, Double>? = null,
) : DeviceLocationProvider {
    override fun hasPermission() = permission

    override suspend fun currentCoordinates() = coordinates
}

class FakeAppLanguageRepository(
    private var selected: AppLanguage = AppLanguage.ENGLISH,
) : AppLanguageRepository {
    override fun currentLanguage() = selected

    override fun setLanguage(language: AppLanguage) {
        selected = language
    }
}

/** A clock at [start] plus the scheduler's virtual time, so `delay` moves it forward. */
@OptIn(ExperimentalCoroutinesApi::class)
class VirtualClock(
    private val start: Instant,
    private val scheduler: TestCoroutineScheduler,
) : Clock() {
    override fun instant(): Instant = start.plusMillis(scheduler.currentTime)

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId?): Clock = this
}
