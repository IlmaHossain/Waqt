// Localized prayer names and their one-letter icon tiles, shared by Home, onboarding and
// settings. Dhuhr is shown as Jumu'ah on Fridays (FR-HOME-05).

package com.aimers.waqt.core.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aimers.waqt.core.domain.model.Prayer

@StringRes
fun Prayer.nameRes(isJumuah: Boolean = false): Int =
    when (this) {
        Prayer.FAJR -> R.string.prayer_fajr
        Prayer.SUNRISE -> R.string.prayer_sunrise
        Prayer.DHUHR -> if (isJumuah) R.string.prayer_jumuah else R.string.prayer_dhuhr
        Prayer.ASR -> R.string.prayer_asr
        Prayer.MAGHRIB -> R.string.prayer_maghrib
        Prayer.ISHA -> R.string.prayer_isha
    }

@StringRes
fun Prayer.initialRes(): Int =
    when (this) {
        Prayer.FAJR -> R.string.prayer_fajr_initial
        Prayer.SUNRISE -> R.string.prayer_sunrise_initial
        Prayer.DHUHR -> R.string.prayer_dhuhr_initial
        Prayer.ASR -> R.string.prayer_asr_initial
        Prayer.MAGHRIB -> R.string.prayer_maghrib_initial
        Prayer.ISHA -> R.string.prayer_isha_initial
    }

@Composable
fun Prayer.label(isJumuah: Boolean = false): String = stringResource(nameRes(isJumuah))
