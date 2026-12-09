// Hilt bindings from the domain's alarm ports to their Android implementations.

package com.aimers.waqt.core.alarm.di

import com.aimers.waqt.core.alarm.AndroidAlarmScheduler
import com.aimers.waqt.core.alarm.AndroidDeviceStatusProvider
import com.aimers.waqt.core.alarm.ExoSoundPreviewPlayer
import com.aimers.waqt.core.domain.repository.AlarmScheduler
import com.aimers.waqt.core.domain.repository.DeviceStatusProvider
import com.aimers.waqt.core.domain.repository.SoundPreviewPlayer
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface AlarmModule {
    @Binds fun bindAlarmScheduler(impl: AndroidAlarmScheduler): AlarmScheduler

    @Binds fun bindDeviceStatusProvider(impl: AndroidDeviceStatusProvider): DeviceStatusProvider

    @Binds fun bindSoundPreviewPlayer(impl: ExoSoundPreviewPlayer): SoundPreviewPlayer
}
