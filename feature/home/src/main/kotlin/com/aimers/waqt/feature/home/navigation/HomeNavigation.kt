// Type-safe route for the Times tab and the NavGraphBuilder entry that :app uses to add it.

package com.aimers.waqt.feature.home.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.feature.home.HomeRoute
import kotlinx.serialization.Serializable

@Serializable
data object HomeDestination

fun NavGraphBuilder.homeScreen(
    onOpenLocation: () -> Unit,
    onOpenNotifications: () -> Unit,
    onEditReminder: (Prayer) -> Unit,
) {
    composable<HomeDestination> {
        HomeRoute(onOpenLocation = onOpenLocation, onOpenNotifications = onOpenNotifications, onEditReminder = onEditReminder)
    }
}
