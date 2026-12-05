// Home screen ViewModel: turns the live TodayState stream into HomeUiState and handles the
// bell toggles (FR-HOME-03) and the EN/বাং language chip (FR-LANG-01).

package com.aimers.waqt.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.usecase.AppLanguageUseCase
import com.aimers.waqt.core.domain.usecase.ObserveTodayUseCase
import com.aimers.waqt.core.domain.usecase.SetPrayerAlertEnabledUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    observeToday: ObserveTodayUseCase,
    private val setPrayerAlertEnabled: SetPrayerAlertEnabledUseCase,
    private val appLanguage: AppLanguageUseCase,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = observeToday()
        .map { today -> if (today == null) HomeUiState.NoLocation else HomeUiState.Ready(today) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), HomeUiState.Loading)

    fun onBellToggle(prayer: Prayer, enabled: Boolean) {
        viewModelScope.launch { setPrayerAlertEnabled(prayer, enabled) }
    }

    fun onToggleLanguage() {
        val next = if (appLanguage.current() == AppLanguage.BANGLA) AppLanguage.ENGLISH else AppLanguage.BANGLA
        appLanguage.set(next)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
