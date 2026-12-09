// Immutable state for the Home screen. Holds domain data; text is formatted in the
// composables so it follows the current language without the ViewModel knowing about it.

package com.aimers.waqt.feature.home

import com.aimers.waqt.core.domain.model.TodayState

sealed interface HomeUiState {
    data object Loading : HomeUiState

    /** No location yet (should not happen after onboarding, but handled instead of crashing). */
    data object NoLocation : HomeUiState

    data class Ready(
        val today: TodayState,
    ) : HomeUiState
}
