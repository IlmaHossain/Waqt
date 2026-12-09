// Activity-level ViewModel: loads the saved preferences once so the app knows whether to open
// onboarding or Home, and which theme to draw (FR-SET-02, FR-SET-03).

package com.aimers.waqt

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.usecase.ObserveAppPreferencesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface MainUiState {
    data object Loading : MainUiState

    data class Ready(
        val preferences: AppPreferences,
    ) : MainUiState
}

@HiltViewModel
class MainViewModel
    @Inject
    constructor(
        observeAppPreferences: ObserveAppPreferencesUseCase,
    ) : ViewModel() {
        val uiState: StateFlow<MainUiState> =
            observeAppPreferences()
                .map<AppPreferences, MainUiState> { MainUiState.Ready(it) }
                .stateIn(viewModelScope, SharingStarted.Eagerly, MainUiState.Loading)
    }
