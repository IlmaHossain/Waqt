// OnboardingViewModel against the real use cases with in-memory ports: language choice
// (FR-ONB-02), location detection and its failure states (FR-LOC-01), recommended method and
// madhab applied once per country (FR-ONB-03), and finishing setup (FR-ONB-01).

package com.aimers.waqt.feature.onboarding

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.aimers.waqt.core.domain.calculation.AdhanPrayerTimeCalculator
import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.CalculationMethod
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.City
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.LocalizedName
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.model.Madhab
import com.aimers.waqt.core.domain.repository.AppLanguageRepository
import com.aimers.waqt.core.domain.repository.AppPreferencesRepository
import com.aimers.waqt.core.domain.repository.CalculationSettingsRepository
import com.aimers.waqt.core.domain.repository.CityRepository
import com.aimers.waqt.core.domain.repository.DeviceLocationProvider
import com.aimers.waqt.core.domain.repository.LocationRepository
import com.aimers.waqt.core.domain.usecase.AppLanguageUseCase
import com.aimers.waqt.core.domain.usecase.ApplyRecommendedCalculationUseCase
import com.aimers.waqt.core.domain.usecase.CompleteOnboardingUseCase
import com.aimers.waqt.core.domain.usecase.DetectCurrentLocationUseCase
import com.aimers.waqt.core.domain.usecase.GetPrayerTimesForDateUseCase
import com.aimers.waqt.core.domain.usecase.GetTodayPrayerTimesUseCase
import com.aimers.waqt.core.domain.usecase.ObserveCalculationSettingsUseCase
import com.aimers.waqt.core.domain.usecase.ObserveLocationUseCase
import com.aimers.waqt.core.domain.usecase.SetLocationUseCase
import com.aimers.waqt.core.domain.usecase.UpdateCalculationSettingsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {
    private val dhakaCity =
        City(
            id = 1,
            name = LocalizedName("Dhaka", "ঢাকা"),
            region = null,
            countryCode = "BD",
            latitude = 23.8103,
            longitude = 90.4125,
            zoneId = ZoneId.of("Asia/Dhaka"),
        )
    private val location = MutableStateFlow<GeoLocation?>(null)
    private val locationMode = MutableStateFlow(LocationMode.GPS)
    private val settings = MutableStateFlow(CalculationSettings())
    private val preferences = MutableStateFlow(AppPreferences())
    private var language = AppLanguage.ENGLISH
    private var hasPermission = true
    private var coordinates: Pair<Double, Double>? = dhakaCity.latitude to dhakaCity.longitude
    private var nearestCity: City? = dhakaCity
    private val savedState = SavedStateHandle()

    @BeforeEach fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(): OnboardingViewModel {
        val clock = Clock.fixed(Instant.parse("2026-12-03T10:00:00+06:00"), ZoneOffset.UTC)
        val locationRepository =
            object : LocationRepository {
                override val currentLocation = location
                override val locationMode = this@OnboardingViewModelTest.locationMode

                override suspend fun setLocation(
                    location: GeoLocation,
                    mode: LocationMode,
                ) {
                    this@OnboardingViewModelTest.location.value = location
                    locationMode.value = mode
                }
            }
        val settingsRepository =
            object : CalculationSettingsRepository {
                override val settings = this@OnboardingViewModelTest.settings

                override suspend fun update(transform: (CalculationSettings) -> CalculationSettings) {
                    settings.value = transform(settings.value)
                }
            }
        val preferencesRepository =
            object : AppPreferencesRepository {
                override val preferences = this@OnboardingViewModelTest.preferences

                override suspend fun update(transform: (AppPreferences) -> AppPreferences) {
                    preferences.value = transform(preferences.value)
                }
            }
        return OnboardingViewModel(
            savedState,
            AppLanguageUseCase(
                object : AppLanguageRepository {
                    override fun currentLanguage() = language

                    override fun setLanguage(language: AppLanguage) {
                        this@OnboardingViewModelTest.language = language
                    }
                },
            ),
            DetectCurrentLocationUseCase(
                object : DeviceLocationProvider {
                    override fun hasPermission() = hasPermission

                    override suspend fun currentCoordinates() = coordinates
                },
                object : CityRepository {
                    override suspend fun search(
                        query: String,
                        limit: Int,
                    ) = emptyList<City>()

                    override suspend fun nearest(
                        latitude: Double,
                        longitude: Double,
                    ) = nearestCity
                },
            ),
            SetLocationUseCase(locationRepository),
            ApplyRecommendedCalculationUseCase(settingsRepository),
            UpdateCalculationSettingsUseCase(settingsRepository),
            CompleteOnboardingUseCase(locationRepository, preferencesRepository),
            GetTodayPrayerTimesUseCase(GetPrayerTimesForDateUseCase(AdhanPrayerTimeCalculator()), clock),
            ObserveLocationUseCase(locationRepository),
            ObserveCalculationSettingsUseCase(settingsRepository),
        )
    }

    @Test
    fun `FR-ONB-02 a chosen language is applied only on confirm`() {
        val viewModel = viewModel()
        assertEquals(AppLanguage.ENGLISH, viewModel.uiState.value.selectedLanguage)

        viewModel.selectLanguage(AppLanguage.BANGLA)
        assertEquals(AppLanguage.ENGLISH, language)

        viewModel.confirmLanguage()
        assertEquals(AppLanguage.BANGLA, language)
    }

    @Test
    fun `FR-LOC-01 a detected location is saved as GPS and step 3 is announced`() =
        runTest {
            val viewModel = viewModel()
            viewModel.eventFlow.test {
                viewModel.onLocationPermissionResult(granted = true)
                assertEquals(OnboardingEvent.LocationReady, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(LocationMode.GPS, locationMode.value)
            assertEquals("BD", location.value?.countryCode)
        }

    @Test
    fun `denied location permission shows NO_PERMISSION and saves nothing`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                viewModel.onLocationPermissionResult(granted = false)
                assertEquals(LocationStatus.NO_PERMISSION, expectMostRecentItem().locationStatus)
                cancelAndIgnoreRemainingEvents()
            }
            assertNull(location.value)
        }

    @Test
    fun `no GPS fix shows UNAVAILABLE`() =
        runTest {
            coordinates = null
            val viewModel = viewModel()
            viewModel.uiState.test {
                viewModel.detectLocation()
                assertEquals(LocationStatus.UNAVAILABLE, expectMostRecentItem().locationStatus)
                cancelAndIgnoreRemainingEvents()
            }
            assertNull(location.value)
        }

    @Test
    fun `detecting without the permission shows NO_PERMISSION`() =
        runTest {
            hasPermission = false
            val viewModel = viewModel()
            viewModel.uiState.test {
                viewModel.detectLocation()
                assertEquals(LocationStatus.NO_PERMISSION, expectMostRecentItem().locationStatus)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-ONB-04 the preview and recommendation appear once a location exists`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                assertNull(expectMostRecentItem().preview)
                viewModel.detectLocation()
                val state = expectMostRecentItem()
                assertNotNull(state.preview)
                assertEquals(CalculationMethod.KARACHI, state.recommended?.method)
                assertEquals(Madhab.HANAFI, state.recommended?.madhab)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-ONB-03 Bangladesh gets Karachi and Hanafi on the method step`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                viewModel.detectLocation()
                viewModel.onMethodStepShown()
                expectMostRecentItem()
                assertEquals(CalculationMethod.KARACHI, settings.value.method)
                assertEquals(Madhab.HANAFI, settings.value.madhab)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-ONB-03 coming back to the method step keeps the user's own madhab`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                viewModel.detectLocation()
                viewModel.onMethodStepShown()
                viewModel.selectMadhab(Madhab.SHAFI)
                viewModel.onMethodStepShown()
                expectMostRecentItem()
                assertEquals(Madhab.SHAFI, settings.value.madhab)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-ONB-03 a different country gets its own recommendation`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                viewModel.detectLocation()
                viewModel.onMethodStepShown()
                nearestCity = dhakaCity.copy(countryCode = "US")
                viewModel.detectLocation()
                viewModel.onMethodStepShown()
                expectMostRecentItem()
                assertEquals(CalculationMethod.NORTH_AMERICA, settings.value.method)
                assertEquals(Madhab.SHAFI, settings.value.madhab)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-ONB-01 finish without a location does nothing`() =
        runTest {
            val viewModel = viewModel()
            viewModel.eventFlow.test {
                viewModel.finish()
                expectNoEvents()
                cancelAndIgnoreRemainingEvents()
            }
            assertFalse(preferences.value.onboardingDone)
        }

    @Test
    fun `FR-ONB-01 finish with a location flips the flag and emits Finished`() =
        runTest {
            val viewModel = viewModel()
            viewModel.detectLocation()
            viewModel.eventFlow.test {
                assertEquals(OnboardingEvent.LocationReady, awaitItem())
                viewModel.finish()
                assertEquals(OnboardingEvent.Finished, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
            assertTrue(preferences.value.onboardingDone)
        }
}
