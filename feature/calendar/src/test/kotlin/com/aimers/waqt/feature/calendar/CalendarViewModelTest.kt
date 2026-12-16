// CalendarViewModel against the real use cases with in-memory repositories: opening on today,
// the Hijri date advancing at Maghrib, month paging and the Hijri offset (FR-CAL-01…04).

package com.aimers.waqt.feature.calendar

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.aimers.waqt.core.domain.calculation.AdhanPrayerTimeCalculator
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.repository.AppPreferencesRepository
import com.aimers.waqt.core.domain.repository.CalculationSettingsRepository
import com.aimers.waqt.core.domain.repository.LocationRepository
import com.aimers.waqt.core.domain.repository.ReminderRuleRepository
import com.aimers.waqt.core.domain.usecase.GetHijriDateUseCase
import com.aimers.waqt.core.domain.usecase.GetMonthCalendarUseCase
import com.aimers.waqt.core.domain.usecase.GetPrayerTimesForDateUseCase
import com.aimers.waqt.core.domain.usecase.GetPrayerVirtuesUseCase
import com.aimers.waqt.core.domain.usecase.GetUpcomingEventsUseCase
import com.aimers.waqt.core.domain.usecase.ObserveAppPreferencesUseCase
import com.aimers.waqt.core.domain.usecase.ObserveTodayUseCase
import com.aimers.waqt.core.domain.usecase.ResolveReminderTimeUseCase
import com.aimers.waqt.core.domain.usecase.hijriFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModelTest {
    private val dhaka = GeoLocation(latitude = 23.8103, longitude = 90.4125, zoneId = ZoneId.of("Asia/Dhaka"))
    private val date = LocalDate.of(2026, 12, 3)

    // Explicit 0: plain Umm al-Qura dates, so expectations match HijrahDate directly.
    private val preferences = MutableStateFlow(AppPreferences(hijriOffsetUserSet = true))

    @BeforeEach fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(localTime: String): CalendarViewModel {
        val clock = Clock.fixed(Instant.parse("2026-12-03T$localTime:00+06:00"), ZoneOffset.UTC)
        val prefs =
            object : AppPreferencesRepository {
                override val preferences = this@CalendarViewModelTest.preferences

                override suspend fun update(transform: (AppPreferences) -> AppPreferences) = Unit
            }
        val times = GetPrayerTimesForDateUseCase(AdhanPrayerTimeCalculator())
        val observeToday =
            ObserveTodayUseCase(
                object : LocationRepository {
                    override val currentLocation = MutableStateFlow<GeoLocation?>(dhaka)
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
                prefs,
                object : ReminderRuleRepository {
                    override val rules = MutableStateFlow(emptyList<ReminderRule>())

                    override suspend fun save(rule: ReminderRule) = Unit

                    override suspend fun setEnabled(
                        prayer: Prayer,
                        enabled: Boolean,
                    ) = Unit
                },
                times,
                GetHijriDateUseCase(times),
                ResolveReminderTimeUseCase(),
                GetPrayerVirtuesUseCase(AdhanPrayerTimeCalculator()),
                clock,
            )
        return CalendarViewModel(
            observeToday,
            ObserveAppPreferencesUseCase(prefs),
            GetMonthCalendarUseCase(),
            GetUpcomingEventsUseCase(),
            SavedStateHandle(),
        )
    }

    @Test
    fun `FR-CAL-04 today's Hijri date advances at Maghrib, the grid does not`() =
        runTest {
            viewModel("20:00").uiState.test {
                val state = expectMostRecentItem()!!
                assertEquals(date, state.selected)
                assertEquals(hijriFor(date.plusDays(1), 0), state.selectedHijri)
                assertEquals(hijriFor(date, 0), state.calendar.days[2].hijri)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-CAL-01 paging keeps the selected day`() =
        runTest {
            val viewModel = viewModel("10:00")
            viewModel.uiState.test {
                assertEquals(YearMonth.of(2026, 12), expectMostRecentItem()!!.calendar.month)
                viewModel.onNextMonth()
                val state = expectMostRecentItem()!!
                assertEquals(YearMonth.of(2027, 1), state.calendar.month)
                assertEquals(date, state.selected)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-CAL-03 a changed offset shifts the Hijri dates`() =
        runTest {
            viewModel("10:00").uiState.test {
                expectMostRecentItem()
                preferences.value = AppPreferences(hijriOffsetDays = -1, hijriOffsetUserSet = true)
                val state = expectMostRecentItem()!!
                assertEquals(hijriFor(date.minusDays(1), 0), state.selectedHijri)
                assertEquals(hijriFor(date.minusDays(1), 0), state.calendar.days[2].hijri)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-CAL-03 in Dhaka with no offset set, the Bangladesh default of -1 applies`() =
        runTest {
            viewModel("10:00").uiState.test {
                expectMostRecentItem()
                preferences.value = AppPreferences()
                val state = expectMostRecentItem()!!
                assertEquals(hijriFor(date.minusDays(1), 0), state.calendar.days[2].hijri)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
