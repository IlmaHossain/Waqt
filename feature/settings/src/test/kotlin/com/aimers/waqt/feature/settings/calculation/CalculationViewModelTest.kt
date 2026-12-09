// CalculationViewModel with in-memory ports: the country's recommended method (FR-ONB-03),
// method and custom angles (FR-PT-02), high-latitude rule (FR-PT-04) and manual per-prayer
// adjustments limited to ±30 minutes (FR-PT-05).

package com.aimers.waqt.feature.settings.calculation

import app.cash.turbine.test
import com.aimers.waqt.core.domain.model.CalculationMethod
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.HighLatitudeRule
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.repository.CalculationSettingsRepository
import com.aimers.waqt.core.domain.repository.LocationRepository
import com.aimers.waqt.core.domain.usecase.ObserveCalculationSettingsUseCase
import com.aimers.waqt.core.domain.usecase.ObserveLocationUseCase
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
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class CalculationViewModelTest {
    private val dhaka =
        GeoLocation(23.8103, 90.4125, ZoneId.of("Asia/Dhaka"), countryCode = "BD")
    private val location = MutableStateFlow<GeoLocation?>(dhaka)
    private val settings = MutableStateFlow(CalculationSettings())

    @BeforeEach fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(): CalculationViewModel {
        val repository =
            object : CalculationSettingsRepository {
                override val settings = this@CalculationViewModelTest.settings

                override suspend fun update(transform: (CalculationSettings) -> CalculationSettings) {
                    settings.value = transform(settings.value)
                }
            }
        return CalculationViewModel(
            ObserveCalculationSettingsUseCase(repository),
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
            UpdateCalculationSettingsUseCase(repository),
        )
    }

    @Test
    fun `FR-ONB-03 the recommended method follows the location's country`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                assertEquals(CalculationMethod.KARACHI, expectMostRecentItem().recommendedMethod)
                location.value = dhaka.copy(countryCode = "SA")
                assertEquals(CalculationMethod.UMM_AL_QURA, expectMostRecentItem().recommendedMethod)
                location.value = null
                assertNull(expectMostRecentItem().recommendedMethod)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-PT-02 selecting a method is stored`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.selectMethod(CalculationMethod.EGYPTIAN)
                assertEquals(CalculationMethod.EGYPTIAN, expectMostRecentItem().settings.method)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-PT-02 custom angles move in half-degree steps within 10 to 25`() {
        val viewModel = viewModel()
        viewModel.changeCustomAngle(fajr = true, delta = 0.5)
        assertEquals(18.5, settings.value.customFajrAngle, 0.0)
        assertEquals(18.0, settings.value.customIshaAngle, 0.0)

        viewModel.changeCustomAngle(fajr = false, delta = -0.5)
        assertEquals(17.5, settings.value.customIshaAngle, 0.0)

        // A step that isn't a multiple of 0.5 snaps to the nearest half degree.
        viewModel.changeCustomAngle(fajr = true, delta = 0.3)
        assertEquals(19.0, settings.value.customFajrAngle, 0.0)

        viewModel.changeCustomAngle(fajr = true, delta = 100.0)
        assertEquals(25.0, settings.value.customFajrAngle, 0.0)
        viewModel.changeCustomAngle(fajr = false, delta = -100.0)
        assertEquals(10.0, settings.value.customIshaAngle, 0.0)
    }

    @Test
    fun `FR-PT-04 the high-latitude rule can be chosen and reset to automatic`() {
        val viewModel = viewModel()
        assertNull(settings.value.highLatitudeRule)
        viewModel.selectHighLatitudeRule(HighLatitudeRule.TWILIGHT_ANGLE)
        assertEquals(HighLatitudeRule.TWILIGHT_ANGLE, settings.value.highLatitudeRule)
        viewModel.selectHighLatitudeRule(null)
        assertNull(settings.value.highLatitudeRule)
    }

    @Test
    fun `FR-PT-05 adjustments are per prayer and limited to plus or minus 30 minutes`() {
        val viewModel = viewModel()
        viewModel.changeAdjustment(Prayer.FAJR, 2)
        viewModel.changeAdjustment(Prayer.ISHA, -3)
        assertEquals(2, settings.value.adjustmentFor(Prayer.FAJR))
        assertEquals(-3, settings.value.adjustmentFor(Prayer.ISHA))
        assertEquals(0, settings.value.adjustmentFor(Prayer.ASR))

        viewModel.changeAdjustment(Prayer.FAJR, 100)
        assertEquals(30, settings.value.adjustmentFor(Prayer.FAJR))
        viewModel.changeAdjustment(Prayer.ISHA, -100)
        assertEquals(-30, settings.value.adjustmentFor(Prayer.ISHA))
    }

    @Test
    fun `FR-PT-05 reset clears every adjustment`() {
        val viewModel = viewModel()
        viewModel.changeAdjustment(Prayer.FAJR, 5)
        viewModel.changeAdjustment(Prayer.MAGHRIB, -5)
        viewModel.resetAdjustments()
        assertEquals(emptyMap<Prayer, Int>(), settings.value.adjustmentsMinutes)
    }
}
