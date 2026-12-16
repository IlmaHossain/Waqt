// HomeViewModel against the real use cases with in-memory repositories: no-location handling,
// default reminders after setup (FR-ADH-14), bell toggles (FR-HOME-03), the language chip
// (FR-LANG-01) and the notification-permission banner flag (FR-ADH-16).

package com.aimers.waqt.feature.home

import app.cash.turbine.test
import com.aimers.waqt.core.domain.calculation.AdhanPrayerTimeCalculator
import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.DefaultReminderRules
import com.aimers.waqt.core.domain.model.DeviceStatus
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.model.ReminderTrigger
import com.aimers.waqt.core.domain.model.RingerMode
import com.aimers.waqt.core.domain.repository.AppLanguageRepository
import com.aimers.waqt.core.domain.repository.AppPreferencesRepository
import com.aimers.waqt.core.domain.repository.CalculationSettingsRepository
import com.aimers.waqt.core.domain.repository.DeviceStatusProvider
import com.aimers.waqt.core.domain.repository.LocationRepository
import com.aimers.waqt.core.domain.repository.ReminderRuleRepository
import com.aimers.waqt.core.domain.usecase.AppLanguageUseCase
import com.aimers.waqt.core.domain.usecase.GetDeviceStatusUseCase
import com.aimers.waqt.core.domain.usecase.GetHijriDateUseCase
import com.aimers.waqt.core.domain.usecase.GetPrayerTimesForDateUseCase
import com.aimers.waqt.core.domain.usecase.GetPrayerVirtuesUseCase
import com.aimers.waqt.core.domain.usecase.ObserveTodayUseCase
import com.aimers.waqt.core.domain.usecase.ResolveReminderTimeUseCase
import com.aimers.waqt.core.domain.usecase.SetPrayerAlertEnabledUseCase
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
class HomeViewModelTest {
    private val dhaka = GeoLocation(latitude = 23.8103, longitude = 90.4125, zoneId = ZoneId.of("Asia/Dhaka"))
    private val location = MutableStateFlow<GeoLocation?>(dhaka)
    private val rules = MutableStateFlow(DefaultReminderRules.all)
    private var language = AppLanguage.ENGLISH
    private var status = deviceStatus(notificationsAllowed = true)

    @BeforeEach fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun tearDown() = Dispatchers.resetMain()

    private fun deviceStatus(notificationsAllowed: Boolean) =
        DeviceStatus(
            notificationsAllowed = notificationsAllowed,
            exactAlarmsAllowed = true,
            fullScreenAllowed = true,
            batteryUnrestricted = true,
            dndActive = false,
            ringerMode = RingerMode.NORMAL,
            alarmVolumePercent = 80,
            manufacturer = "google",
            hasAutostartSetting = false,
        )

    private fun viewModel(): HomeViewModel {
        val clock = Clock.fixed(Instant.parse("2026-12-03T10:00:00+06:00"), ZoneOffset.UTC)
        val ruleRepository =
            object : ReminderRuleRepository {
                override val rules = this@HomeViewModelTest.rules

                override suspend fun save(rule: ReminderRule) {
                    rules.value = rules.value.map { if (it.prayer == rule.prayer) rule else it }
                }

                override suspend fun setEnabled(
                    prayer: Prayer,
                    enabled: Boolean,
                ) = save(rules.value.first { it.prayer == prayer }.copy(enabled = enabled))
            }
        val times = GetPrayerTimesForDateUseCase(AdhanPrayerTimeCalculator())
        val observeToday =
            ObserveTodayUseCase(
                object : LocationRepository {
                    override val currentLocation = location
                    override val locationMode = MutableStateFlow(LocationMode.entries.first())

                    override suspend fun setLocation(
                        location: GeoLocation,
                        mode: LocationMode,
                    ) = Unit
                },
                object : CalculationSettingsRepository {
                    override val settings = MutableStateFlow(CalculationSettings())

                    override suspend fun update(transform: (CalculationSettings) -> CalculationSettings) = Unit
                },
                object : AppPreferencesRepository {
                    override val preferences = MutableStateFlow(AppPreferences())

                    override suspend fun update(transform: (AppPreferences) -> AppPreferences) = Unit
                },
                ruleRepository,
                times,
                GetHijriDateUseCase(times),
                ResolveReminderTimeUseCase(),
                GetPrayerVirtuesUseCase(AdhanPrayerTimeCalculator()),
                clock,
            )
        return HomeViewModel(
            observeToday,
            SetPrayerAlertEnabledUseCase(ruleRepository),
            AppLanguageUseCase(
                object : AppLanguageRepository {
                    override fun currentLanguage() = language

                    override fun setLanguage(language: AppLanguage) {
                        this@HomeViewModelTest.language = language
                    }
                },
            ),
            GetDeviceStatusUseCase(
                object : DeviceStatusProvider {
                    override fun current() = status
                },
            ),
        )
    }

    @Test
    fun `no location gives NoLocation instead of crashing`() =
        runTest {
            location.value = null
            viewModel().uiState.test {
                assertEquals(HomeUiState.NoLocation, expectMostRecentItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-ADH-14 after setup the five prayers are on at start and Sunrise is off`() =
        runTest {
            viewModel().uiState.test {
                val today = (expectMostRecentItem() as HomeUiState.Ready).today
                Prayer.entries.forEach { prayer ->
                    val reminder = today.reminders.getValue(prayer)
                    assertEquals(prayer.isObligatory, reminder.rule.enabled, "$prayer enabled")
                    assertEquals(ReminderTrigger.AtStart, reminder.rule.trigger)
                    assertEquals(prayer.isObligatory, reminder.resolved != null, "$prayer resolved")
                    assertFalse(reminder.isCustom)
                }
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-HOME-03 bell toggle turns a prayer's reminder off and on`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.onBellToggle(Prayer.ASR, false)
                val off = (expectMostRecentItem() as HomeUiState.Ready).today.reminders.getValue(Prayer.ASR)
                assertFalse(off.rule.enabled)
                assertNull(off.resolved)

                viewModel.onBellToggle(Prayer.ASR, true)
                val on = (expectMostRecentItem() as HomeUiState.Ready).today.reminders.getValue(Prayer.ASR)
                assertTrue(on.rule.enabled)
                assertNotNull(on.resolved)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-LANG-01 language chip switches between English and Bangla`() {
        val viewModel = viewModel()
        viewModel.onToggleLanguage()
        assertEquals(AppLanguage.BANGLA, language)
        viewModel.onToggleLanguage()
        assertEquals(AppLanguage.ENGLISH, language)
    }

    @Test
    fun `FR-ADH-16 banner flag follows the notification permission on refresh`() {
        val viewModel = viewModel()
        assertTrue(viewModel.notificationsOn.value)

        status = deviceStatus(notificationsAllowed = false)
        viewModel.refreshPermissions()
        assertFalse(viewModel.notificationsOn.value)

        status = deviceStatus(notificationsAllowed = true)
        viewModel.refreshPermissions()
        assertTrue(viewModel.notificationsOn.value)
    }
}
