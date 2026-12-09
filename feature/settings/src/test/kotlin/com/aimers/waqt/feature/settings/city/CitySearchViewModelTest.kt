// CitySearchViewModel (the location picker) with in-memory ports: debounced offline search
// (FR-LOC-02, NFR-07), choosing a city as a manual location, and using the device location
// with its failure states (FR-LOC-01).

package com.aimers.waqt.feature.settings.city

import app.cash.turbine.test
import com.aimers.waqt.core.domain.model.City
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.LocalizedName
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.repository.CityRepository
import com.aimers.waqt.core.domain.repository.DeviceLocationProvider
import com.aimers.waqt.core.domain.repository.LocationRepository
import com.aimers.waqt.core.domain.usecase.DetectCurrentLocationUseCase
import com.aimers.waqt.core.domain.usecase.SearchCitiesUseCase
import com.aimers.waqt.core.domain.usecase.SetLocationUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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
class CitySearchViewModelTest {
    private val dhaka = city(1, "Dhaka", "ঢাকা", "BD", 23.8103, 90.4125, "Asia/Dhaka")
    private val dhamrai = city(2, "Dhamrai", "ধামরাই", "BD", 23.9167, 90.2, "Asia/Dhaka")
    private val chittagong = city(3, "Chittagong", "চট্টগ্রাম", "BD", 22.3569, 91.7832, "Asia/Dhaka")
    private val cities = listOf(dhaka, dhamrai, chittagong)

    private val location = MutableStateFlow<GeoLocation?>(null)
    private val mode = MutableStateFlow(LocationMode.GPS)
    private val searches = mutableListOf<String>()
    private var hasPermission = true
    private var coordinates: Pair<Double, Double>? = dhaka.latitude to dhaka.longitude

    @BeforeEach fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun tearDown() = Dispatchers.resetMain()

    private fun city(
        id: Long,
        en: String,
        bn: String,
        country: String,
        latitude: Double,
        longitude: Double,
        zone: String,
    ) = City(id, LocalizedName(en, bn), null, country, latitude, longitude, ZoneId.of(zone))

    private fun viewModel(): CitySearchViewModel {
        val cityRepository =
            object : CityRepository {
                override suspend fun search(
                    query: String,
                    limit: Int,
                ): List<City> {
                    searches += query
                    return cities.filter { it.name.en.startsWith(query, ignoreCase = true) }
                }

                override suspend fun nearest(
                    latitude: Double,
                    longitude: Double,
                ) = dhaka
            }
        return CitySearchViewModel(
            SearchCitiesUseCase(cityRepository),
            SetLocationUseCase(
                object : LocationRepository {
                    override val currentLocation = location
                    override val locationMode = mode

                    override suspend fun setLocation(
                        location: GeoLocation,
                        mode: LocationMode,
                    ) {
                        this@CitySearchViewModelTest.location.value = location
                        this@CitySearchViewModelTest.mode.value = mode
                    }
                },
            ),
            DetectCurrentLocationUseCase(
                object : DeviceLocationProvider {
                    override fun hasPermission() = hasPermission

                    override suspend fun currentCoordinates() = coordinates
                },
                cityRepository,
            ),
        )
    }

    @Test
    fun `FR-LOC-02 results appear after the debounce, not on every keystroke`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.onQueryChange("D")
                viewModel.onQueryChange("Dh")
                viewModel.onQueryChange("Dhak")
                advanceTimeBy(200)
                val state = expectMostRecentItem()
                assertEquals("Dhak", state.query)
                assertEquals(listOf(dhaka), state.results)
                assertEquals(listOf("Dhak"), searches)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a shorter prefix returns every match`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.onQueryChange("Dh")
                advanceTimeBy(200)
                assertEquals(listOf(dhaka, dhamrai), expectMostRecentItem().results)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `a blank query shows no results`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.onQueryChange("Dha")
                advanceTimeBy(200)
                viewModel.onQueryChange("   ")
                advanceTimeBy(200)
                assertEquals(emptyList<City>(), expectMostRecentItem().results)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-LOC-02 choosing a city saves it as a manual location and closes the picker`() =
        runTest {
            val viewModel = viewModel()
            viewModel.locationChosen.test {
                viewModel.onCityChosen(chittagong)
                awaitItem()
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(chittagong.toGeoLocation(), location.value)
            assertEquals(LocationMode.MANUAL, mode.value)
        }

    @Test
    fun `FR-LOC-01 the device location is saved as GPS and closes the picker`() =
        runTest {
            val viewModel = viewModel()
            viewModel.locationChosen.test {
                viewModel.onLocationPermissionResult(granted = true)
                awaitItem()
                cancelAndIgnoreRemainingEvents()
            }
            assertEquals(LocationMode.GPS, mode.value)
            assertEquals("BD", location.value?.countryCode)
        }

    @Test
    fun `FR-LOC-01 a denied permission shows NO_PERMISSION and saves nothing`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                advanceTimeBy(200)
                viewModel.onLocationPermissionResult(granted = false)
                assertEquals(DetectStatus.NO_PERMISSION, expectMostRecentItem().detectStatus)
                cancelAndIgnoreRemainingEvents()
            }
            assertNull(location.value)
        }

    @Test
    fun `FR-LOC-01 no GPS fix shows UNAVAILABLE and saves nothing`() =
        runTest {
            coordinates = null
            val viewModel = viewModel()
            viewModel.uiState.test {
                advanceTimeBy(200)
                viewModel.onLocationPermissionResult(granted = true)
                assertEquals(DetectStatus.UNAVAILABLE, expectMostRecentItem().detectStatus)
                cancelAndIgnoreRemainingEvents()
            }
            assertNull(location.value)
        }

    @Test
    fun `granted but the system says no permission shows NO_PERMISSION`() =
        runTest {
            hasPermission = false
            val viewModel = viewModel()
            viewModel.uiState.test {
                advanceTimeBy(200)
                viewModel.onLocationPermissionResult(granted = true)
                assertEquals(DetectStatus.NO_PERMISSION, expectMostRecentItem().detectStatus)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
