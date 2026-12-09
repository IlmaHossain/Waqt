// The adhan audio policy as one pure function (FR-ADH-11, FR-ADH-17, AT-09, AT-13): given the
// phone's ringer and Do Not Disturb state and the user's settings, decide whether to play
// sound, vibrate only, or post a silent notification.

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.PlaybackMode
import com.aimers.waqt.core.domain.model.RingerMode

object AudioPolicy {
    /**
     * @param playOnSilent the effective setting: the prayer's override, else the global one.
     *
     * - Notifications blocked → nothing plays (FR-ADH-16: "Adhan is off"). Without a notification
     *   there is no Stop button or full-screen alert, so audio would be impossible to stop.
     * - The chosen sound caps the result: "Silent" never sounds, "Vibrate only" never plays audio.
     * - Do Not Disturb on and "Play during DND" off → silent notification (AT-09).
     * - Ringer on vibrate/silent and "Play when on silent" off → vibration only on vibrate,
     *   nothing on silent (AT-13). With it on, the adhan plays at alarm volume.
     */
    fun decide(
        sound: AdhanSound,
        ringerMode: RingerMode,
        dndActive: Boolean,
        playOnSilent: Boolean,
        playDuringDnd: Boolean,
        notificationsAllowed: Boolean = true,
    ): PlaybackMode {
        if (!notificationsAllowed) return PlaybackMode.SILENT
        if (sound == AdhanSound.SILENT) return PlaybackMode.SILENT
        if (dndActive && !playDuringDnd) return PlaybackMode.SILENT
        val byRinger =
            when (ringerMode) {
                RingerMode.NORMAL -> PlaybackMode.AUDIO
                RingerMode.VIBRATE -> if (playOnSilent) PlaybackMode.AUDIO else PlaybackMode.VIBRATE
                RingerMode.SILENT -> if (playOnSilent) PlaybackMode.AUDIO else PlaybackMode.SILENT
            }
        return if (sound == AdhanSound.VIBRATE_ONLY &&
            byRinger == PlaybackMode.AUDIO
        ) {
            PlaybackMode.VIBRATE
        } else {
            byRinger
        }
    }
}
