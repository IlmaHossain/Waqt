// Use cases for reading and changing user settings: calculation settings (FR-PT-02…05),
// app preferences (theme, dynamic colour, Hijri offset, FR-SET-01…03), language
// (FR-LANG-01), per-prayer adhan toggles (FR-HOME-03), the country-based recommendation and
// finishing onboarding.

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.RecommendedCalculation
import com.aimers.waqt.core.domain.repository.AppLanguageRepository
import com.aimers.waqt.core.domain.repository.AppPreferencesRepository
import com.aimers.waqt.core.domain.repository.CalculationSettingsRepository
import com.aimers.waqt.core.domain.repository.LocationRepository
import com.aimers.waqt.core.domain.repository.ReminderRuleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class ObserveCalculationSettingsUseCase
    @Inject
    constructor(
        private val repository: CalculationSettingsRepository,
    ) {
        operator fun invoke(): Flow<CalculationSettings> = repository.settings
    }

class UpdateCalculationSettingsUseCase
    @Inject
    constructor(
        private val repository: CalculationSettingsRepository,
    ) {
        // Alarms are rebooked by the scheduling observer when settings change (FR-ADH-13).
        suspend operator fun invoke(transform: (CalculationSettings) -> CalculationSettings) =
            repository.update(transform)
    }

class ObserveAppPreferencesUseCase
    @Inject
    constructor(
        private val repository: AppPreferencesRepository,
    ) {
        operator fun invoke(): Flow<AppPreferences> = repository.preferences
    }

class UpdateAppPreferencesUseCase
    @Inject
    constructor(
        private val repository: AppPreferencesRepository,
    ) {
        suspend operator fun invoke(transform: (AppPreferences) -> AppPreferences) = repository.update(transform)
    }

class AppLanguageUseCase
    @Inject
    constructor(
        private val repository: AppLanguageRepository,
    ) {
        fun current(): AppLanguage = repository.currentLanguage()

        /** Applies immediately; the platform recreates the activity in the new language. */
        fun set(language: AppLanguage) = repository.setLanguage(language)
    }

class SetPrayerAlertEnabledUseCase
    @Inject
    constructor(
        private val repository: ReminderRuleRepository,
    ) {
        // Alarms are rebooked by the scheduling observer when rules change (FR-ADH-15).
        suspend operator fun invoke(
            prayer: Prayer,
            enabled: Boolean,
        ) = repository.setEnabled(prayer, enabled)
    }

/**
 * Marks setup done (FR-ONB-01). Each onboarding step saves its own choice as it goes, so this
 * only checks a location exists and flips the flag.
 * @return false if no location has been chosen yet.
 */
class CompleteOnboardingUseCase
    @Inject
    constructor(
        private val locationRepository: LocationRepository,
        private val appPreferencesRepository: AppPreferencesRepository,
    ) {
        suspend operator fun invoke(): Boolean {
            if (locationRepository.currentLocation.first() == null) return false
            appPreferencesRepository.update { it.copy(onboardingDone = true) }
            // The scheduling observer sees onboardingDone flip and books the defaults (FR-ADH-14).
            return true
        }
    }

/** Applies the method/madhab recommended for the location's country (FR-ONB-03). */
class ApplyRecommendedCalculationUseCase
    @Inject
    constructor(
        private val calculationSettingsRepository: CalculationSettingsRepository,
    ) {
        suspend operator fun invoke(location: GeoLocation) {
            val recommended = RecommendedCalculation.forCountry(location.countryCode)
            calculationSettingsRepository.update { it.copy(method = recommended.method, madhab = recommended.madhab) }
        }
    }
