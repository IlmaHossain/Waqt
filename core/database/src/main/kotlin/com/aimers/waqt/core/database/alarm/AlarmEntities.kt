// Room rows for the alarm engine: what is booked (SRS §6 `scheduled_alarm`) and what happened
// (SRS §6 `adhan_log`, rolling 30 days). Kept in their own database file, excluded from
// backup, so a restored phone reschedules cleanly (NFR-15).

package com.aimers.waqt.core.database.alarm

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** @property triggerAt epoch milliseconds. Enums are stored by name. */
@Entity(tableName = "scheduled_alarm")
data class ScheduledAlarmEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val prayer: String?,
    @ColumnInfo(name = "trigger_at") val triggerAt: Long,
    val sound: String,
    @ColumnInfo(name = "fajr_version") val fajrVersion: Boolean,
    @ColumnInfo(name = "play_on_silent") val playOnSilent: Boolean?,
    val clamped: Boolean,
)

@Entity(tableName = "adhan_log", indices = [Index("alarm_id"), Index("recorded_at")])
data class AdhanLogEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    @ColumnInfo(name = "alarm_id") val alarmId: String,
    val kind: String,
    val prayer: String?,
    @ColumnInfo(name = "scheduled_at") val scheduledAt: Long,
    val outcome: String,
    @ColumnInfo(name = "recorded_at") val recordedAt: Long,
)
