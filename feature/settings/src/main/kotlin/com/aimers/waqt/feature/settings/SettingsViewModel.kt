// Settings screen ViewModel: combines location, calculation settings, preferences, today's Asr
// time, reminder rules and failing reliability checks into one state, and applies changes
// through use cases (FR-SET-01…03, FR-REL-03).

package com.aimers.waqt.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.DailyPrayerTimes
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.model.Madhab
import com.aimers.waqt.core.domain.model.ReliabilityCheck
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.model.ThemeMode
import com.aimers.waqt.core.domain.usecase.AppLanguageUseCase
import com.aimers.waqt.core.domain.usecase.GetReliabilityChecklistUseCase
import com.aimers.waqt.core.domain.usecase.GetTodayPrayerTimesUseCase
import com.aimers.waqt.core.domain.usecase.ObserveAppPreferencesUseCase
import com.aimers.waqt.core.domain.usecase.ObserveCalculationSettingsUseCase
import com.aimers.waqt.core.domain.usecase.ObserveLocationUseCase
import com.aimers.waqt.core.domain.usecase.ObserveReminderRulesUseCase
import com.aimers.waqt.core.domain.usecase.UpdateAppPreferencesUseCase
import com.aimers.waqt.core.domain.usecase.UpdateCalculationSettingsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val location: GeoLocation? = null,
    val locationMode: LocationMode = LocationMode.GPS,
    val settings: CalculationSettings = CalculationSettings(),
    val preferences: AppPreferences = AppPreferences(),
    /** Today's times, for "Asr at 2× shadow · 3:36 PM". */
    val today: DailyPrayerTimes? = null,
    val rules: List<ReminderRule> = emptyList(),
    /** Failing reliability checks, for the warning row (FR-REL-03). */
    val failingChecks: List<ReliabilityCheck> = emptyList(),
)

@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        observeLocation: ObserveLocationUseCase,
        observeCalculationSettings: ObserveCalculationSettingsUseCase,
        observeAppPreferences: ObserveAppPreferencesUseCase,
        private val getTodayPrayerTimes: GetTodayPrayerTimesUseCase,
        private val updateCalculationSettings: UpdateCalculationSettingsUseCase,
        private val updateAppPreferences: UpdateAppPreferencesUseCase,
        private val appLanguage: AppLanguageUseCase,
        observeRules: ObserveReminderRulesUseCase,
        private val getChecklist: GetReliabilityChecklistUseCase,
    ) : ViewModel() {
        private val failing = MutableStateFlow<List<ReliabilityCheck>>(emptyList())

        val uiState: StateFlow<SettingsUiState> =
            combine(
                combine(observeLocation.location, observeLocation.mode, ::Pair),
                observeCalculationSettings(),
                observeAppPreferences(),
                observeRules(),
                failing,
            ) { (location, mode), settings, preferences, rules, failingChecks ->
                SettingsUiState(
                    location,
                    mode,
                    settings,
                    preferences,
                    location?.let {
                        getTodayPrayerTimes(it, settings)
                    },
                    rules,
                    failingChecks,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SettingsUiState())

        /** Re-reads the reliability checks; the fixes happen in system settings, so call on resume. */
        fun refreshChecks() = launch { failing.value = getChecklist().filterNot { it.passed }.map { it.check } }

        fun setMadhab(madhab: Madhab) = launch { updateCalculationSettings { it.copy(madhab = madhab) } }

        fun setLanguage(language: AppLanguage) = appLanguage.set(language)

        /** Steps from the offset in effect (the location's default until the user sets one), FR-CAL-03. */
        fun changeHijriOffset(delta: Int) =
            launch {
                val zone = uiState.value.location?.zoneId ?: java.time.ZoneOffset.UTC
                updateAppPreferences {
                    it.copy(
                        hijriOffsetDays =
                            (
                                it.effectiveHijriOffset(
                                    zone,
                                ) + delta
                            ).coerceIn(AppPreferences.HIJRI_OFFSET_RANGE),
                        hijriOffsetUserSet = true,
                    )
                }
            }

        /** Back to the location's default (−1 in Bangladesh, 0 elsewhere). */
        fun resetHijriOffset() =
            launch { updateAppPreferences { it.copy(hijriOffsetDays = 0, hijriOffsetUserSet = false) } }

        fun setThemeMode(mode: ThemeMode) = launch { updateAppPreferences { it.copy(themeMode = mode) } }

        fun setDynamicColor(enabled: Boolean) = launch { updateAppPreferences { it.copy(useDynamicColor = enabled) } }

        private fun launch(block: suspend () -> Unit) {
            viewModelScope.launch { block() }
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
