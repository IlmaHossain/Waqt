// QiblaViewModel against the real use cases with a fake compass sensor: direction and distance
// (FR-QIB-01), true-north heading from declination (FR-QIB-02), alignment with hysteresis and
// the haptic event (FR-QIB-03), unreliable readings (FR-QIB-05) and a phone without a compass
// (FR-QIB-06).

package com.aimers.waqt.feature.qibla

import app.cash.turbine.test
import com.aimers.waqt.core.domain.model.CompassAccuracy
import com.aimers.waqt.core.domain.model.CompassReading
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.Kaaba
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.repository.CompassSensor
import com.aimers.waqt.core.domain.repository.DeclinationProvider
import com.aimers.waqt.core.domain.repository.LocationRepository
import com.aimers.waqt.core.domain.usecase.GetQiblaDirectionUseCase
import com.aimers.waqt.core.domain.usecase.ObserveCompassUseCase
import com.aimers.waqt.core.domain.usecase.ObserveLocationUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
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
class QiblaViewModelTest {
    private val dhaka = GeoLocation(latitude = 23.8103, longitude = 90.4125, zoneId = ZoneId.of("Asia/Dhaka"))
    private val location = MutableStateFlow<GeoLocation?>(dhaka)
    private val readings = MutableSharedFlow<CompassReading>(extraBufferCapacity = 16)
    private var compassAvailable = true
    private var declination = 0f

    @BeforeEach fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() =
        QiblaViewModel(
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
            GetQiblaDirectionUseCase(),
            ObserveCompassUseCase(
                object : CompassSensor {
                    override fun isAvailable() = compassAvailable

                    override fun readings() = readings
                },
                object : DeclinationProvider {
                    override fun declinationDegrees(
                        latitude: Double,
                        longitude: Double,
                        at: Instant,
                    ) = declination
                },
                Clock.fixed(Instant.parse("2026-12-03T10:00:00+06:00"), ZoneOffset.UTC),
            ),
        )

    private fun reading(
        azimuth: Float,
        accuracy: CompassAccuracy = CompassAccuracy.HIGH,
    ) = CompassReading(azimuth, accuracy)

    @Test
    fun `no location gives the empty state`() =
        runTest {
            location.value = null
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertNull(state.location)
                assertNull(state.direction)
                assertFalse(state.aligned)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-QIB-01 Dhaka is about 278 degrees and 5172 km from the Kaaba`() =
        runTest {
            viewModel().uiState.test {
                val direction = expectMostRecentItem().direction!!
                assertEquals(278.0, direction.bearingDegrees!!, 1.0)
                assertEquals(5172.0, direction.distanceKm, 15.0)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-QIB-06 a phone without a compass shows the direction only`() =
        runTest {
            compassAvailable = false
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertFalse(state.compassAvailable)
                assertNotNull(state.direction)
                assertNull(state.heading)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-QIB-02 the heading is magnetic azimuth plus declination`() =
        runTest {
            declination = 2f
            viewModel().uiState.test {
                expectMostRecentItem()
                readings.emit(reading(270f))
                assertEquals(272f, expectMostRecentItem().heading!!.trueDegrees, 0.01f)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-QIB-03 facing the Qibla aligns and fires one haptic event`() =
        runTest {
            val viewModel = viewModel()
            viewModel.alignedEvents.test {
                viewModel.uiState.test {
                    val bearing = expectMostRecentItem().direction!!.bearingDegrees!!.toFloat()
                    readings.emit(reading(bearing))
                    assertTrue(expectMostRecentItem().aligned)
                    cancelAndIgnoreRemainingEvents()
                }
                awaitItem()
                expectNoEvents()
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-QIB-03 hysteresis keeps it aligned for a small drift and releases on a big one`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                val bearing = expectMostRecentItem().direction!!.bearingDegrees!!.toFloat()
                readings.emit(reading(bearing))
                assertTrue(expectMostRecentItem().aligned)

                // Smoothing moves the heading only 15% of the way, so +10° is 1.5° off.
                readings.emit(reading(bearing + 10f))
                assertTrue(expectMostRecentItem().aligned)

                readings.emit(reading(bearing + 120f))
                assertFalse(expectMostRecentItem().aligned)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-QIB-05 an unreliable reading is never aligned`() =
        runTest {
            val viewModel = viewModel()
            viewModel.alignedEvents.test {
                viewModel.uiState.test {
                    val bearing = expectMostRecentItem().direction!!.bearingDegrees!!.toFloat()
                    readings.emit(reading(bearing, CompassAccuracy.UNRELIABLE))
                    val state = expectMostRecentItem()
                    assertFalse(state.aligned)
                    assertEquals(CompassAccuracy.UNRELIABLE, state.heading!!.accuracy)
                    cancelAndIgnoreRemainingEvents()
                }
                expectNoEvents()
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `standing at the Kaaba there is no direction and no alignment`() =
        runTest {
            location.value = dhaka.copy(latitude = Kaaba.LATITUDE, longitude = Kaaba.LONGITUDE)
            viewModel().uiState.test {
                assertNull(expectMostRecentItem().direction!!.bearingDegrees)
                readings.emit(reading(0f))
                assertFalse(expectMostRecentItem().aligned)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
