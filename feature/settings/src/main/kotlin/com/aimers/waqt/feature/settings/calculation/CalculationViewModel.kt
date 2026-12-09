// Shared ViewModel for the calculation sub-screens (method picker, high-latitude rule, manual
// adjustments): exposes the current settings and the country's recommendation, and saves edits.

package com.aimers.waqt.feature.settings.calculation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aimers.waqt.core.domain.model.CalculationMethod
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.HighLatitudeRule
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.RecommendedCalculation
import com.aimers.waqt.core.domain.usecase.ObserveCalculationSettingsUseCase
import com.aimers.waqt.core.domain.usecase.ObserveLocationUseCase
import com.aimers.waqt.core.domain.usecase.UpdateCalculationSettingsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CalculationUiState(
    val settings: CalculationSettings = CalculationSettings(),
    val recommendedMethod: CalculationMethod? = null,
)

@HiltViewModel
class CalculationViewModel
    @Inject
    constructor(
        observeCalculationSettings: ObserveCalculationSettingsUseCase,
        observeLocation: ObserveLocationUseCase,
        private val updateCalculationSettings: UpdateCalculationSettingsUseCase,
    ) : ViewModel() {
        val uiState: StateFlow<CalculationUiState> =
            combine(observeCalculationSettings(), observeLocation.location) { settings, location ->
                CalculationUiState(settings, location?.let { RecommendedCalculation.forCountry(it.countryCode).method })
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CalculationUiState())

        fun selectMethod(method: CalculationMethod) = update { it.copy(method = method) }

        fun changeCustomAngle(
            fajr: Boolean,
            delta: Double,
        ) = update {
            fun step(value: Double) = (Math.round((value + delta) * 2) / 2.0).coerceIn(CalculationSettings.ANGLE_RANGE)
            if (fajr) {
                it.copy(
                    customFajrAngle = step(it.customFajrAngle),
                )
            } else {
                it.copy(customIshaAngle = step(it.customIshaAngle))
            }
        }

        fun selectHighLatitudeRule(rule: HighLatitudeRule?) = update { it.copy(highLatitudeRule = rule) }

        fun changeAdjustment(
            prayer: Prayer,
            delta: Int,
        ) = update {
            val value = (it.adjustmentFor(prayer) + delta).coerceIn(CalculationSettings.ADJUSTMENT_RANGE)
            it.copy(adjustmentsMinutes = it.adjustmentsMinutes + (prayer to value))
        }

        fun resetAdjustments() = update { it.copy(adjustmentsMinutes = emptyMap()) }

        private fun update(transform: (CalculationSettings) -> CalculationSettings) {
            viewModelScope.launch { updateCalculationSettings(transform) }
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
