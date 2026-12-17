// Activity-level ViewModel: loads the saved preferences once so the app knows whether to open
// onboarding or Home, and which theme to draw (FR-SET-02, FR-SET-03). Also supplies the
// prayer-based day parts that Bangla times use on every screen (FR-LANG-03).

package com.aimers.waqt

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.usecase.GetDayPartUseCase
import com.aimers.waqt.core.domain.usecase.ObserveAppPreferencesUseCase
import com.aimers.waqt.core.domain.usecase.ObserveCalculationSettingsUseCase
import com.aimers.waqt.core.domain.usecase.ObserveLocationUseCase
import com.aimers.waqt.core.domain.usecase.RefreshLocationIfMovedUseCase
import com.aimers.waqt.core.ui.DayPartSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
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
        observeLocation: ObserveLocationUseCase,
        observeCalculationSettings: ObserveCalculationSettingsUseCase,
        getDayPart: GetDayPartUseCase,
        private val refreshLocationIfMoved: RefreshLocationIfMovedUseCase,
    ) : ViewModel() {
        /** On app open in GPS mode, follows the user to a new city more than 10 km away (FR-LOC-04). */
        fun onAppOpened() {
            viewModelScope.launch { refreshLocationIfMoved() }
        }

        /** `null` until a location is set; the formatter then falls back to clock hours. */
        val dayPartSource: StateFlow<DayPartSource?> =
            combine(observeLocation.location, observeCalculationSettings()) { location, settings ->
                location?.let { DayPartSource { instant, _ -> getDayPart(instant, it, settings) } }
            }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

        val uiState: StateFlow<MainUiState> =
            observeAppPreferences()
                .map<AppPreferences, MainUiState> { MainUiState.Ready(it) }
                .stateIn(viewModelScope, SharingStarted.Eagerly, MainUiState.Loading)
    }
