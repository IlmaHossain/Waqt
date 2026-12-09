// Reads the phone settings that decide whether the adhan plays (FR-REL-01, FR-ADH-11): notification
// permission, exact alarms, full-screen alerts, battery optimisation, Do Not Disturb, ringer mode,
// alarm volume and the maker (for autostart, FR-REL-02).

package com.aimers.waqt.core.alarm

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import com.aimers.waqt.core.domain.model.DeviceStatus
import com.aimers.waqt.core.domain.model.RingerMode
import com.aimers.waqt.core.domain.repository.DeviceStatusProvider
import com.aimers.waqt.core.ui.SystemSettingsIntents
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class AndroidDeviceStatusProvider
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : DeviceStatusProvider {
        override fun current(): DeviceStatus {
            val notifications = context.getSystemService(NotificationManager::class.java)
            val audio = context.getSystemService(AudioManager::class.java)
            val maker = Build.MANUFACTURER.lowercase()
            val maxAlarm = audio.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
            return DeviceStatus(
                notificationsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled(),
                exactAlarmsAllowed =
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                        context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms(),
                fullScreenAllowed =
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
                        notifications.canUseFullScreenIntent(),
                batteryUnrestricted =
                    context
                        .getSystemService(
                            PowerManager::class.java,
                        ).isIgnoringBatteryOptimizations(context.packageName),
                dndActive =
                    notifications.currentInterruptionFilter.let {
                        it != NotificationManager.INTERRUPTION_FILTER_ALL &&
                            it != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
                    },
                ringerMode =
                    when (audio.ringerMode) {
                        AudioManager.RINGER_MODE_SILENT -> RingerMode.SILENT
                        AudioManager.RINGER_MODE_VIBRATE -> RingerMode.VIBRATE
                        else -> RingerMode.NORMAL
                    },
                alarmVolumePercent = audio.getStreamVolume(AudioManager.STREAM_ALARM) * 100 / maxAlarm,
                manufacturer = maker,
                hasAutostartSetting = SystemSettingsIntents.AUTOSTART_MAKERS.any(maker::contains),
            )
        }
    }
