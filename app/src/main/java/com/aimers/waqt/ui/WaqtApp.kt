// App shell: one NavHost for onboarding, the four tabs and their sub-screens, plus the bottom
// bar (shown only on the tabs). Also keeps status-bar icons readable over the dark hero.

package com.aimers.waqt.ui

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.feature.calendar.calendarScreen
import com.aimers.waqt.feature.home.navigation.HomeDestination
import com.aimers.waqt.feature.home.navigation.MonthlyTableDestination
import com.aimers.waqt.feature.home.navigation.homeScreen
import com.aimers.waqt.feature.home.navigation.monthlyTableScreen
import com.aimers.waqt.feature.onboarding.navigation.LanguageStep
import com.aimers.waqt.feature.onboarding.navigation.MethodStep
import com.aimers.waqt.feature.onboarding.navigation.OnboardingGraph
import com.aimers.waqt.feature.onboarding.navigation.onboardingGraph
import com.aimers.waqt.feature.qibla.navigation.qiblaScreen
import com.aimers.waqt.feature.reminder.navigation.ReminderEditorDestination
import com.aimers.waqt.feature.reminder.navigation.RemindersDestination
import com.aimers.waqt.feature.reminder.navigation.reminderScreens
import com.aimers.waqt.feature.settings.navigation.AdjustmentsDestination
import com.aimers.waqt.feature.settings.navigation.CitySearchDestination
import com.aimers.waqt.feature.settings.navigation.DiagnosticsDestination
import com.aimers.waqt.feature.settings.navigation.HighLatitudeDestination
import com.aimers.waqt.feature.settings.navigation.MethodPickerDestination
import com.aimers.waqt.feature.settings.navigation.ReliabilityDestination
import com.aimers.waqt.feature.settings.navigation.settingsScreens
import com.aimers.waqt.navigation.TopLevelDestination

@Composable
fun WaqtApp(
    onboardingDone: Boolean,
    darkTheme: Boolean,
) {
    val navController = rememberNavController()
    // Decided once: later changes are handled by navigating, not by swapping the graph.
    val startDestination: Any = remember { if (onboardingDone) HomeDestination else OnboardingGraph }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val currentTab = TopLevelDestination.entries.firstOrNull { destination.isRoute(it.routeClass) }

    StatusBarIcons(
        lightIcons =
            darkTheme || destination.isRoute(HomeDestination::class) || destination.isRoute(LanguageStep::class),
    )

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.weight(1f)) {
            WaqtNavHost(navController, startDestination)
        }
        if (currentTab != null) {
            BottomBar(currentTab) { tab -> navController.navigateToTab(tab) }
        }
    }
}

@Composable
private fun WaqtNavHost(
    navController: NavHostController,
    startDestination: Any,
) {
    NavHost(navController = navController, startDestination = startDestination) {
        onboardingGraph(
            navController = navController,
            onChooseCity = { navController.navigate(CitySearchDestination(fromOnboarding = true)) },
            onChangeMethod = { navController.navigate(MethodPickerDestination) },
            // Setup is saved; finish with the reliability checklist, then Home (navigation map).
            onFinished = { navController.navigate(ReliabilityDestination(fromOnboarding = true)) },
        )
        homeScreen(
            onOpenLocation = { navController.navigate(CitySearchDestination()) },
            onOpenNotifications = { navController.navigate(RemindersDestination) },
            onEditReminder = { navController.navigate(ReminderEditorDestination(it)) },
            onOpenMonthlyTable = { navController.navigate(MonthlyTableDestination()) },
        )
        reminderScreens(navController)
        qiblaScreen()
        monthlyTableScreen(onBack = navController::popBackStack)
        calendarScreen(onOpenPrayerTimes = { navController.navigate(MonthlyTableDestination(it.toEpochDay())) })
        settingsScreens(
            onBack = navController::popBackStack,
            onOpenCitySearch = { navController.navigate(CitySearchDestination()) },
            onOpenMethodPicker = { navController.navigate(MethodPickerDestination) },
            onOpenHighLatitude = { navController.navigate(HighLatitudeDestination) },
            onOpenAdjustments = { navController.navigate(AdjustmentsDestination) },
            onOpenReminders = { navController.navigate(RemindersDestination) },
            onOpenReliability = { navController.navigate(ReliabilityDestination()) },
            onOpenDiagnostics = { navController.navigate(DiagnosticsDestination) },
            onReliabilityDone = { fromOnboarding ->
                if (fromOnboarding) {
                    navController.navigate(HomeDestination) {
                        popUpTo(OnboardingGraph) { inclusive = true }
                    }
                } else {
                    navController.popBackStack()
                }
            },
            onLocationChosen = { fromOnboarding ->
                if (fromOnboarding) {
                    navController.navigate(MethodStep) {
                        popUpTo<CitySearchDestination> { inclusive = true }
                    }
                } else {
                    navController.popBackStack()
                }
            },
        )
    }
}

@Composable
private fun BottomBar(
    current: TopLevelDestination,
    onSelect: (TopLevelDestination) -> Unit,
) {
    val colors = WaqtTheme.colors
    Column {
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant))
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
            TopLevelDestination.entries.forEach { tab ->
                val selected = tab == current
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelect(tab) },
                    icon = { Icon(tab.icon, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    // One line that shrinks to fit at large font sizes instead of breaking mid-word.
                    label = {
                        Text(
                            stringResource(tab.label),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            autoSize =
                                TextAutoSize.StepBased(
                                    minFontSize = 9.sp,
                                    maxFontSize = MaterialTheme.typography.bodyMedium.fontSize,
                                ),
                        )
                    },
                    colors =
                        NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.primaryText,
                            selectedTextColor = colors.primaryText,
                            indicatorColor = colors.navIndicator,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                )
            }
        }
    }
}

/** Standard tab switching: one copy of each tab, state saved and restored. */
private fun NavHostController.navigateToTab(tab: TopLevelDestination) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private fun NavDestination?.isRoute(route: kotlin.reflect.KClass<*>): Boolean =
    this?.hierarchy?.any { it.hasRoute(route) } == true

@Composable
private fun StatusBarIcons(lightIcons: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !lightIcons
    }
}
