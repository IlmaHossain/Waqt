// Reminder rules: when inside a prayer window to fire (trigger), which sound to play,
// the resolved firing time, and the default rules applied after setup (FR-ADH-14).

package com.aimers.waqt.core.domain.model

import java.time.Instant
import java.time.LocalTime

/** When, inside a prayer window, the reminder fires (FR-ADH-02). Stored as a rule, never as a clock time. */
sealed interface ReminderTrigger {
    data object AtStart : ReminderTrigger

    data class AfterStart(val minutes: Int) : ReminderTrigger {
        init { require(minutes >= 0) { "minutes must be >= 0" } }
    }

    data class ExactTime(val time: LocalTime) : ReminderTrigger

    data class BeforeEnd(val minutes: Int) : ReminderTrigger {
        init { require(minutes >= 0) { "minutes must be >= 0" } }
    }
}

enum class AdhanSound {
    MAKKAH,
    MADINAH,
    MISHARY_ALAFASY,
    ABDUL_BASIT,
    BANGLADESHI_MUEZZIN,
    SHORT_TAKBIR,
    SOFT_CHIME,
    VIBRATE_ONLY,
    SILENT,
}

/** One prayer's reminder settings (FR-ADH-01). Fajr plays the Fajr version of the chosen adhan. */
data class ReminderRule(
    val prayer: Prayer,
    val enabled: Boolean,
    val trigger: ReminderTrigger,
    val sound: AdhanSound,
    val preReminderMinutes: Int? = null,
)

/**
 * A reminder rule resolved against one day's window.
 *
 * @property wasClamped true if the rule's raw time fell outside the window and was moved
 *   inside it; the editor shows a warning (FR-ADH-04).
 */
data class ResolvedReminder(
    val prayer: Prayer,
    val triggerAt: Instant,
    val wasClamped: Boolean,
)

/** Reminder defaults after setup (FR-ADH-14): five prayers on, at start, Makkah adhan; Sunrise off. */
object DefaultReminderRules {
    val all: List<ReminderRule> = Prayer.entries.map { prayer ->
        ReminderRule(
            prayer = prayer,
            enabled = prayer.isObligatory,
            trigger = ReminderTrigger.AtStart,
            sound = if (prayer.isObligatory) AdhanSound.MAKKAH else AdhanSound.SILENT,
        )
    }

    fun forPrayer(prayer: Prayer): ReminderRule = all[prayer.ordinal]
}
