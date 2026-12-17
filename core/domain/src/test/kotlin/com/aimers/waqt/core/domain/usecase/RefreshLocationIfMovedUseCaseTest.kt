// Tests the GPS travel check: only a move of more than 10 km in GPS mode replaces the saved
// place (FR-LOC-04, UC-05, AT-08); manual places and missing fixes are left alone.

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.DHAKA
import com.aimers.waqt.core.domain.FakeCityRepository
import com.aimers.waqt.core.domain.FakeDeviceLocationProvider
import com.aimers.waqt.core.domain.FakeLocationRepository
import com.aimers.waqt.core.domain.model.City
import com.aimers.waqt.core.domain.model.LocalizedName
import com.aimers.waqt.core.domain.model.LocationMode
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.ZoneId

class RefreshLocationIfMovedUseCaseTest {
    private val london = City(2, LocalizedName("London"), null, "GB", 51.5085, -0.1257, ZoneId.of("Europe/London"))
    private val dhakaCity =
        City(1, LocalizedName("Dhaka", "ঢাকা"), null, "BD", DHAKA.latitude, DHAKA.longitude, DHAKA.zoneId)
    private val cities = FakeCityRepository(listOf(dhakaCity, london))

    private fun setup(
        mode: LocationMode = LocationMode.GPS,
        device: FakeDeviceLocationProvider,
    ): Pair<FakeLocationRepository, RefreshLocationIfMovedUseCase> {
        val repo = FakeLocationRepository(DHAKA).also { it.locationMode.value = mode }
        return repo to RefreshLocationIfMovedUseCase(repo, DetectCurrentLocationUseCase(device, cities))
    }

    @Test
    fun `FR-LOC-04 a move to London in GPS mode replaces the place and its zone`() =
        runTest {
            val (repo, refresh) = setup(device = FakeDeviceLocationProvider(coordinates = 51.51 to -0.13))

            assertEquals(true, refresh())

            assertEquals(ZoneId.of("Europe/London"), repo.currentLocation.value?.zoneId)
            assertEquals(LocationMode.GPS, repo.locationMode.value)
        }

    @Test
    fun `FR-LOC-04 a move of about 5 km keeps the saved place`() =
        runTest {
            val (repo, refresh) =
                setup(device = FakeDeviceLocationProvider(coordinates = DHAKA.latitude + 0.045 to DHAKA.longitude))

            assertEquals(false, refresh())

            assertEquals(DHAKA, repo.currentLocation.value)
        }

    @Test
    fun `FR-LOC-04 a move of about 15 km counts`() =
        runTest {
            val (repo, refresh) =
                setup(device = FakeDeviceLocationProvider(coordinates = DHAKA.latitude + 0.135 to DHAKA.longitude))

            assertEquals(true, refresh())

            assertEquals(DHAKA.latitude + 0.135, repo.currentLocation.value?.latitude)
        }

    @Test
    fun `a manually chosen place is never replaced`() =
        runTest {
            val (repo, refresh) =
                setup(LocationMode.MANUAL, FakeDeviceLocationProvider(coordinates = 51.51 to -0.13))

            assertEquals(false, refresh())

            assertEquals(DHAKA, repo.currentLocation.value)
        }

    @Test
    fun `no permission or no fix leaves the place unchanged`() =
        runTest {
            val (repo, refresh) = setup(device = FakeDeviceLocationProvider(permission = false))
            assertEquals(false, refresh())
            val (repo2, refresh2) = setup(device = FakeDeviceLocationProvider(coordinates = null))
            assertEquals(false, refresh2())
            assertEquals(DHAKA, repo.currentLocation.value)
            assertEquals(DHAKA, repo2.currentLocation.value)
        }

    @Test
    fun `without a saved place nothing happens`() =
        runTest {
            val repo = FakeLocationRepository(null).also { it.locationMode.value = LocationMode.GPS }
            val refresh =
                RefreshLocationIfMovedUseCase(
                    repo,
                    DetectCurrentLocationUseCase(FakeDeviceLocationProvider(coordinates = 51.51 to -0.13), cities),
                )

            assertEquals(false, refresh())
        }
}
