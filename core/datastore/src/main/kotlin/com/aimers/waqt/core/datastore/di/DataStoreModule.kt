// Hilt provider for the single UserSettings DataStore (file: files/datastore/user_settings.pb).
// A corrupted file is replaced with defaults; reads before the first unlock are refused.

package com.aimers.waqt.core.datastore.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import com.aimers.waqt.core.datastore.UnlockGuardedDataStore
import com.aimers.waqt.core.datastore.UserSettings
import com.aimers.waqt.core.datastore.UserSettingsSerializer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataStoreModule {
    @Provides
    @Singleton
    fun provideUserSettingsDataStore(
        @ApplicationContext context: Context,
    ): DataStore<UserSettings> =
        UnlockGuardedDataStore(
            context,
            DataStoreFactory.create(
                serializer = UserSettingsSerializer,
                corruptionHandler = ReplaceFileCorruptionHandler { UserSettingsSerializer.defaultValue },
                produceFile = { context.dataStoreFile("user_settings.pb") },
            ),
        )
}
