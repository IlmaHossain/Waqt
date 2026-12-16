// The vibration pattern of a "Vibrate only" adhan, shared by the alarm service and the sound
// picker's preview (FR-ADH-08), so the preview feels exactly like the real alarm.

package com.aimers.waqt.core.alarm

internal object AlarmVibration {
    /** Off/on milliseconds: three 600 ms pulses. */
    val PATTERN = longArrayOf(0, 600, 400, 600, 400, 600)

    val DURATION_MS: Long get() = PATTERN.sum()
}
