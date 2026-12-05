// Repository interfaces (ports) the domain needs: settings, preferences, location, cities,
// device location, language and reminder rules. The data layer implements them and Hilt
// binds them; the domain never knows how or where data is stored.

package com.aimers.waqt.core.domain.repository

import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.City
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReminderRule
import kotlinx.coroutines.flow.Flow

interface CalculationSettingsRepository {
    val settings: Flow<CalculationSettings>

    suspend fun update(transform: (CalculationSettings) -> CalculationSettings)
}

interface AppPreferencesRepository {
    val preferences: Flow<AppPreferences>

    suspend fun update(transform: (AppPreferences) -> AppPreferences)
}

interface LocationRepository {
    /** The location used for prayer times, or `null` before onboarding picks one. */
    val currentLocation: Flow<GeoLocation?>

    val locationMode: Flow<LocationMode>

    suspend fun setLocation(location: GeoLocation, mode: LocationMode)
}

/** Read-only offline city index (FR-LOC-02). */
interface CityRepository {
    /** Prefix search on English, ASCII and Bangla names, biggest cities first. */
    suspend fun search(query: String, limit: Int = 20): List<City>

    /** The closest city to the coordinates, used to name a GPS fix and find its time zone. */
    suspend fun nearest(latitude: Double, longitude: Double): City?
}

/** The phone's approximate position (coarse permission only, FR-LOC-01). */
interface DeviceLocationProvider {
    fun hasPermission(): Boolean

    /** @return latitude/longitude, or `null` if unavailable (permission denied, no fix, location off). */
    suspend fun currentCoordinates(): Pair<Double, Double>?
}

/** Per-app UI language. The platform stores it; this port only reads and changes it. */
interface AppLanguageRepository {
    fun currentLanguage(): AppLanguage

    fun setLanguage(language: AppLanguage)
}

interface ReminderRuleRepository {
    /** One rule per prayer (FR-ADH-01), seeded with DefaultReminderRules on first run. */
    val rules: Flow<List<ReminderRule>>

    suspend fun save(rule: ReminderRule)

    suspend fun setEnabled(prayer: Prayer, enabled: Boolean)
}
