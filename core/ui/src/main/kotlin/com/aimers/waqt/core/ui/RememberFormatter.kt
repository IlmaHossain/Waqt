// Composable glue: reads the formatter's words from string resources for the current
// configuration language and remembers one WaqtFormatter per language. Also exposes the
// current AppLanguage, derived from the configuration (the per-app locale is the only
// source of truth).

package com.aimers.waqt.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.aimers.waqt.core.domain.model.AppLanguage

/** The UI language the app is currently rendered in. */
@Composable
@ReadOnlyComposable
fun currentAppLanguage(): AppLanguage {
    val locales = LocalConfiguration.current.locales
    return if (!locales.isEmpty && locales[0].language == "bn") AppLanguage.BANGLA else AppLanguage.ENGLISH
}

@Composable
fun rememberWaqtFormatter(): WaqtFormatter {
    val language = currentAppLanguage()
    val resources = LocalContext.current.resources
    return remember(language, resources) {
        WaqtFormatter(
            language = language,
            labels = FormatterLabels(
                am = resources.getString(R.string.time_am),
                pm = resources.getString(R.string.time_pm),
                dayParts = DayPartLabels(
                    dawn = resources.getString(R.string.day_part_dawn),
                    morning = resources.getString(R.string.day_part_morning),
                    noon = resources.getString(R.string.day_part_noon),
                    afternoon = resources.getString(R.string.day_part_afternoon),
                    evening = resources.getString(R.string.day_part_evening),
                    night = resources.getString(R.string.day_part_night),
                ),
                gregorianMonths = resources.getStringArray(R.array.gregorian_months).toList(),
                weekdays = resources.getStringArray(R.array.weekdays).toList(),
                hijriMonths = resources.getStringArray(R.array.hijri_months).toList(),
                hijriEra = resources.getString(R.string.hijri_era),
            ),
        )
    }
}
