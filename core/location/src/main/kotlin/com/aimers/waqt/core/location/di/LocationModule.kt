// Hilt binding: the domain's DeviceLocationProvider port → AndroidDeviceLocationProvider.

package com.aimers.waqt.core.location.di

import com.aimers.waqt.core.domain.repository.DeviceLocationProvider
import com.aimers.waqt.core.location.AndroidDeviceLocationProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface LocationModule {
    @Binds
    fun bindDeviceLocationProvider(impl: AndroidDeviceLocationProvider): DeviceLocationProvider
}
