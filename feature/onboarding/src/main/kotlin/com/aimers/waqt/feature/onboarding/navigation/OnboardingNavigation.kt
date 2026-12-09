// Onboarding nav graph: three setup steps plus the permission explainers (FR-ONB-05) under one
// graph route, so the shared OnboardingViewModel lives as long as the graph. City search and the method picker live in
// :feature:settings; :app supplies those routes through the callbacks.

package com.aimers.waqt.feature.onboarding.navigation

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.aimers.waqt.core.ui.SystemSettingsIntents
import com.aimers.waqt.feature.onboarding.ExactAlarmPermissionScreen
import com.aimers.waqt.feature.onboarding.LanguageStepScreen
import com.aimers.waqt.feature.onboarding.LocationStepScreen
import com.aimers.waqt.feature.onboarding.MethodStepScreen
import com.aimers.waqt.feature.onboarding.NotificationPermissionScreen
import com.aimers.waqt.feature.onboarding.OnboardingEvent
import com.aimers.waqt.feature.onboarding.OnboardingViewModel
import kotlinx.serialization.Serializable

@Serializable data object OnboardingGraph

@Serializable data object LanguageStep

@Serializable data object LocationStep

@Serializable data object MethodStep

@Serializable data object NotificationPermissionStep

@Serializable data object ExactAlarmPermissionStep

/**
 * @param onChooseCity open city search; :app returns to [MethodStep] after a city is picked.
 * @param onChangeMethod open the method picker.
 * @param onFinished setup and permission steps done; :app continues to the reliability checklist.
 */
fun NavGraphBuilder.onboardingGraph(
    navController: NavController,
    onChooseCity: () -> Unit,
    onChangeMethod: () -> Unit,
    onFinished: () -> Unit,
) {
    navigation<OnboardingGraph>(startDestination = LanguageStep) {
        composable<LanguageStep> { entry ->
            val viewModel = entry.sharedViewModel(navController)
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            LanguageStepScreen(
                selected = state.selectedLanguage,
                onSelect = viewModel::selectLanguage,
                onContinue = {
                    // Navigate first: applying the language recreates the activity, and the
                    // restored back stack should already be on step 2 (FR-ONB-02).
                    navController.navigate(LocationStep)
                    viewModel.confirmLanguage()
                },
            )
        }
        composable<LocationStep> { entry ->
            val viewModel = entry.sharedViewModel(navController)
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val permissionLauncher =
                rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                    viewModel.onLocationPermissionResult(it)
                }
            OnboardingEvents(
                viewModel,
                onLocationReady = { navController.navigate(MethodStep) },
                onFinished = onFinished,
            )
            LocationStepScreen(
                status = state.locationStatus,
                onBack = navController::popBackStack,
                onUseMyLocation = { permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                onChooseCity = onChooseCity,
            )
        }
        composable<MethodStep> { entry ->
            val context = LocalContext.current
            val viewModel = entry.sharedViewModel(navController)
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            OnboardingEvents(
                viewModel,
                onLocationReady = {},
                onFinished = { navController.afterSetup(context, onFinished) },
            )
            MethodStepScreen(
                state = state,
                onShown = viewModel::onMethodStepShown,
                onBack = navController::popBackStack,
                onChangeMethod = onChangeMethod,
                onSelectMadhab = viewModel::selectMadhab,
                onFinish = viewModel::finish,
            )
        }
        composable<NotificationPermissionStep> {
            val context = LocalContext.current
            val next = { navController.afterNotifications(context, onFinished) }
            val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { next() }
            NotificationPermissionScreen(
                onAllow = {
                    if (Build.VERSION.SDK_INT >=
                        Build.VERSION_CODES.TIRAMISU
                    ) {
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        next()
                    }
                },
                onNotNow = next,
            )
        }
        composable<ExactAlarmPermissionStep> {
            val context = LocalContext.current
            var openedSettings by remember { mutableStateOf(false) }
            // Coming back from "Alarms & reminders": continue whatever the user chose.
            LifecycleResumeEffect(openedSettings) {
                if (openedSettings) onFinished()
                onPauseOrDispose { }
            }
            ExactAlarmPermissionScreen(
                onOpenSettings = {
                    openedSettings = true
                    SystemSettingsIntents.openExactAlarmSettings(context)
                },
                onSkip = onFinished,
            )
        }
    }
}

/** After "Finish setup": the notification explainer if needed, else the exact-alarm one, else done. */
private fun NavController.afterSetup(
    context: Context,
    onFinished: () -> Unit,
) {
    val needsNotifications =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationManagerCompat.from(context).areNotificationsEnabled()
    if (needsNotifications) navigate(NotificationPermissionStep) else afterNotifications(context, onFinished)
}

private fun NavController.afterNotifications(
    context: Context,
    onFinished: () -> Unit,
) {
    val needsExact =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    if (needsExact) navigate(ExactAlarmPermissionStep) else onFinished()
}

@Composable
private fun OnboardingEvents(
    viewModel: OnboardingViewModel,
    onLocationReady: () -> Unit,
    onFinished: () -> Unit,
) {
    LaunchedEffect(viewModel) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                OnboardingEvent.LocationReady -> onLocationReady()
                OnboardingEvent.Finished -> onFinished()
            }
        }
    }
}

/** The ViewModel stored on the graph's back-stack entry, shared by all steps. */
@Composable
private fun NavBackStackEntry.sharedViewModel(navController: NavController): OnboardingViewModel {
    val graphEntry = remember(this) { navController.getBackStackEntry(OnboardingGraph) }
    return hiltViewModel(graphEntry)
}
