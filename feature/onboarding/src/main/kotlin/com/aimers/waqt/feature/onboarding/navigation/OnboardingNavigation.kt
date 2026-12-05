// Onboarding nav graph: three type-safe step routes under one graph route, so the shared
// OnboardingViewModel lives as long as the graph. City search and the method picker live in
// :feature:settings; :app supplies those routes through the callbacks.

package com.aimers.waqt.feature.onboarding.navigation

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.aimers.waqt.feature.onboarding.LanguageStepScreen
import com.aimers.waqt.feature.onboarding.LocationStepScreen
import com.aimers.waqt.feature.onboarding.MethodStepScreen
import com.aimers.waqt.feature.onboarding.OnboardingEvent
import com.aimers.waqt.feature.onboarding.OnboardingViewModel
import kotlinx.serialization.Serializable

@Serializable data object OnboardingGraph
@Serializable data object LanguageStep
@Serializable data object LocationStep
@Serializable data object MethodStep

/**
 * @param onChooseCity open city search; :app returns to [MethodStep] after a city is picked.
 * @param onChangeMethod open the method picker.
 * @param onFinished setup done; :app replaces the graph with Home.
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
            val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                viewModel.onLocationPermissionResult(it)
            }
            OnboardingEvents(viewModel, onLocationReady = { navController.navigate(MethodStep) }, onFinished = onFinished)
            LocationStepScreen(
                status = state.locationStatus,
                onBack = navController::popBackStack,
                onUseMyLocation = { permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                onChooseCity = onChooseCity,
            )
        }
        composable<MethodStep> { entry ->
            val viewModel = entry.sharedViewModel(navController)
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            OnboardingEvents(viewModel, onLocationReady = {}, onFinished = onFinished)
            MethodStepScreen(
                state = state,
                onShown = viewModel::onMethodStepShown,
                onBack = navController::popBackStack,
                onChangeMethod = onChangeMethod,
                onSelectMadhab = viewModel::selectMadhab,
                onFinish = viewModel::finish,
            )
        }
    }
}

@Composable
private fun OnboardingEvents(viewModel: OnboardingViewModel, onLocationReady: () -> Unit, onFinished: () -> Unit) {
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
