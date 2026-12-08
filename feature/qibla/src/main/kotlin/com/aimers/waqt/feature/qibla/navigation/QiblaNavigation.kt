// Type-safe route for the Qibla tab and the NavGraphBuilder entry :app uses.

package com.aimers.waqt.feature.qibla.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.aimers.waqt.feature.qibla.QiblaRoute
import kotlinx.serialization.Serializable

@Serializable
data object QiblaDestination

fun NavGraphBuilder.qiblaScreen() {
    composable<QiblaDestination> { QiblaRoute() }
}
