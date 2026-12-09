// Tests GPS → named place (nearest offline city supplies name, country and time zone;
// the device's own coordinates are kept), the no-permission / no-fix paths (FR-LOC-01, FR-LOC-03),
// and the onboarding use cases (recommendation by country, finishing setup).

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.DHAKA
import com.aimers.waqt.core.domain.DHAKA_ZONE
import com.aimers.waqt.core.domain.FakeAppPreferencesRepository
import com.aimers.waqt.core.domain.FakeCalculationSettingsRepository
import com.aimers.waqt.core.domain.FakeCityRepository
import com.aimers.waqt.core.domain.FakeDeviceLocationProvider
import com.aimers.waqt.core.domain.FakeLocationRepository
import com.aimers.waqt.core.domain.KARACHI_SHAFI
import com.aimers.waqt.core.domain.model.CalculationMethod
import com.aimers.waqt.core.domain.model.City
import com.aimers.waqt.core.domain.model.LocalizedName
import com.aimers.waqt.core.domain.model.Madhab
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.ZoneId

class LocationUseCasesTest {
    private val dhaka = City(1, LocalizedName("Dhaka", "ঢাকা"), null, "BD", 23.7104, 90.4074, DHAKA_ZONE)
    private val london = City(2, LocalizedName("London"), null, "GB", 51.5085, -0.1257, ZoneId.of("Europe/London"))
    private val cities = FakeCityRepository(listOf(dhaka, london))

    @Test
    fun `FR-LOC-03 GPS fix takes the nearest city's name, country and zone but keeps device coordinates`() =
        runTest {
            val device = FakeDeviceLocationProvider(coordinates = 23.80 to 90.41)

            val result = DetectCurrentLocationUseCase(device, cities)()

            assertTrue(result is DetectLocationResult.Found)
            val location = (result as DetectLocationResult.Found).location
            assertEquals(LocalizedName("Dhaka", "ঢাকা"), location.name)
            assertEquals("BD", location.countryCode)
            assertEquals(DHAKA_ZONE, location.zoneId)
            assertEquals(23.80, location.latitude)
            assertEquals(90.41, location.longitude)
        }

    @Test
    fun `without permission reports NoPermission`() =
        runTest {
            val result = DetectCurrentLocationUseCase(FakeDeviceLocationProvider(permission = false), cities)()
            assertEquals(DetectLocationResult.NoPermission, result)
        }

    @Test
    fun `no fix reports Unavailable`() =
        runTest {
            val result = DetectCurrentLocationUseCase(FakeDeviceLocationProvider(coordinates = null), cities)()
            assertEquals(DetectLocationResult.Unavailable, result)
        }

    @Test
    fun `blank search returns nothing`() =
        runTest {
            assertEquals(emptyList<City>(), SearchCitiesUseCase(cities)("   "))
        }
}

class OnboardingUseCasesTest {
    @Test
    fun `FR-ONB-03 applying the recommendation for Bangladesh sets Karachi and Hanafi`() =
        runTest {
            val repo = FakeCalculationSettingsRepository(KARACHI_SHAFI.copy(method = CalculationMethod.EGYPTIAN))
            ApplyRecommendedCalculationUseCase(repo)(DHAKA)
            assertEquals(CalculationMethod.KARACHI, repo.settings.value.method)
            assertEquals(Madhab.HANAFI, repo.settings.value.madhab)
        }

    @Test
    fun `finishing onboarding needs a location`() =
        runTest {
            val prefs = FakeAppPreferencesRepository()
            val locations = FakeLocationRepository(null)
            val complete = CompleteOnboardingUseCase(locations, prefs)

            assertEquals(false, complete())
            assertEquals(false, prefs.preferences.value.onboardingDone)

            locations.currentLocation.value = DHAKA
            assertEquals(true, complete())
            assertEquals(true, prefs.preferences.value.onboardingDone)
        }
}
