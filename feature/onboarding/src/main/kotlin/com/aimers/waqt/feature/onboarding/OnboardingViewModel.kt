// One ViewModel for all onboarding steps, scoped to the onboarding nav graph so choices
// survive going back (FR-ONB-06) and the activity recreation a language change causes
// (FR-ONB-02). Each step saves its choice right away; "Finish setup" only flips the flag.

package com.aimers.waqt.feature.onboarding

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.DailyPrayerTimes
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.model.Madhab
import com.aimers.waqt.core.domain.model.RecommendedCalculation
import com.aimers.waqt.core.domain.usecase.AppLanguageUseCase
import com.aimers.waqt.core.domain.usecase.ApplyRecommendedCalculationUseCase
import com.aimers.waqt.core.domain.usecase.CompleteOnboardingUseCase
import com.aimers.waqt.core.domain.usecase.DetectCurrentLocationUseCase
import com.aimers.waqt.core.domain.usecase.DetectLocationResult
import com.aimers.waqt.core.domain.usecase.GetTodayPrayerTimesUseCase
import com.aimers.waqt.core.domain.usecase.ObserveCalculationSettingsUseCase
import com.aimers.waqt.core.domain.usecase.ObserveLocationUseCase
import com.aimers.waqt.core.domain.usecase.SetLocationUseCase
import com.aimers.waqt.core.domain.usecase.UpdateCalculationSettingsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** State of the "Use my location" action on step 2. */
enum class LocationStatus { IDLE, DETECTING, NO_PERMISSION, UNAVAILABLE }

data class OnboardingUiState(
    val selectedLanguage: AppLanguage,
    val locationStatus: LocationStatus = LocationStatus.IDLE,
    val location: GeoLocation? = null,
    val settings: CalculationSettings = CalculationSettings(),
    val recommended: CalculationSettings? = null,
    /** Today's times for the step-3 preview (FR-ONB-04). */
    val preview: DailyPrayerTimes? = null,
)

sealed interface OnboardingEvent {
    /** A location was found or chosen; go to step 3. */
    data object LocationReady : OnboardingEvent

    data object Finished : OnboardingEvent
}

@HiltViewModel
class OnboardingViewModel
    @Inject
    constructor(
        private val savedState: SavedStateHandle,
        private val appLanguage: AppLanguageUseCase,
        private val detectCurrentLocation: DetectCurrentLocationUseCase,
        private val setLocation: SetLocationUseCase,
        private val applyRecommendedCalculation: ApplyRecommendedCalculationUseCase,
        private val updateCalculationSettings: UpdateCalculationSettingsUseCase,
        private val completeOnboarding: CompleteOnboardingUseCase,
        private val getTodayPrayerTimes: GetTodayPrayerTimesUseCase,
        observeLocation: ObserveLocationUseCase,
        observeCalculationSettings: ObserveCalculationSettingsUseCase,
    ) : ViewModel() {
        private val selectedLanguage = MutableStateFlow(appLanguage.current())
        private val locationStatus = MutableStateFlow(LocationStatus.IDLE)

        private val events = Channel<OnboardingEvent>(Channel.BUFFERED)
        val eventFlow: Flow<OnboardingEvent> = events.receiveAsFlow()

        val uiState: StateFlow<OnboardingUiState> =
            combine(
                selectedLanguage,
                locationStatus,
                observeLocation.location,
                observeCalculationSettings(),
            ) { language, status, location, settings ->
                OnboardingUiState(
                    selectedLanguage = language,
                    locationStatus = status,
                    location = location,
                    settings = settings,
                    recommended = location?.let { RecommendedCalculation.forCountry(it.countryCode) },
                    preview = location?.let { getTodayPrayerTimes(it, settings) },
                )
            }.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                OnboardingUiState(selectedLanguage = selectedLanguage.value),
            )

        fun selectLanguage(language: AppLanguage) {
            selectedLanguage.value = language
        }

        /** Applies the language. The activity is recreated; this ViewModel and the back stack survive. */
        fun confirmLanguage() = appLanguage.set(selectedLanguage.value)

        fun onLocationPermissionResult(granted: Boolean) {
            if (granted) detectLocation() else locationStatus.value = LocationStatus.NO_PERMISSION
        }

        fun detectLocation() {
            if (locationStatus.value == LocationStatus.DETECTING) return
            locationStatus.value = LocationStatus.DETECTING
            viewModelScope.launch {
                when (val result = detectCurrentLocation()) {
                    is DetectLocationResult.Found -> {
                        setLocation(result.location, LocationMode.GPS)
                        locationStatus.value = LocationStatus.IDLE
                        events.send(OnboardingEvent.LocationReady)
                    }
                    DetectLocationResult.NoPermission -> locationStatus.value = LocationStatus.NO_PERMISSION
                    DetectLocationResult.Unavailable -> locationStatus.value = LocationStatus.UNAVAILABLE
                }
            }
        }

        /**
         * Pre-selects method and madhab for the location's country (FR-ONB-03), once per country,
         * so coming back to step 3 doesn't undo the user's own choice.
         */
        fun onMethodStepShown() {
            viewModelScope.launch {
                val location = uiState.first { it.location != null }.location ?: return@launch
                val country = location.countryCode.orEmpty()
                if (savedState.get<String>(KEY_RECOMMENDED_FOR) == country) return@launch
                savedState[KEY_RECOMMENDED_FOR] = country
                applyRecommendedCalculation(location)
            }
        }

        fun selectMadhab(madhab: Madhab) {
            viewModelScope.launch { updateCalculationSettings { it.copy(madhab = madhab) } }
        }

        fun finish() {
            viewModelScope.launch {
                if (completeOnboarding()) events.send(OnboardingEvent.Finished)
            }
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
            const val KEY_RECOMMENDED_FOR = "recommended_for_country"
        }
    }
