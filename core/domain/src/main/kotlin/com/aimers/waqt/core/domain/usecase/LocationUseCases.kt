// Use cases for choosing where prayer times are calculated: offline city search
// (FR-LOC-02), turning the device's approximate position into a named place
// (FR-LOC-01, FR-LOC-03), saving the chosen location, and following the user when they
// travel in GPS mode (FR-LOC-04).

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.calculation.QiblaMath
import com.aimers.waqt.core.domain.model.City
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.repository.CityRepository
import com.aimers.waqt.core.domain.repository.DeviceLocationProvider
import com.aimers.waqt.core.domain.repository.LocationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class SearchCitiesUseCase
    @Inject
    constructor(
        private val cityRepository: CityRepository,
    ) {
        /** Blank queries return nothing; the UI shows saved places instead. */
        suspend operator fun invoke(query: String): List<City> {
            val trimmed = query.trim()
            return if (trimmed.isEmpty()) emptyList() else cityRepository.search(trimmed)
        }
    }

/** Result of asking for the device location. */
sealed interface DetectLocationResult {
    data class Found(
        val location: GeoLocation,
    ) : DetectLocationResult

    data object NoPermission : DetectLocationResult

    data object Unavailable : DetectLocationResult
}

class DetectCurrentLocationUseCase
    @Inject
    constructor(
        private val deviceLocationProvider: DeviceLocationProvider,
        private val cityRepository: CityRepository,
    ) {
        /**
         * Uses the device's own coordinates for the maths, and the nearest city in the offline
         * index for the name, country and time zone, so no network geocoder is needed.
         */
        suspend operator fun invoke(): DetectLocationResult {
            if (!deviceLocationProvider.hasPermission()) return DetectLocationResult.NoPermission
            val (latitude, longitude) =
                deviceLocationProvider.currentCoordinates()
                    ?: return DetectLocationResult.Unavailable
            val city = cityRepository.nearest(latitude, longitude) ?: return DetectLocationResult.Unavailable
            return DetectLocationResult.Found(
                city.toGeoLocation().copy(latitude = latitude, longitude = longitude),
            )
        }
    }

class SetLocationUseCase
    @Inject
    constructor(
        private val locationRepository: LocationRepository,
    ) {
        // Alarms are rebooked by the scheduling observer when the location changes (FR-ADH-13).
        suspend operator fun invoke(
            location: GeoLocation,
            mode: LocationMode,
        ) = locationRepository.setLocation(location, mode)
    }

class ObserveLocationUseCase
    @Inject
    constructor(
        private val locationRepository: LocationRepository,
    ) {
        val location: Flow<GeoLocation?> get() = locationRepository.currentLocation
        val mode: Flow<LocationMode> get() = locationRepository.locationMode
    }

/**
 * In GPS mode, replaces the saved place when the device is more than 10 km from it (FR-LOC-04,
 * UC-05). Manual places are never touched. Saving the new place makes the scheduling observer
 * recalculate times and rebook alarms, so nothing else is needed here.
 */
class RefreshLocationIfMovedUseCase
    @Inject
    constructor(
        private val locationRepository: LocationRepository,
        private val detectCurrentLocation: DetectCurrentLocationUseCase,
    ) {
        /** @return `true` if the saved place was replaced. */
        suspend operator fun invoke(): Boolean {
            val saved = locationRepository.currentLocation.first()
            if (saved == null || locationRepository.locationMode.first() != LocationMode.GPS) return false
            val found = detectCurrentLocation() as? DetectLocationResult.Found
            val moved = found != null && distanceKm(saved, found.location) > MOVE_THRESHOLD_KM
            if (moved) locationRepository.setLocation(found.location, LocationMode.GPS)
            return moved
        }

        private fun distanceKm(
            from: GeoLocation,
            to: GeoLocation,
        ) = QiblaMath.distanceKm(from.latitude, from.longitude, to.latitude, to.longitude)

        private companion object {
            const val MOVE_THRESHOLD_KM = 10.0
        }
    }
