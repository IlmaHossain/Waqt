// Room row for one prayer's reminder rule (SRS §6 `reminder_rule`, FR-ADH-01). The rule is
// stored, never a clock time: triggerType + triggerValue are resolved per day.

package com.aimers.waqt.core.database.reminder

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * @property prayer Prayer enum name.
 * @property triggerType AT_START, AFTER_START, EXACT_TIME or BEFORE_END.
 * @property triggerValue minutes for AFTER_START / BEFORE_END, minute-of-day for EXACT_TIME.
 * @property sound AdhanSound enum name.
 */
@Entity(tableName = "reminder_rule")
data class ReminderRuleEntity(
    @PrimaryKey val prayer: String,
    val enabled: Boolean,
    @ColumnInfo(name = "trigger_type") val triggerType: String,
    @ColumnInfo(name = "trigger_value") val triggerValue: Int?,
    val sound: String,
    @ColumnInfo(name = "pre_reminder_min") val preReminderMinutes: Int?,
    /** Per-prayer "play on silent" override; null follows the global setting (FR-ADH-17). Added in v2. */
    @ColumnInfo(name = "play_on_silent") val playOnSilent: Boolean? = null,
)
