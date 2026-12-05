// Type-safe routes for the Settings tab and its sub-screens, and the NavGraphBuilder entries
// :app uses. City search and the method picker are also opened from onboarding.

package com.aimers.waqt.feature.settings.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.aimers.waqt.feature.settings.SettingsRoute
import com.aimers.waqt.feature.settings.calculation.AdjustmentsRoute
import com.aimers.waqt.feature.settings.calculation.HighLatitudeRoute
import com.aimers.waqt.feature.settings.calculation.MethodPickerRoute
import com.aimers.waqt.feature.settings.city.CitySearchRoute
import kotlinx.serialization.Serializable

@Serializable data object SettingsDestination

/** @property fromOnboarding true when opened from onboarding step 2 (then continues to step 3). */
@Serializable data class CitySearchDestination(val fromOnboarding: Boolean = false)

@Serializable data object MethodPickerDestination
@Serializable data object HighLatitudeDestination
@Serializable data object AdjustmentsDestination

fun NavGraphBuilder.settingsScreens(
    onBack: () -> Unit,
    onOpenCitySearch: () -> Unit,
    onOpenMethodPicker: () -> Unit,
    onOpenHighLatitude: () -> Unit,
    onOpenAdjustments: () -> Unit,
    onLocationChosen: (fromOnboarding: Boolean) -> Unit,
) {
    composable<SettingsDestination> {
        SettingsRoute(
            onOpenCitySearch = onOpenCitySearch,
            onOpenMethodPicker = onOpenMethodPicker,
            onOpenAdjustments = onOpenAdjustments,
        )
    }
    composable<CitySearchDestination> { entry ->
        val route = entry.toRoute<CitySearchDestination>()
        CitySearchRoute(onBack = onBack, onLocationChosen = { onLocationChosen(route.fromOnboarding) })
    }
    composable<MethodPickerDestination> { MethodPickerRoute(onBack = onBack, onOpenHighLatitude = onOpenHighLatitude) }
    composable<HighLatitudeDestination> { HighLatitudeRoute(onBack = onBack) }
    composable<AdjustmentsDestination> { AdjustmentsRoute(onBack = onBack) }
}
