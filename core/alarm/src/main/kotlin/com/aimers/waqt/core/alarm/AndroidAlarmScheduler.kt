// AlarmScheduler on AlarmManager. Uses setAlarmClock (exempt from Doze, shows the alarm icon)
// when exact alarms are allowed, and setAndAllowWhileIdle otherwise: the adhan may then be a
// few minutes late, which the reliability checklist flags (FR-ADH-16). Request codes are fixed
// per slot, so replacing bookings always cancels the old PendingIntents. A copy of the next
// alarms is kept in device-protected storage for rebooking before the first unlock.

package com.aimers.waqt.core.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.aimers.waqt.core.alarm.AlarmIntents.putAlarm
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import com.aimers.waqt.core.domain.repository.AlarmScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidAlarmScheduler
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : AlarmScheduler {
        private val alarmManager: AlarmManager = context.getSystemService(AlarmManager::class.java)
        private val directBootStore = DirectBootStore(context)

        override fun replaceUpcoming(alarms: List<ScheduledAlarm>) {
            UPCOMING_SLOTS.forEachIndexed { index, requestCode ->
                val alarm = alarms.getOrNull(index)
                if (alarm == null) cancel(requestCode) else book(requestCode, alarm)
            }
            // Readable before the first unlock after a reboot (NFR-04).
            directBootStore.save(alarms)
        }

        /** Before the first unlock: rebook from the device-protected copy, skipping past ones. */
        internal fun rebookFromDirectBootCopy(
            now: Instant,
            exclude: String? = null,
        ) {
            val upcoming = directBootStore.load().filter { it.triggerAt.isAfter(now) && it.id != exclude }
            UPCOMING_SLOTS.forEachIndexed { index, requestCode ->
                val alarm = upcoming.getOrNull(index)
                if (alarm == null) cancel(requestCode) else book(requestCode, alarm)
            }
        }

        override fun scheduleOneOff(alarm: ScheduledAlarm) = book(oneOffCode(alarm.kind), alarm)

        override fun cancelOneOff(kind: AlarmKind) = cancel(oneOffCode(kind))

        override fun canScheduleExact(): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

        private fun book(
            requestCode: Int,
            alarm: ScheduledAlarm,
        ) {
            val operation =
                PendingIntent.getBroadcast(
                    context,
                    requestCode,
                    Intent(context, AdhanAlarmReceiver::class.java).setAction(ACTION_FIRE).putAlarm(alarm),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            val at = alarm.triggerAt.toEpochMilli()
            if (canScheduleExact()) {
                // Tapping the status-bar alarm icon opens the app.
                val show =
                    context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
                        PendingIntent.getActivity(context, requestCode, it, PendingIntent.FLAG_IMMUTABLE)
                    }
                alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), operation)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
            }
        }

        private fun cancel(requestCode: Int) {
            PendingIntent
                .getBroadcast(
                    context,
                    requestCode,
                    Intent(context, AdhanAlarmReceiver::class.java).setAction(ACTION_FIRE),
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
                )?.let {
                    alarmManager.cancel(it)
                    it.cancel()
                }
        }

        internal companion object {
            const val ACTION_FIRE = "com.aimers.waqt.action.ALARM_FIRE"

            /** The next 1–2 prayer alarms (CLAUDE.md "Scheduling"). */
            val UPCOMING_SLOTS = listOf(100, 101)

            fun oneOffCode(kind: AlarmKind): Int =
                when (kind) {
                    AlarmKind.SNOOZE -> 200
                    AlarmKind.TEST -> 300
                    else -> error("$kind is booked through replaceUpcoming")
                }
        }
    }
