// Reminder rules: when inside a prayer window to fire (trigger), which sound to play,
// the resolved firing time, and the default rules applied after setup (FR-ADH-14).

package com.aimers.waqt.core.domain.model

import java.time.Instant
import java.time.LocalTime

/** When, inside a prayer window, the reminder fires (FR-ADH-02). Stored as a rule, never as a clock time. */
sealed interface ReminderTrigger {
    data object AtStart : ReminderTrigger

    data class AfterStart(
        val minutes: Int,
    ) : ReminderTrigger {
        init {
            require(minutes >= 0) { "minutes must be >= 0" }
        }
    }

    data class ExactTime(
        val time: LocalTime,
    ) : ReminderTrigger

    data class BeforeEnd(
        val minutes: Int,
    ) : ReminderTrigger {
        init {
            require(minutes >= 0) { "minutes must be >= 0" }
        }
    }
}

/** Sound options (FR-ADH-06). Full adhan voices have a separate Fajr version (FR-ADH-07). */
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
    ;

    val isFullAdhan: Boolean get() = ordinal <= BANGLADESHI_MUEZZIN.ordinal

    /** True for options that play audio at all. */
    val hasAudio: Boolean get() = this != VIBRATE_ONLY && this != SILENT

    companion object {
        val fullAdhans: List<AdhanSound> = entries.filter { it.isFullAdhan }

        /**
         * Voices with a bundled, licensed recording; only these are offered, and a stored rule
         * with any other voice reads as MAKKAH. TODO(SRS-question): FR-ADH-06 asks for five
         * voices; more arrive once recordings are commissioned (open issue 2, decided 15 Dec 2026).
         */
        val recordedAdhans: List<AdhanSound> get() = listOf(MAKKAH)
    }
}

/**
 * One prayer's reminder settings (FR-ADH-01). Fajr plays the Fajr version of the chosen adhan.
 *
 * @property preReminderMinutes early heads-up this many minutes before the prayer starts, or
 *   `null` for none (FR-ADH-05).
 *
 * The per-prayer "play on silent" override (FR-ADH-17) is deferred to v1.1; every prayer follows
 * the global setting.
 */
data class ReminderRule(
    val prayer: Prayer,
    val enabled: Boolean,
    val trigger: ReminderTrigger,
    val sound: AdhanSound,
    val preReminderMinutes: Int? = null,
) {
    init {
        require(preReminderMinutes == null || preReminderMinutes in PRE_REMINDER_RANGE) {
            "pre-reminder must be in $PRE_REMINDER_RANGE"
        }
    }

    companion object {
        /** N for "after start" / "before end" / heads-up, SRS §6 validation rules. */
        val MINUTES_RANGE = 0..120
        val PRE_REMINDER_RANGE = 1..120
    }
}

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
    val all: List<ReminderRule> =
        Prayer.entries.map { prayer ->
            ReminderRule(
                prayer = prayer,
                enabled = prayer.isObligatory,
                trigger = ReminderTrigger.AtStart,
                sound = if (prayer.isObligatory) AdhanSound.MAKKAH else AdhanSound.SILENT,
            )
        }

    fun forPrayer(prayer: Prayer): ReminderRule = all[prayer.ordinal]
}
