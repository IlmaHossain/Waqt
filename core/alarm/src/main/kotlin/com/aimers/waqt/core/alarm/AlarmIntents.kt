// Puts a ScheduledAlarm into Intent extras and reads it back, so receivers, the playback
// service and the adhan screen all agree on what is firing. Enums travel by name.

package com.aimers.waqt.core.alarm

import android.content.Intent
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import java.time.Instant

internal object AlarmIntents {
    private const val ID = "waqt.alarm.id"
    private const val KIND = "waqt.alarm.kind"
    private const val PRAYER = "waqt.alarm.prayer"
    private const val TRIGGER = "waqt.alarm.trigger"
    private const val SOUND = "waqt.alarm.sound"
    private const val FAJR = "waqt.alarm.fajr"
    private const val ON_SILENT = "waqt.alarm.onSilent"
    private const val CLAMPED = "waqt.alarm.clamped"

    fun Intent.putAlarm(alarm: ScheduledAlarm): Intent =
        apply {
            putExtra(ID, alarm.id)
            putExtra(KIND, alarm.kind.name)
            putExtra(PRAYER, alarm.prayer?.name)
            putExtra(TRIGGER, alarm.triggerAt.toEpochMilli())
            putExtra(SOUND, alarm.sound.name)
            putExtra(FAJR, alarm.fajrVersion)
            alarm.playOnSilent?.let { putExtra(ON_SILENT, it) }
            putExtra(CLAMPED, alarm.clamped)
        }

    fun Intent.alarmOrNull(): ScheduledAlarm? {
        val id = getStringExtra(ID) ?: return null
        val kind = AlarmKind.entries.firstOrNull { it.name == getStringExtra(KIND) } ?: return null
        return ScheduledAlarm(
            id = id,
            kind = kind,
            prayer = Prayer.entries.firstOrNull { it.name == getStringExtra(PRAYER) },
            triggerAt = Instant.ofEpochMilli(getLongExtra(TRIGGER, 0)),
            sound = AdhanSound.entries.firstOrNull { it.name == getStringExtra(SOUND) } ?: AdhanSound.MAKKAH,
            fajrVersion = getBooleanExtra(FAJR, false),
            playOnSilent = if (hasExtra(ON_SILENT)) getBooleanExtra(ON_SILENT, true) else null,
            clamped = getBooleanExtra(CLAMPED, false),
        )
    }
}
