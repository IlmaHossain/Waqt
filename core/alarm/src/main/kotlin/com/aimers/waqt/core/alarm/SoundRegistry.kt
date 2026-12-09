// Maps each AdhanSound (and its Fajr version, FR-ADH-07) to a bundled raw resource.
// Every voice shares one regular and one Fajr recording. See core/alarm/sounds/README.md for
// sources, licences and what is missing.

package com.aimers.waqt.core.alarm

import androidx.annotation.RawRes
import com.aimers.waqt.core.domain.model.AdhanSound

object SoundRegistry {
    /** @return the resource to play, or `null` for vibrate-only and silent. */
    @RawRes
    fun resourceFor(
        sound: AdhanSound,
        fajrVersion: Boolean,
    ): Int? =
        when (sound) {
            // TODO(SRS-question): real recordings pending licensing (PLAN.md open question).
            AdhanSound.MAKKAH,
            AdhanSound.MADINAH,
            AdhanSound.MISHARY_ALAFASY,
            AdhanSound.ABDUL_BASIT,
            AdhanSound.BANGLADESHI_MUEZZIN,
            -> if (fajrVersion) R.raw.adhan_fajr else R.raw.adhan_regular
            AdhanSound.SHORT_TAKBIR -> R.raw.takbir_placeholder
            AdhanSound.SOFT_CHIME -> R.raw.soft_chime
            AdhanSound.VIBRATE_ONLY, AdhanSound.SILENT -> null
        }
}
