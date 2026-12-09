// SettingsViewModel against the real use cases with in-memory ports: the combined state, madhab
// and Hijri offset limits (FR-CAL-03), theme options, language, and the failing reliability
// checks behind the warning row (FR-REL-03).

package com.aimers.waqt.feature.settings

import app.cash.turbine.test
import com.aimers.waqt.core.domain.calculation.AdhanPrayerTimeCalculator
import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.DefaultReminderRules
import com.aimers.waqt.core.domain.model.DeviceStatus
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.model.Madhab
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReliabilityCheck
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.model.RingerMode
import com.aimers.waqt.core.domain.model.ThemeMode
import com.aimers.waqt.core.domain.repository.AppLanguageRepository
import com.aimers.waqt.core.domain.repository.AppPreferencesRepository
import com.aimers.waqt.core.domain.repository.CalculationSettingsRepository
import com.aimers.waqt.core.domain.repository.DeviceStatusProvider
import com.aimers.waqt.core.domain.repository.LocationRepository
import com.aimers.waqt.core.domain.repository.ReminderRuleRepository
import com.aimers.waqt.core.domain.usecase.AppLanguageUseCase
import com.aimers.waqt.core.domain.usecase.GetPrayerTimesForDateUseCase
import com.aimers.waqt.core.domain.usecase.GetReliabilityChecklistUseCase
import com.aimers.waqt.core.domain.usecase.GetTodayPrayerTimesUseCase
import com.aimers.waqt.core.domain.usecase.ObserveAppPreferencesUseCase
import com.aimers.waqt.core.domain.usecase.ObserveCalculationSettingsUseCase
import com.aimers.waqt.core.domain.usecase.ObserveLocationUseCase
import com.aimers.waqt.core.domain.usecase.ObserveReminderRulesUseCase
import com.aimers.waqt.core.domain.usecase.UpdateAppPreferencesUseCase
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
class SettingsViewModelTest {
    private val dhaka = GeoLocation(latitude = 23.8103, longitude = 90.4125, zoneId = ZoneId.of("Asia/Dhaka"))
    private val location = MutableStateFlow<GeoLocation?>(dhaka)
    private val settings = MutableStateFlow(CalculationSettings())
    private val preferences = MutableStateFlow(AppPreferences())
    private var language = AppLanguage.ENGLISH
    private var status = deviceStatus()

    @BeforeEach fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun tearDown() = Dispatchers.resetMain()

    private fun deviceStatus(
        notifications: Boolean = true,
        exactAlarms: Boolean = true,
        battery: Boolean = true,
    ) = DeviceStatus(
        notificationsAllowed = notifications,
        exactAlarmsAllowed = exactAlarms,
        fullScreenAllowed = true,
        batteryUnrestricted = battery,
        dndActive = false,
        ringerMode = RingerMode.NORMAL,
        alarmVolumePercent = 80,
        manufacturer = "google",
        hasAutostartSetting = false,
    )

    private fun viewModel(): SettingsViewModel {
        val clock = Clock.fixed(Instant.parse("2026-12-03T10:00:00+06:00"), ZoneOffset.UTC)
        val settingsRepository =
            object : CalculationSettingsRepository {
                override val settings = this@SettingsViewModelTest.settings

                override suspend fun update(transform: (CalculationSettings) -> CalculationSettings) {
                    settings.value = transform(settings.value)
                }
            }
        val preferencesRepository =
            object : AppPreferencesRepository {
                override val preferences = this@SettingsViewModelTest.preferences

                override suspend fun update(transform: (AppPreferences) -> AppPreferences) {
                    preferences.value = transform(preferences.value)
                }
            }
        return SettingsViewModel(
            ObserveLocationUseCase(
                object : LocationRepository {
                    override val currentLocation = location
                    override val locationMode = MutableStateFlow(LocationMode.GPS)

                    override suspend fun setLocation(
                        location: GeoLocation,
                        mode: LocationMode,
                    ) = Unit
                },
            ),
            ObserveCalculationSettingsUseCase(settingsRepository),
            ObserveAppPreferencesUseCase(preferencesRepository),
            GetTodayPrayerTimesUseCase(GetPrayerTimesForDateUseCase(AdhanPrayerTimeCalculator()), clock),
            UpdateCalculationSettingsUseCase(settingsRepository),
            UpdateAppPreferencesUseCase(preferencesRepository),
            AppLanguageUseCase(
                object : AppLanguageRepository {
                    override fun currentLanguage() = language

                    override fun setLanguage(language: AppLanguage) {
                        this@SettingsViewModelTest.language = language
                    }
                },
            ),
            ObserveReminderRulesUseCase(
                object : ReminderRuleRepository {
                    override val rules = MutableStateFlow(DefaultReminderRules.all)

                    override suspend fun save(rule: ReminderRule) = Unit

                    override suspend fun setEnabled(
                        prayer: Prayer,
                        enabled: Boolean,
                    ) = Unit
                },
            ),
            GetReliabilityChecklistUseCase(
                object : DeviceStatusProvider {
                    override fun current() = status
                },
                preferencesRepository,
            ),
        )
    }

    @Test
    fun `state combines location, settings, today's times and rules`() =
        runTest {
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertEquals(dhaka, state.location)
                assertEquals(LocationMode.GPS, state.locationMode)
                assertEquals(CalculationSettings(), state.settings)
                assertNotNull(state.today)
                assertEquals(DefaultReminderRules.all, state.rules)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `no location means no today's times`() =
        runTest {
            location.value = null
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertNull(state.location)
                assertNull(state.today)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-SET-02 changing the madhab updates the settings and today's times`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                val before = expectMostRecentItem().today!!
                viewModel.setMadhab(Madhab.SHAFI)
                val state = expectMostRecentItem()
                assertEquals(Madhab.SHAFI, state.settings.madhab)
                // Shafi'i Asr starts earlier than Hanafi Asr.
                assertTrue(state.today!![Prayer.ASR].start.isBefore(before[Prayer.ASR].start))
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-CAL-03 the Hijri offset moves by the step and stays within -2 to 2`() =
        runTest {
            val viewModel = viewModel()
            viewModel.changeHijriOffset(1)
            assertEquals(1, preferences.value.hijriOffsetDays)
            repeat(5) { viewModel.changeHijriOffset(1) }
            assertEquals(2, preferences.value.hijriOffsetDays)
            repeat(10) { viewModel.changeHijriOffset(-1) }
            assertEquals(-2, preferences.value.hijriOffsetDays)
        }

    @Test
    fun `theme mode and dynamic colour are stored`() =
        runTest {
            val viewModel = viewModel()
            assertEquals(ThemeMode.SYSTEM, preferences.value.themeMode)
            assertEquals(false, preferences.value.useDynamicColor)
            viewModel.setThemeMode(ThemeMode.DARK)
            viewModel.setDynamicColor(true)
            assertEquals(ThemeMode.DARK, preferences.value.themeMode)
            assertEquals(true, preferences.value.useDynamicColor)
        }

    @Test
    fun `FR-LANG-01 the language is applied through the use case`() {
        viewModel().setLanguage(AppLanguage.BANGLA)
        assertEquals(AppLanguage.BANGLA, language)
    }

    @Test
    fun `FR-REL-03 failing checks are listed after a refresh and clear once fixed`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                assertEquals(emptyList<ReliabilityCheck>(), expectMostRecentItem().failingChecks)

                status = deviceStatus(notifications = false, battery = false)
                viewModel.refreshChecks()
                assertEquals(
                    listOf(ReliabilityCheck.NOTIFICATIONS, ReliabilityCheck.BATTERY),
                    expectMostRecentItem().failingChecks,
                )

                status = deviceStatus()
                viewModel.refreshChecks()
                assertEquals(emptyList<ReliabilityCheck>(), expectMostRecentItem().failingChecks)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
