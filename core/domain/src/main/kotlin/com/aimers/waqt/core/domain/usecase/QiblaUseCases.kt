// Use cases for the Qibla screen (FR-QIB-01…05): the direction and distance from the current
// location, and a smoothed true-north heading from the compass sensor (magnetic + declination,
// computed at the injected Clock's time).

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.calculation.QiblaMath
import com.aimers.waqt.core.domain.model.CompassHeading
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.QiblaDirection
import com.aimers.waqt.core.domain.repository.CompassSensor
import com.aimers.waqt.core.domain.repository.DeclinationProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject

class GetQiblaDirectionUseCase
    @Inject
    constructor() {
        operator fun invoke(location: GeoLocation): QiblaDirection =
            QiblaMath.qibla(location.latitude, location.longitude)
    }

class ObserveCompassUseCase
    @Inject
    constructor(
        private val sensor: CompassSensor,
        private val declination: DeclinationProvider,
        private val clock: Clock,
    ) {
        fun isAvailable(): Boolean = sensor.isAvailable()

        /** Smoothed heading relative to true north, while collected. */
        operator fun invoke(location: GeoLocation): Flow<CompassHeading> {
            val correction = declination.declinationDegrees(location.latitude, location.longitude, clock.instant())
            var smoothed: Float? = null
            return sensor.readings().map { reading ->
                val next = QiblaMath.smooth(smoothed, reading.magneticAzimuthDegrees + correction)
                smoothed = next
                CompassHeading(next, reading.accuracy)
            }
        }
    }
