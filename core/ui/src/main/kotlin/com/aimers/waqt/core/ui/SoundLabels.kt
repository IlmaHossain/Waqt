// Localized names and short descriptions of adhan sounds (FR-ADH-06), shared by the reminder
// editor, sound picker, reminders list and the adhan screen.

package com.aimers.waqt.core.ui

import androidx.annotation.StringRes
import com.aimers.waqt.core.domain.model.AdhanSound

@StringRes
fun AdhanSound.titleRes(): Int =
    when (this) {
        AdhanSound.MAKKAH -> R.string.sound_makkah
        AdhanSound.MADINAH -> R.string.sound_madinah
        AdhanSound.MISHARY_ALAFASY -> R.string.sound_alafasy
        AdhanSound.ABDUL_BASIT -> R.string.sound_abdul_basit
        AdhanSound.BANGLADESHI_MUEZZIN -> R.string.sound_bangladesh
        AdhanSound.SHORT_TAKBIR -> R.string.sound_takbir
        AdhanSound.SOFT_CHIME -> R.string.sound_chime
        AdhanSound.VIBRATE_ONLY -> R.string.sound_vibrate
        AdhanSound.SILENT -> R.string.sound_silent
    }

/** Second line: the mosque or country for voices, the length for short sounds. */
@StringRes
fun AdhanSound.detailRes(): Int =
    when (this) {
        AdhanSound.MAKKAH -> R.string.sound_makkah_detail
        AdhanSound.MADINAH -> R.string.sound_madinah_detail
        AdhanSound.MISHARY_ALAFASY -> R.string.sound_alafasy_detail
        AdhanSound.ABDUL_BASIT -> R.string.sound_abdul_basit_detail
        AdhanSound.BANGLADESHI_MUEZZIN -> R.string.sound_bangladesh_detail
        AdhanSound.SHORT_TAKBIR -> R.string.sound_takbir_detail
        AdhanSound.SOFT_CHIME -> R.string.sound_chime_detail
        AdhanSound.VIBRATE_ONLY -> R.string.sound_vibrate_detail
        AdhanSound.SILENT -> R.string.sound_silent_detail
    }
