// Hilt bindings: device location, compass sensor and magnetic declination ports → Android implementations.

package com.aimers.waqt.core.location.di

import com.aimers.waqt.core.domain.repository.CompassSensor
import com.aimers.waqt.core.domain.repository.DeclinationProvider
import com.aimers.waqt.core.domain.repository.DeviceLocationProvider
import com.aimers.waqt.core.location.AndroidCompassSensor
import com.aimers.waqt.core.location.AndroidDeviceLocationProvider
import com.aimers.waqt.core.location.GeomagneticDeclinationProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface LocationModule {
    @Binds
    fun bindDeviceLocationProvider(impl: AndroidDeviceLocationProvider): DeviceLocationProvider

    @Binds
    fun bindCompassSensor(impl: AndroidCompassSensor): CompassSensor

    @Binds
    fun bindDeclinationProvider(impl: GeomagneticDeclinationProvider): DeclinationProvider
}
