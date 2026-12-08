// App-wide Hilt bindings that don't belong to a data module: the time source and
// coroutine dispatchers. Inject these instead of calling Instant.now() or Dispatchers.IO
// directly, so tests can control time and threading (CLAUDE.md).

package com.aimers.waqt.di

import com.aimers.waqt.core.common.Dispatcher
import com.aimers.waqt.core.common.WaqtDispatcher
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    /** System clock in UTC. Prayer maths converts to the location's zone itself (FR-PT-07). */
    @Provides
    @Singleton
    fun provideClock(): Clock = Clock.systemUTC()

    @Provides
    @Dispatcher(WaqtDispatcher.IO)
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @Dispatcher(WaqtDispatcher.Default)
    fun provideDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default
}
