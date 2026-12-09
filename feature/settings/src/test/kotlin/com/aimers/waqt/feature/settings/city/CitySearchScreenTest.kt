// Compose UI tests for the city search screen (Robolectric, JVM): typing a query, offline results
// with both language names (FR-LOC-02), picking a city, "Use my current location" and its
// detecting / denied / unavailable states (FR-LOC-01, FR-LOC-03), empty results and attribution.

package com.aimers.waqt.feature.settings.city

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.City
import com.aimers.waqt.core.domain.model.LocalizedName
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneId

// Espresso (used by Compose test sync) still calls InputManager.getInstance(), gone on newer SDKs.
@Config(sdk = [33])
@RunWith(RobolectricTestRunner::class)
class CitySearchScreenTest {
    @get:Rule val compose = createComposeRule()

    private val dhaka = City(1, LocalizedName("Dhaka", "ঢাকা"), null, "BD", 23.81, 90.41, ZoneId.of("Asia/Dhaka"))
    private val sylhet = City(2, LocalizedName("Sylhet", null), null, "BD", 24.9, 91.87, ZoneId.of("Asia/Dhaka"))

    private val queries = mutableListOf<String>()
    private val chosen = mutableListOf<City>()
    private var detects = 0
    private var backs = 0

    private fun show(state: CitySearchUiState = CitySearchUiState()) {
        compose.setContent {
            WaqtTheme(darkTheme = false) {
                CitySearchScreen(
                    state = state,
                    onBack = { backs++ },
                    onQueryChange = { queries += it },
                    onUseCurrentLocation = { detects++ },
                    onCityChosen = { chosen += it },
                )
            }
        }
    }

    @Test
    fun showsTheTitleHintAndOfflineNote_andBackGoesBack() {
        show()
        compose.onNodeWithText("Choose city").assertExists()
        compose.onNodeWithText("City name in English or Bangla").assertExists()
        compose.onNodeWithText("Works offline · cities worldwide").assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun typingReportsTheQuery() {
        show()
        compose.onNodeWithContentDescription("Search for a city").performTextInput("Dhak")
        assertEquals(listOf("Dhak"), queries)
    }

    @Test
    fun withoutAQuery_noResultsSectionAndNoEmptyMessage() {
        show()
        compose.onNode(hasText("Results", ignoreCase = true)).assertDoesNotExist()
        compose.onNodeWithText("No cities found. Try a shorter name.").assertDoesNotExist()
    }

    @Test
    fun FR_LOC_02_resultsShowTheNameInBothLanguages() {
        show(CitySearchUiState(query = "Dh", results = listOf(dhaka, sylhet)))
        compose.onNode(hasText("Results", ignoreCase = true)).assertExists()
        compose.onNodeWithText("Dhaka").assertExists()
        compose.onNodeWithText("ঢাকা").assertExists()
        // A city with no Bangla name shows only the English one.
        compose.onNodeWithText("Sylhet").assertExists()
    }

    @Test
    fun resultsShowTheCountry() {
        show(CitySearchUiState(query = "Dh", results = listOf(dhaka)))
        compose.onNodeWithText("Bangladesh").assertExists()
    }

    @Test
    fun FR_LOC_01_tappingACityChoosesIt() {
        show(CitySearchUiState(query = "S", results = listOf(dhaka, sylhet)))
        compose.onNodeWithText("Sylhet").performClick()
        assertEquals(listOf(sylhet), chosen)
    }

    @Test
    fun aQueryWithNoMatchesSaysSo() {
        show(CitySearchUiState(query = "zzzz"))
        compose.onNodeWithText("No cities found. Try a shorter name.").assertExists()
    }

    @Test
    fun FR_LOC_03_useMyCurrentLocationReportsTheTap() {
        show()
        compose.onNodeWithText("Use my current location").assertIsEnabled().performClick()
        assertEquals(1, detects)
    }

    @Test
    fun FR_LOC_03_whileDetecting_theButtonIsDisabled() {
        show(CitySearchUiState(detectStatus = DetectStatus.DETECTING))
        compose.onNodeWithText("Use my current location").assertIsNotEnabled()
    }

    @Test
    fun FR_LOC_03_deniedPermissionExplainsAndSuggestsSearching() {
        show(CitySearchUiState(detectStatus = DetectStatus.NO_PERMISSION))
        compose.onNodeWithText("Location permission was not given. Search for your city instead.").assertExists()
        compose.onNodeWithText("Use my current location").assertIsEnabled()
    }

    @Test
    fun FR_LOC_03_unavailableLocationExplains() {
        show(CitySearchUiState(detectStatus = DetectStatus.UNAVAILABLE))
        compose
            .onNodeWithText("Couldn't get your location. Turn on location or search for your city.")
            .assertExists()
    }

    @Test
    fun showsTheGeoNamesAttribution() {
        show()
        compose.onNode(hasText("GeoNames", substring = true)).performScrollTo().assertExists()
    }
}
