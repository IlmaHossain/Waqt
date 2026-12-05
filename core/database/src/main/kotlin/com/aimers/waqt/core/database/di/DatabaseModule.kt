// Hilt providers for both Room databases and their DAOs.

package com.aimers.waqt.core.database.di

import android.content.Context
import androidx.room.Room
import com.aimers.waqt.core.database.WaqtDatabase
import com.aimers.waqt.core.database.city.CityDao
import com.aimers.waqt.core.database.city.CityDatabase
import com.aimers.waqt.core.database.reminder.ReminderRuleDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideWaqtDatabase(@ApplicationContext context: Context): WaqtDatabase =
        Room.databaseBuilder(context, WaqtDatabase::class.java, WaqtDatabase.NAME).build()

    @Provides
    @Singleton
    fun provideCityDatabase(@ApplicationContext context: Context): CityDatabase =
        Room.databaseBuilder(context, CityDatabase::class.java, CityDatabase.NAME)
            .createFromAsset(CityDatabase.ASSET)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideReminderRuleDao(database: WaqtDatabase): ReminderRuleDao = database.reminderRuleDao()

    @Provides
    fun provideCityDao(database: CityDatabase): CityDao = database.cityDao()
}
