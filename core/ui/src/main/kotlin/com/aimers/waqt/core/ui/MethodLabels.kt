// Localized names and short descriptions of calculation methods, madhabs and high-latitude
// rules, shared by onboarding step 3, the method picker and Settings (FR-PT-02…04).

package com.aimers.waqt.core.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aimers.waqt.core.domain.model.CalculationMethod
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.HighLatitudeRule
import com.aimers.waqt.core.domain.model.Madhab

@StringRes
fun CalculationMethod.titleRes(): Int =
    when (this) {
        CalculationMethod.KARACHI -> R.string.method_karachi
        CalculationMethod.MUSLIM_WORLD_LEAGUE -> R.string.method_mwl
        CalculationMethod.NORTH_AMERICA -> R.string.method_isna
        CalculationMethod.UMM_AL_QURA -> R.string.method_umm_al_qura
        CalculationMethod.EGYPTIAN -> R.string.method_egyptian
        CalculationMethod.DUBAI -> R.string.method_dubai
        CalculationMethod.QATAR -> R.string.method_qatar
        CalculationMethod.KUWAIT -> R.string.method_kuwait
        CalculationMethod.SINGAPORE -> R.string.method_singapore
        CalculationMethod.TURKEY -> R.string.method_turkey
        CalculationMethod.MOONSIGHTING_COMMITTEE -> R.string.method_moonsighting
        CalculationMethod.CUSTOM -> R.string.method_custom
    }

/** Short name used in Settings rows, e.g. "Karachi". */
@StringRes
fun CalculationMethod.shortTitleRes(): Int =
    when (this) {
        CalculationMethod.KARACHI -> R.string.method_karachi_short
        CalculationMethod.MUSLIM_WORLD_LEAGUE -> R.string.method_mwl_short
        CalculationMethod.NORTH_AMERICA -> R.string.method_isna
        CalculationMethod.UMM_AL_QURA -> R.string.method_umm_al_qura_short
        CalculationMethod.EGYPTIAN -> R.string.method_egyptian_short
        else -> titleRes()
    }

@StringRes
fun CalculationMethod.regionRes(): Int? =
    when (this) {
        CalculationMethod.KARACHI -> R.string.method_region_karachi
        CalculationMethod.MUSLIM_WORLD_LEAGUE -> R.string.method_region_mwl
        CalculationMethod.NORTH_AMERICA -> R.string.method_region_isna
        CalculationMethod.EGYPTIAN -> R.string.method_region_egyptian
        CalculationMethod.DUBAI -> R.string.method_region_dubai
        CalculationMethod.MOONSIGHTING_COMMITTEE -> R.string.method_region_moonsighting
        CalculationMethod.QATAR -> R.string.method_region_qatar
        CalculationMethod.KUWAIT -> R.string.method_region_kuwait
        CalculationMethod.SINGAPORE -> R.string.method_region_singapore
        CalculationMethod.TURKEY -> R.string.method_region_turkey
        else -> null
    }

/**
 * Fajr and Isha rule for a method, e.g. "Fajr 18° · Isha 18°" or "Fajr 18.5° · Isha 90 min after
 * Maghrib". Angles match the presets in the adhan2 engine.
 */
@Composable
fun anglesDescription(
    method: CalculationMethod,
    settings: CalculationSettings,
    formatter: WaqtFormatter,
): String {
    fun deg(value: Double) = formatter.digits(if (value % 1.0 == 0.0) value.toInt().toString() else value.toString())
    val (fajr, isha) =
        when (method) {
            CalculationMethod.KARACHI -> 18.0 to 18.0
            CalculationMethod.MUSLIM_WORLD_LEAGUE -> 18.0 to 17.0
            CalculationMethod.NORTH_AMERICA -> 15.0 to 15.0
            CalculationMethod.UMM_AL_QURA -> 18.5 to null
            CalculationMethod.EGYPTIAN -> 19.5 to 17.5
            CalculationMethod.DUBAI -> 18.2 to 18.2
            CalculationMethod.QATAR -> 18.0 to null
            CalculationMethod.KUWAIT -> 18.0 to 17.5
            CalculationMethod.SINGAPORE -> 20.0 to 18.0
            CalculationMethod.TURKEY -> 18.0 to 17.0
            CalculationMethod.MOONSIGHTING_COMMITTEE -> 18.0 to 18.0
            CalculationMethod.CUSTOM -> settings.customFajrAngle to settings.customIshaAngle
        }
    return if (isha == null) {
        stringResource(R.string.method_angles_interval, deg(fajr), formatter.number(ISHA_INTERVAL_MINUTES))
    } else {
        stringResource(R.string.method_angles, deg(fajr), deg(isha))
    }
}

private const val ISHA_INTERVAL_MINUTES = 90

@StringRes
fun Madhab.titleRes(): Int =
    when (this) {
        Madhab.HANAFI -> R.string.madhab_hanafi
        Madhab.SHAFI -> R.string.madhab_shafi
        Madhab.MALIKI -> R.string.madhab_maliki
        Madhab.HANBALI -> R.string.madhab_hanbali
    }

@StringRes
fun HighLatitudeRule?.titleRes(): Int =
    when (this) {
        null -> R.string.high_latitude_auto
        HighLatitudeRule.MIDDLE_OF_THE_NIGHT -> R.string.high_latitude_middle
        HighLatitudeRule.SEVENTH_OF_THE_NIGHT -> R.string.high_latitude_seventh
        HighLatitudeRule.TWILIGHT_ANGLE -> R.string.high_latitude_twilight
    }
