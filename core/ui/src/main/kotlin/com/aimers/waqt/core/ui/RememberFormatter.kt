// Builds WaqtFormatter from string resources: remembered per language in Compose, or created
// directly from a Context for notifications and services. Also exposes the
// current AppLanguage, derived from the configuration (the per-app locale is the only
// source of truth).

package com.aimers.waqt.core.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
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

/**
 * Prayer-based day parts for Bangla times (FR-LANG-03). The app provides one built from the
 * current location and calculation settings; without it (e.g. before setup) clock hours are used.
 */
val LocalDayPartSource = staticCompositionLocalOf<DayPartSource?> { null }

@Composable
fun rememberWaqtFormatter(): WaqtFormatter {
    val language = currentAppLanguage()
    val context = LocalContext.current
    val dayParts = LocalDayPartSource.current
    return remember(language, context.resources, dayParts) { waqtFormatter(context, language, dayParts) }
}

/** Non-Compose version for notifications and services, using [context]'s resources. */
fun waqtFormatter(
    context: Context,
    language: AppLanguage = context.appLanguage(),
    dayParts: DayPartSource? = null,
): WaqtFormatter {
    val resources = context.resources
    return WaqtFormatter(
        language = language,
        labels =
            FormatterLabels(
                am = resources.getString(R.string.time_am),
                pm = resources.getString(R.string.time_pm),
                dayParts =
                    DayPartLabels(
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
        dayParts = dayParts,
    )
}

/** The language [Context]'s resources are in. */
fun Context.appLanguage(): AppLanguage {
    val locales = resources.configuration.locales
    return if (!locales.isEmpty && locales[0].language == "bn") AppLanguage.BANGLA else AppLanguage.ENGLISH
}
