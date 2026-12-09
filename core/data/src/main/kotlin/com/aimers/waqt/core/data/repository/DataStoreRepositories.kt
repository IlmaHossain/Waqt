// Settings, preferences and current-location repositories, all backed by the single
// UserSettings DataStore file. Each exposes only its slice, without repeated emissions.

package com.aimers.waqt.core.data.repository

import androidx.datastore.core.DataStore
import com.aimers.waqt.core.datastore.UserSettings
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.repository.AppPreferencesRepository
import com.aimers.waqt.core.domain.repository.CalculationSettingsRepository
import com.aimers.waqt.core.domain.repository.LocationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class DataStoreCalculationSettingsRepository
    @Inject
    constructor(
        private val dataStore: DataStore<UserSettings>,
    ) : CalculationSettingsRepository {
        override val settings: Flow<CalculationSettings> =
            dataStore.data.map { it.toCalculationSettings() }.distinctUntilChanged()

        override suspend fun update(transform: (CalculationSettings) -> CalculationSettings) {
            dataStore.updateData { stored -> stored.withCalculationSettings(transform(stored.toCalculationSettings())) }
        }
    }

class DataStoreAppPreferencesRepository
    @Inject
    constructor(
        private val dataStore: DataStore<UserSettings>,
    ) : AppPreferencesRepository {
        override val preferences: Flow<AppPreferences> =
            dataStore.data.map { it.toAppPreferences() }.distinctUntilChanged()

        override suspend fun update(transform: (AppPreferences) -> AppPreferences) {
            dataStore.updateData { stored -> stored.withAppPreferences(transform(stored.toAppPreferences())) }
        }
    }

class DataStoreLocationRepository
    @Inject
    constructor(
        private val dataStore: DataStore<UserSettings>,
    ) : LocationRepository {
        override val currentLocation: Flow<GeoLocation?> =
            dataStore.data.map { it.location?.toGeoLocation() }.distinctUntilChanged()

        override val locationMode: Flow<LocationMode> =
            dataStore.data.map { it.toLocationMode() }.distinctUntilChanged()

        override suspend fun setLocation(
            location: GeoLocation,
            mode: LocationMode,
        ) {
            dataStore.updateData { it.copy(location = location.toStored(), locationMode = mode.name) }
        }
    }
