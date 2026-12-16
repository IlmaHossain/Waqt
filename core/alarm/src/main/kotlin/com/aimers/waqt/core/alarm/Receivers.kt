// Broadcast receivers. AdhanAlarmReceiver delivers a booked alarm and books the next one.
// SystemEventsReceiver rebooks after boot (also before the first unlock, from the direct-boot
// copy), app update, clock or time-zone change and when exact alarms are granted (FR-ADH-13). Both finish their work well inside the receiver time limit.

package com.aimers.waqt.core.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.aimers.waqt.core.alarm.AlarmIntents.alarmOrNull
import com.aimers.waqt.core.domain.model.AdhanOutcome
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.usecase.RecordAdhanOutcomeUseCase
import com.aimers.waqt.core.domain.usecase.ScheduleAllRemindersUseCase
import dagger.Lazy
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Clock
import javax.inject.Inject

@AndroidEntryPoint
class AdhanAlarmReceiver : BroadcastReceiver() {
    // Lazy: before the first unlock after a reboot these can't touch their (encrypted) storage.
    @Inject lateinit var scheduleAll: Lazy<ScheduleAllRemindersUseCase>

    @Inject lateinit var recordOutcome: Lazy<RecordAdhanOutcomeUseCase>

    @Inject lateinit var notificationDayParts: Lazy<NotificationDayParts>

    @Inject lateinit var scheduler: AndroidAlarmScheduler

    @Inject lateinit var clock: Clock

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val alarm = intent.alarmOrNull() ?: return
        val pending = goAsync()
        var fallback = false
        when (alarm.kind) {
            AlarmKind.PRE_REMINDER -> AdhanNotifications.postHeadsUp(context, alarm)
            else ->
                try {
                    context.startForegroundService(AdhanPlaybackService.playIntent(context, alarm))
                } catch (e: IllegalStateException) {
                    // Android 12+ can refuse a foreground-service start (e.g. an inexact alarm when
                    // exact alarms are denied). Show the adhan notification instead (FR-ADH-12).
                    Log.w(TAG, "Adhan service could not start; posting notification", e)
                    AdhanNotifications.postFallback(context, alarm)
                    fallback = true
                }
        }
        receiverScope.launch {
            try {
                if (!DirectBootStore.isUserUnlocked(context)) {
                    if (alarm.kind == AlarmKind.PRE_REMINDER || fallback) {
                        // The adhan log is encrypted until unlock; keep the outcome for later.
                        DirectBootStore(context).savePendingOutcome(alarm, AdhanOutcome.NOTIFIED_ONLY, clock.instant())
                    }
                    scheduler.rebookFromDirectBootCopy(clock.instant(), exclude = alarm.id)
                    return@launch
                }
                withTimeoutOrNull(WORK_LIMIT_MS) {
                    DirectBootStore(context).flushPendingOutcomes(recordOutcome.get())
                    // The fallback notification went up at once with clock-hour words; give it
                    // the prayer-based day word now, without alerting again (FR-LANG-03).
                    if (fallback) {
                        notificationDayParts.get().load()?.let {
                            AdhanNotifications.postFallback(context, alarm, it, onlyAlertOnce = true)
                        }
                    }
                    if (alarm.kind == AlarmKind.PRE_REMINDER ||
                        fallback
                    ) {
                        recordOutcome.get()(alarm, AdhanOutcome.NOTIFIED_ONLY)
                    }
                    scheduleAll.get()(firingAlarmId = alarm.id)
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val TAG = "AdhanAlarmReceiver"
        private const val WORK_LIMIT_MS = 8_000L
    }
}

@AndroidEntryPoint
class SystemEventsReceiver : BroadcastReceiver() {
    @Inject lateinit var scheduleAll: Lazy<ScheduleAllRemindersUseCase>

    @Inject lateinit var recordOutcome: Lazy<RecordAdhanOutcomeUseCase>

    @Inject lateinit var scheduler: AndroidAlarmScheduler

    @Inject lateinit var clock: Clock

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action !in HANDLED) return
        // Only rebook here: Android 15 forbids starting a media-playback service from boot.
        val pending = goAsync()
        receiverScope.launch {
            try {
                if (!DirectBootStore.isUserUnlocked(context)) {
                    // LOCKED_BOOT_COMPLETED: app storage is still encrypted, use the protected copy.
                    scheduler.rebookFromDirectBootCopy(clock.instant())
                    return@launch
                }
                withTimeoutOrNull(WORK_LIMIT_MS) {
                    // Adhans that played before the first unlock: log them before anything is
                    // marked missed, or Diagnostics would call them missed (FR-REL-05).
                    DirectBootStore(context).flushPendingOutcomes(recordOutcome.get())
                    scheduleAll.get()()
                }
                DailyRescheduleWorker.enqueue(context)
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        const val WORK_LIMIT_MS = 8_000L
        val HANDLED =
            setOf(
                Intent.ACTION_LOCKED_BOOT_COMPLETED,
                Intent.ACTION_BOOT_COMPLETED,
                Intent.ACTION_MY_PACKAGE_REPLACED,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
                "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
            )
    }
}

/** Process-wide scope for receiver work started with goAsync(). */
private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
