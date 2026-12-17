// Daily safety net (CLAUDE.md "Scheduling"): a WorkManager job shortly after midnight that
// rebooks the next alarms. Gets its use case through a Hilt EntryPoint, so WorkManager keeps
// its default initializer and no custom WorkerFactory is needed.

package com.aimers.waqt.core.alarm

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.aimers.waqt.core.domain.usecase.RefreshLocationIfMovedUseCase
import com.aimers.waqt.core.domain.usecase.ScheduleAllRemindersUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class DailyRescheduleWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface Dependencies {
        fun scheduleAll(): ScheduleAllRemindersUseCase

        fun refreshLocationIfMoved(): RefreshLocationIfMovedUseCase
    }

    override suspend fun doWork(): Result {
        val deps = EntryPointAccessors.fromApplication(applicationContext, Dependencies::class.java)
        // Best effort: without background location access there is no fix and the saved place stays (FR-LOC-04).
        runCatching { deps.refreshLocationIfMoved()() }
        deps.scheduleAll()()
        return Result.success()
    }

    companion object {
        private const val NAME = "daily-reschedule"
        private val RUN_AT: LocalTime = LocalTime.of(0, 10)

        /** Keeps one daily job, first run at the next 00:10 on the phone's clock. */
        fun enqueue(context: Context) {
            val now = ZonedDateTime.now()
            var next = now.with(RUN_AT)
            if (!next.isAfter(now)) {
                next =
                    LocalDate
                        .now()
                        .plusDays(1)
                        .atTime(RUN_AT)
                        .atZone(now.zone)
            }
            val request =
                PeriodicWorkRequestBuilder<DailyRescheduleWorker>(1, TimeUnit.DAYS)
                    .setInitialDelay(Duration.between(now, next).toMinutes(), TimeUnit.MINUTES)
                    .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
