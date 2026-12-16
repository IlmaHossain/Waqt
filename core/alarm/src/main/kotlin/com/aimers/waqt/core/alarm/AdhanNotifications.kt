// Notification channels and builders for the adhan (FR-ADH-09, FR-ADH-12). Channel settings
// can't be changed after creation, so the adhan channel is created once as high-importance,
// alarm category, no channel sound or vibration: the service plays its own audio and vibration.

package com.aimers.waqt.core.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.aimers.waqt.core.alarm.AlarmIntents.putAlarm
import com.aimers.waqt.core.alarm.ui.AdhanActivity
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import com.aimers.waqt.core.ui.DayPartSource
import com.aimers.waqt.core.ui.nameRes
import com.aimers.waqt.core.ui.waqtFormatter
import java.time.ZoneId

internal object AdhanNotifications {
    const val CHANNEL_ADHAN = "adhan"
    const val CHANNEL_REMINDER = "reminder"
    const val ADHAN_NOTIFICATION_ID = 1001
    private const val REMINDER_NOTIFICATION_ID = 1002

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val adhan =
            NotificationChannel(
                CHANNEL_ADHAN,
                context.getString(R.string.channel_adhan),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.channel_adhan_description)
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setBypassDnd(false)
            }
        val reminder =
            NotificationChannel(
                CHANNEL_REMINDER,
                context.getString(R.string.channel_reminder),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.channel_reminder_description)
            }
        manager.createNotificationChannels(listOf(adhan, reminder))
    }

    /**
     * The adhan notification. With [playing] it is ongoing with Stop/Snooze actions and a
     * full-screen intent (shown as a heads-up when the screen is on, or when full-screen alerts
     * aren't allowed: FR-ADH-12).
     */
    fun adhan(
        context: Context,
        alarm: ScheduledAlarm,
        playing: Boolean,
        channel: String = CHANNEL_ADHAN,
        dayParts: DayPartSource? = null,
        /** For an update of a notification already shown: don't sound, pop up or vibrate again. */
        onlyAlertOnce: Boolean = false,
    ): Notification {
        val title = title(context, alarm, dayParts)
        val text =
            context.getString(
                if (playing) R.string.notification_adhan_playing else R.string.notification_adhan_started,
            )
        val screen =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, AdhanActivity::class.java).putAlarm(alarm).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION,
                ),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        return NotificationCompat
            .Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_waqt)
            .setContentTitle(title)
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(screen)
            .setOngoing(playing)
            .setAutoCancel(!playing)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setOnlyAlertOnce(onlyAlertOnce)
            .apply {
                if (playing) {
                    setFullScreenIntent(screen, true)
                    addAction(
                        0,
                        context.getString(R.string.adhan_snooze),
                        AdhanPlaybackService.actionIntent(context, AdhanPlaybackService.ACTION_SNOOZE),
                    )
                    addAction(
                        0,
                        context.getString(R.string.adhan_stop),
                        AdhanPlaybackService.actionIntent(context, AdhanPlaybackService.ACTION_STOP),
                    )
                    setDeleteIntent(AdhanPlaybackService.actionIntent(context, AdhanPlaybackService.ACTION_STOP))
                }
            }.build()
    }

    /** Early heads-up (FR-ADH-05): a normal high-priority notification with the channel's sound. */
    fun postHeadsUp(
        context: Context,
        alarm: ScheduledAlarm,
    ) {
        val prayer = alarm.prayer ?: return
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_REMINDER)
                .setSmallIcon(R.drawable.ic_stat_waqt)
                .setContentTitle(
                    context.getString(R.string.notification_heads_up_title, context.getString(prayer.nameRes())),
                ).setContentIntent(
                    context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
                        PendingIntent.getActivity(context, 1, it, PendingIntent.FLAG_IMMUTABLE)
                    },
                ).setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()
        notify(context, REMINDER_NOTIFICATION_ID, notification)
    }

    /** The deliberate no-audio delivery (silent / vibrate policy): stays on the silent adhan channel. */
    fun postAdhan(
        context: Context,
        alarm: ScheduledAlarm,
        dayParts: DayPartSource? = null,
    ) = notify(context, ADHAN_NOTIFICATION_ID, adhan(context, alarm, playing = false, dayParts = dayParts))

    /** Re-posts the playing adhan's notification with the prayer-based day word, silently. */
    fun updatePlaying(
        context: Context,
        alarm: ScheduledAlarm,
        dayParts: DayPartSource,
    ) = notify(
        context,
        ADHAN_NOTIFICATION_ID,
        adhan(context, alarm, playing = true, dayParts = dayParts, onlyAlertOnce = true),
    )

    /**
     * Android refused to start the playback service (e.g. exact alarms denied, FR-ADH-12): post on
     * the reminder channel, which has the system notification sound, so the user hears something.
     */
    fun postFallback(
        context: Context,
        alarm: ScheduledAlarm,
        dayParts: DayPartSource? = null,
        onlyAlertOnce: Boolean = false,
    ) = notify(
        context,
        ADHAN_NOTIFICATION_ID,
        adhan(
            context,
            alarm,
            playing = false,
            channel = CHANNEL_REMINDER,
            dayParts = dayParts,
            onlyAlertOnce = onlyAlertOnce,
        ),
    )

    fun cancelAdhan(context: Context) = NotificationManagerCompat.from(context).cancel(ADHAN_NOTIFICATION_ID)

    private fun notify(
        context: Context,
        id: Int,
        notification: Notification,
    ) {
        val manager = NotificationManagerCompat.from(context)
        if (manager.areNotificationsEnabled()) {
            try {
                manager.notify(id, notification)
            } catch (e: SecurityException) {
                // POST_NOTIFICATIONS revoked between the check and the call.
            }
        }
    }

    /**
     * "Asr has started · 3:36 PM" ("আসর শুরু হয়েছে · বিকাল ৩:৩৬"), or "Test adhan". The Bangla day
     * word comes from [dayParts] (the day's prayer times), else from clock hours (FR-LANG-03).
     */
    fun title(
        context: Context,
        alarm: ScheduledAlarm,
        dayParts: DayPartSource? = null,
    ): String {
        val prayer = alarm.prayer
        if (alarm.kind == AlarmKind.TEST || prayer == null) return context.getString(R.string.notification_test_title)
        // The phone's own zone: this is "now" on the phone, matching its status-bar clock.
        val time = waqtFormatter(context, dayParts = dayParts).time(alarm.triggerAt, ZoneId.systemDefault())
        val name = context.getString(prayer.nameRes(isJumuah = false))
        return context.getString(R.string.notification_adhan_title, name, time)
    }
}
