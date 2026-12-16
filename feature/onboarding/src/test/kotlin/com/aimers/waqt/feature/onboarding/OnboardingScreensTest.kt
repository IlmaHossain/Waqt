// Compose UI tests for the onboarding steps (Robolectric, JVM): language choice shown in both
// languages (FR-ONB-02), the location step and its failure messages (FR-LOC-01), the method
// step with recommendation, madhab and preview (FR-ONB-03, FR-ONB-04), and the permission
// asks with a way to say no (FR-ADH-16).

package com.aimers.waqt.feature.onboarding

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.calculation.AdhanPrayerTimeCalculator
import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.Madhab
import com.aimers.waqt.core.domain.model.RecommendedCalculation
import com.aimers.waqt.core.domain.usecase.GetPrayerTimesForDateUseCase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

// Espresso (used by Compose test sync) still calls InputManager.getInstance(), gone on newer SDKs.
@Config(sdk = [33])
@RunWith(RobolectricTestRunner::class)
class OnboardingScreensTest {
    @get:Rule val compose = createComposeRule()

    private val dhaka =
        GeoLocation(latitude = 23.8103, longitude = 90.4125, zoneId = ZoneId.of("Asia/Dhaka"), countryCode = "BD")

    private fun show(content: @androidx.compose.runtime.Composable () -> Unit) {
        compose.setContent { WaqtTheme(darkTheme = false) { content() } }
    }

    private fun click(text: String) {
        compose.onNodeWithText(text).performScrollTo().performClick()
    }

    /** For buttons pinned below the scrolling content, where there is nothing to scroll to. */
    private fun clickPinned(text: String) {
        compose.onNodeWithText(text).performClick()
    }

    // --- Step 1: language -------------------------------------------------------------------

    @Test
    fun FR_ONB_02_languageStep_welcomesInBothLanguages() {
        show { LanguageStepScreen(AppLanguage.ENGLISH, {}, {}) }
        compose.onNodeWithText("Welcome to Waqt").assertExists()
        compose.onNodeWithText("ওয়াক্তে স্বাগতম").assertExists()
    }

    @Test
    fun FR_ONB_02_languageStep_marksTheSelectedOption_andReportsAChoice() {
        val chosen = mutableListOf<AppLanguage>()
        show { LanguageStepScreen(AppLanguage.ENGLISH, { chosen += it }, {}) }
        compose.onNodeWithText("English").performScrollTo().assertIsSelected()
        compose.onNodeWithText("বাংলা").performScrollTo().assertIsNotSelected()
        click("বাংলা")
        assertEquals(listOf(AppLanguage.BANGLA), chosen)
    }

    @Test
    fun FR_ONB_02_languageStep_continueIsShownInTheLanguageBeingPicked() {
        var continues = 0
        show { LanguageStepScreen(AppLanguage.BANGLA, {}, { continues++ }) }
        compose.onNodeWithText("Continue").assertDoesNotExist()
        click("চালিয়ে যান")
        assertEquals(1, continues)
    }

    @Test
    fun FR_ONB_02_languageStep_continueInEnglish() {
        var continues = 0
        show { LanguageStepScreen(AppLanguage.ENGLISH, {}, { continues++ }) }
        click("Continue")
        assertEquals(1, continues)
    }

    // --- Step 2: location -------------------------------------------------------------------

    @Test
    fun FR_LOC_01_locationStep_offersMyLocationAndManualChoice() {
        var mine = 0
        var city = 0
        show { LocationStepScreen(LocationStatus.IDLE, {}, { mine++ }, { city++ }) }
        clickPinned("Use my location")
        clickPinned("Choose city manually")
        assertEquals(1, mine)
        assertEquals(1, city)
    }

    @Test
    fun FR_LOC_01_locationStep_showsNoMessageWhenIdle() {
        show { LocationStepScreen(LocationStatus.IDLE, {}, {}, {}) }
        compose.onNode(hasText("Location permission was not given", substring = true)).assertDoesNotExist()
        compose.onNode(hasText("couldn't get your location", substring = true)).assertDoesNotExist()
    }

    @Test
    fun FR_LOC_01_locationStep_explainsADeniedPermission_andStillOffersTheCityChoice() {
        show { LocationStepScreen(LocationStatus.NO_PERMISSION, {}, {}, {}) }
        compose.onNode(hasText("Location permission was not given", substring = true)).assertExists()
        compose.onNodeWithText("Choose city manually").assertExists()
    }

    @Test
    fun FR_LOC_01_locationStep_explainsAMissingFix() {
        show { LocationStepScreen(LocationStatus.UNAVAILABLE, {}, {}, {}) }
        compose.onNode(hasText("couldn't get your location", substring = true)).assertExists()
    }

    @Test
    fun FR_LOC_01_locationStep_whileDetecting_hidesTheUseMyLocationButton() {
        show { LocationStepScreen(LocationStatus.DETECTING, {}, {}, {}) }
        compose.onNodeWithText("Use my location").assertDoesNotExist()
        compose.onNodeWithText("Choose city manually").assertExists()
    }

    @Test
    fun locationStep_backGoesBack() {
        var backs = 0
        show { LocationStepScreen(LocationStatus.IDLE, { backs++ }, {}, {}) }
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    // --- Step 3: method ---------------------------------------------------------------------

    private fun methodState(madhab: Madhab = Madhab.HANAFI): OnboardingUiState {
        val settings = CalculationSettings(madhab = madhab)
        return OnboardingUiState(
            selectedLanguage = AppLanguage.ENGLISH,
            location = dhaka,
            settings = settings,
            recommended = RecommendedCalculation.forCountry("BD"),
            preview =
                GetPrayerTimesForDateUseCase(AdhanPrayerTimeCalculator())(
                    LocalDate.of(2026, 12, 3),
                    dhaka,
                    settings,
                ),
        )
    }

    @Test
    fun FR_ONB_03_methodStep_announcesItselfOnce() {
        var shown = 0
        show { MethodStepScreen(methodState(), { shown++ }, {}, {}, {}, {}) }
        compose.waitForIdle()
        assertEquals(1, shown)
    }

    @Test
    fun FR_ONB_03_methodStep_showsTheRecommendedMethodForTheCountry() {
        show { MethodStepScreen(methodState(), {}, {}, {}, {}, {}) }
        compose.onNodeWithText("How should we calculate?").assertExists()
        compose.onNode(hasText("most people in Bangladesh use", substring = true)).assertExists()
        compose.onNodeWithText("Karachi (Univ. of Islamic Sciences)").assertExists()
    }

    @Test
    fun FR_ONB_03_methodStep_changeOpensTheMethodList() {
        var changes = 0
        show { MethodStepScreen(methodState(), {}, {}, { changes++ }, {}, {}) }
        click("Change")
        assertEquals(1, changes)
    }

    @Test
    fun FR_ONB_03_methodStep_madhabSelectionFollowsTheState_andReportsAChoice() {
        val chosen = mutableListOf<Madhab>()
        show { MethodStepScreen(methodState(Madhab.HANAFI), {}, {}, {}, { chosen += it }, {}) }
        compose.onNodeWithText("Hanafi").performScrollTo().assertIsSelected()
        listOf(
            "Shafi'i",
            "Maliki",
            "Hanbali",
        ).forEach { compose.onNodeWithText(it).performScrollTo().assertIsNotSelected() }
        click("Shafi'i")
        click("Hanbali")
        assertEquals(listOf(Madhab.SHAFI, Madhab.HANBALI), chosen)
    }

    @Test
    fun FR_ONB_04_methodStep_previewListsTodaysFiveTimes() {
        show { MethodStepScreen(methodState(), {}, {}, {}, {}, {}) }
        compose.onNode(hasText("Preview for today", substring = true)).performScrollTo().assertExists()
        listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha").forEach {
            compose.onNodeWithText(it).performScrollTo().assertExists()
        }
    }

    @Test
    fun FR_ONB_01_methodStep_finishSetupFinishes() {
        var finishes = 0
        show { MethodStepScreen(methodState(), {}, {}, {}, {}, { finishes++ }) }
        clickPinned("Finish setup")
        assertEquals(1, finishes)
    }

    // --- Permissions ------------------------------------------------------------------------

    @Test
    fun FR_ADH_16_notificationAsk_canAllowOrSkip() {
        var allow = 0
        var notNow = 0
        show { NotificationPermissionScreen({ allow++ }, { notNow++ }) }
        compose.onNodeWithText("Never miss an adhan").assertExists()
        clickPinned("Allow notifications")
        clickPinned("Not now")
        assertEquals(1, allow)
        assertEquals(1, notNow)
    }

    @Test
    fun FR_ADH_16_exactAlarmAsk_canOpenSettingsOrSkip() {
        var open = 0
        var skip = 0
        show { ExactAlarmPermissionScreen({ open++ }, { skip++ }) }
        compose.onNodeWithText("Let adhan play on time").assertExists()
        clickPinned("Open settings")
        clickPinned("Skip · adhan may be up to an hour late")
        assertEquals(1, open)
        assertEquals(1, skip)
    }
}
