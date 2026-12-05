// Stateful entry point for Home: collects the ViewModel's state and passes plain values
// and callbacks to the stateless HomeScreen.

package com.aimers.waqt.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun HomeRoute(
    onOpenLocation: () -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(
        state = state,
        onOpenLocation = onOpenLocation,
        onToggleLanguage = viewModel::onToggleLanguage,
        onOpenNotifications = onOpenNotifications,
        onBellToggle = viewModel::onBellToggle,
        modifier = modifier,
    )
}
