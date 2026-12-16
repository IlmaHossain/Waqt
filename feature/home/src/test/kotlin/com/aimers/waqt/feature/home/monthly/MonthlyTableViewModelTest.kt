// MonthlyTableViewModel with the real calculator and in-memory ports: the month shown (today's or
// the requested day's), "today" in the location's zone (FR-PT-07), a day per row, and the
// header settings following changes (FR-HOME-06).

package com.aimers.waqt.feature.home.monthly

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.aimers.waqt.core.domain.calculation.AdhanPrayerTimeCalculator
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.model.Madhab
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.repository.CalculationSettingsRepository
import com.aimers.waqt.core.domain.repository.LocationRepository
import com.aimers.waqt.core.domain.usecase.GetMonthPrayerTimesUseCase
import com.aimers.waqt.core.domain.usecase.GetPrayerTimesForDateUseCase
import com.aimers.waqt.core.domain.usecase.GetPrayerVirtuesUseCase
import com.aimers.waqt.core.domain.usecase.ObserveCalculationSettingsUseCase
import com.aimers.waqt.core.domain.usecase.ObserveLocationUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class MonthlyTableViewModelTest {
    private val dhaka = GeoLocation(latitude = 23.8103, longitude = 90.4125, zoneId = ZoneId.of("Asia/Dhaka"))
    private val location = MutableStateFlow<GeoLocation?>(dhaka)
    private val settings = MutableStateFlow(CalculationSettings())
    private val calculator = AdhanPrayerTimeCalculator()

    @BeforeEach fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(
        instant: String = "2026-12-03T10:00:00+06:00",
        epochDay: LocalDate? = null,
        rawEpochDay: Long? = epochDay?.toEpochDay(),
    ): MonthlyTableViewModel {
        val savedState = SavedStateHandle()
        rawEpochDay?.let { savedState[MonthlyTableViewModel.KEY_EPOCH_DAY] = it }
        return MonthlyTableViewModel(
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
            ObserveCalculationSettingsUseCase(
                object : CalculationSettingsRepository {
                    override val settings = this@MonthlyTableViewModelTest.settings

                    override suspend fun update(transform: (CalculationSettings) -> CalculationSettings) = Unit
                },
            ),
            GetMonthPrayerTimesUseCase(calculator),
            GetPrayerVirtuesUseCase(calculator),
            Clock.fixed(Instant.parse(instant), ZoneOffset.UTC),
            savedState,
        )
    }

    @Test
    fun `no location means no table`() =
        runTest {
            location.value = null
            viewModel().uiState.test {
                assertNull(expectMostRecentItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-HOME-06 opens on the current month with one row per day`() =
        runTest {
            viewModel().uiState.test {
                val state = expectMostRecentItem()!!
                assertEquals(YearMonth.of(2026, 12), state.month)
                assertEquals(LocalDate.of(2026, 12, 3), state.today)
                assertNull(state.focused)
                assertEquals(31, state.days.size)
                assertEquals(LocalDate.of(2026, 12, 1), state.days.first().date)
                assertEquals(LocalDate.of(2026, 12, 31), state.days.last().date)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a requested day opens its month and is focused`() =
        runTest {
            val requested = LocalDate.of(2027, 2, 14)
            viewModel(epochDay = requested).uiState.test {
                val state = expectMostRecentItem()!!
                assertEquals(YearMonth.of(2027, 2), state.month)
                assertEquals(requested, state.focused)
                assertEquals(28, state.days.size)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `requesting today is not a separate focus`() =
        runTest {
            viewModel(epochDay = LocalDate.of(2026, 12, 3)).uiState.test {
                assertNull(expectMostRecentItem()!!.focused)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `the no-date marker opens the current month`() =
        runTest {
            viewModel(rawEpochDay = MonthlyTableViewModel.NO_DATE).uiState.test {
                val state = expectMostRecentItem()!!
                assertNull(state.focused)
                assertEquals(YearMonth.of(2026, 12), state.month)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-PT-07 today is the date in the location's zone, not the device's`() =
        runTest {
            // 20:00 UTC on 31 Dec is already 1 Jan, 02:00 in Dhaka.
            viewModel(instant = "2026-12-31T20:00:00Z").uiState.test {
                val state = expectMostRecentItem()!!
                assertEquals(LocalDate.of(2027, 1, 1), state.today)
                assertEquals(YearMonth.of(2027, 1), state.month)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `each row matches the single-day calculation`() =
        runTest {
            val single = GetPrayerTimesForDateUseCase(calculator)
            viewModel().uiState.test {
                val state = expectMostRecentItem()!!
                val date = LocalDate.of(2026, 12, 15)
                val row = state.days.first { it.date == date }
                val expected = single(date, dhaka, CalculationSettings())
                Prayer.entries.forEach { assertEquals(expected[it], row[it], "$it on $date") }
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-HOME-06 a changed madhab updates the header and the Asr times`() =
        runTest {
            viewModel().uiState.test {
                val before = expectMostRecentItem()!!
                settings.value = CalculationSettings(madhab = Madhab.SHAFI)
                val after = expectMostRecentItem()!!
                assertEquals(Madhab.SHAFI, after.settings.madhab)
                assertTrue(after.days[0][Prayer.ASR].start.isBefore(before.days[0][Prayer.ASR].start))
                cancelAndIgnoreRemainingEvents()
            }
        }
}
