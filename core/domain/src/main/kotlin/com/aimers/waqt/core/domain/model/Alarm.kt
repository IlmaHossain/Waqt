// Alarm-engine models: an alarm to book (the next adhan or heads-up, a snooze or a test), the
// playback decision for silent/DND phones (FR-ADH-11, FR-ADH-17), and the adhan outcome log
// used by diagnostics (FR-REL-05).

package com.aimers.waqt.core.domain.model

import java.time.Instant

enum class AlarmKind {
    /** The adhan or custom reminder at the rule's resolved time. */
    ADHAN,

    /** Early heads-up before the prayer starts (FR-ADH-05). */
    PRE_REMINDER,

    /** Snoozed adhan, 5 minutes after the user tapped Snooze (FR-ADH-09). */
    SNOOZE,

    /** "Test adhan in 1 minute" (FR-REL-04). */
    TEST,
}

/**
 * One alarm to book with the system.
 *
 * @property id stable identity of this occurrence, so the alarm that is firing is never booked
 *   again and outcomes can be matched to bookings.
 * @property prayer `null` only for [AlarmKind.TEST].
 * @property fajrVersion play the Fajr version of the adhan (FR-ADH-07).
 */
data class ScheduledAlarm(
    val id: String,
    val kind: AlarmKind,
    val prayer: Prayer?,
    val triggerAt: Instant,
    val sound: AdhanSound,
    val fajrVersion: Boolean,
    val playOnSilent: Boolean?,
    /** The resolved time differs from the rule's raw time (FR-ADH-04). */
    val clamped: Boolean = false,
) {
    companion object {
        fun idFor(
            kind: AlarmKind,
            prayer: Prayer?,
            at: Instant,
        ): String = "${kind.name}:${prayer?.name ?: "-"}:${at.epochSecond}"
    }
}

enum class RingerMode { NORMAL, VIBRATE, SILENT }

/** How an alarm is delivered once audio policy is applied. */
enum class PlaybackMode {
    /** Play the sound on the alarm stream. */
    AUDIO,

    /** Notification with vibration, no sound. */
    VIBRATE,

    /** Notification only, no sound or vibration. */
    SILENT,
}

/** What happened to an alarm (FR-REL-05). */
enum class AdhanOutcome {
    PLAYED_FULLY,
    STOPPED,
    SNOOZED,

    /** Delivered without audio because of silent mode, DND or the chosen sound. */
    NOTIFIED_ONLY,

    /** Its time passed with no outcome recorded (killed by the OS, phone off …). */
    MISSED,
}

data class AdhanLogEntry(
    val alarmId: String,
    val kind: AlarmKind,
    val prayer: Prayer?,
    val scheduledAt: Instant,
    val outcome: AdhanOutcome,
    val recordedAt: Instant,
)

/** Snapshot of the phone settings that decide whether the adhan can play (FR-REL-01). */
data class DeviceStatus(
    val notificationsAllowed: Boolean,
    val exactAlarmsAllowed: Boolean,
    val fullScreenAllowed: Boolean,
    val batteryUnrestricted: Boolean,
    val dndActive: Boolean,
    val ringerMode: RingerMode,
    val alarmVolumePercent: Int,
    /** Lower-case manufacturer, e.g. "xiaomi". */
    val manufacturer: String,
    /** The phone has a known autostart screen (Xiaomi, Oppo, Realme, Vivo, Huawei …). */
    val hasAutostartSetting: Boolean,
)

enum class ReliabilityCheck { NOTIFICATIONS, EXACT_ALARMS, FULL_SCREEN, BATTERY, AUTOSTART }

data class ReliabilityItem(
    val check: ReliabilityCheck,
    val passed: Boolean,
)
