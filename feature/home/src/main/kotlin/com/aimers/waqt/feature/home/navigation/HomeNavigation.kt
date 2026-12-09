// Type-safe route for the Times tab and the NavGraphBuilder entry that :app uses to add it.

package com.aimers.waqt.feature.home.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.feature.home.HomeRoute
import com.aimers.waqt.feature.home.monthly.MonthlyTableRoute
import com.aimers.waqt.feature.home.monthly.MonthlyTableViewModel
import kotlinx.serialization.Serializable

@Serializable
data object HomeDestination

/** @property epochDay the day to show; the default means today. */
@Serializable
data class MonthlyTableDestination(
    val epochDay: Long = MonthlyTableViewModel.NO_DATE,
)

fun NavGraphBuilder.monthlyTableScreen(onBack: () -> Unit) {
    composable<MonthlyTableDestination> { MonthlyTableRoute(onBack) }
}

fun NavGraphBuilder.homeScreen(
    onOpenLocation: () -> Unit,
    onOpenNotifications: () -> Unit,
    onEditReminder: (Prayer) -> Unit,
    onOpenMonthlyTable: () -> Unit,
) {
    composable<HomeDestination> {
        HomeRoute(
            onOpenLocation = onOpenLocation,
            onOpenNotifications = onOpenNotifications,
            onEditReminder = onEditReminder,
            onOpenMonthlyTable = onOpenMonthlyTable,
        )
    }
}
