// Type-safe route for the Calendar tab and the NavGraphBuilder entry :app uses.

package com.aimers.waqt.feature.calendar

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
data object CalendarDestination

fun NavGraphBuilder.calendarScreen(onOpenPrayerTimes: (LocalDate) -> Unit) {
    composable<CalendarDestination> { CalendarRoute(onOpenPrayerTimes) }
}
