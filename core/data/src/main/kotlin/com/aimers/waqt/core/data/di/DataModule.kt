// Hilt bindings from the domain's ports to their implementations: repositories in this
// module and the adhan2-backed prayer-time calculator from :core:domain.

package com.aimers.waqt.core.data.di

import com.aimers.waqt.core.data.repository.AppCompatLanguageRepository
import com.aimers.waqt.core.data.repository.DataStoreAppPreferencesRepository
import com.aimers.waqt.core.data.repository.DataStoreCalculationSettingsRepository
import com.aimers.waqt.core.data.repository.DataStoreLocationRepository
import com.aimers.waqt.core.data.repository.RoomAdhanLogRepository
import com.aimers.waqt.core.data.repository.RoomCityRepository
import com.aimers.waqt.core.data.repository.RoomReminderRuleRepository
import com.aimers.waqt.core.data.repository.RoomScheduledAlarmRepository
import com.aimers.waqt.core.domain.calculation.AdhanPrayerTimeCalculator
import com.aimers.waqt.core.domain.calculation.PrayerTimeCalculator
import com.aimers.waqt.core.domain.repository.AdhanLogRepository
import com.aimers.waqt.core.domain.repository.AppLanguageRepository
import com.aimers.waqt.core.domain.repository.AppPreferencesRepository
import com.aimers.waqt.core.domain.repository.CalculationSettingsRepository
import com.aimers.waqt.core.domain.repository.CityRepository
import com.aimers.waqt.core.domain.repository.LocationRepository
import com.aimers.waqt.core.domain.repository.ReminderRuleRepository
import com.aimers.waqt.core.domain.repository.ScheduledAlarmRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface DataModule {
    @Binds fun bindPrayerTimeCalculator(impl: AdhanPrayerTimeCalculator): PrayerTimeCalculator

    @Binds fun bindCalcSettingsRepository(impl: DataStoreCalculationSettingsRepository): CalculationSettingsRepository

    @Binds fun bindAppPreferencesRepository(impl: DataStoreAppPreferencesRepository): AppPreferencesRepository

    @Binds fun bindLocationRepository(impl: DataStoreLocationRepository): LocationRepository

    @Binds fun bindReminderRuleRepository(impl: RoomReminderRuleRepository): ReminderRuleRepository

    @Binds fun bindCityRepository(impl: RoomCityRepository): CityRepository

    @Binds fun bindAppLanguageRepository(impl: AppCompatLanguageRepository): AppLanguageRepository

    @Binds fun bindScheduledAlarmRepository(impl: RoomScheduledAlarmRepository): ScheduledAlarmRepository

    @Binds fun bindAdhanLogRepository(impl: RoomAdhanLogRepository): AdhanLogRepository
}
