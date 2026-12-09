// Compose UI tests for the three calculation screens (Robolectric, JVM): the method picker with
// angles, "For you" badge and custom angles (FR-PT-02), the high-latitude rule picker (FR-PT-04)
// and manual adjustments of -30..+30 minutes (FR-PT-05).

package com.aimers.waqt.feature.settings.calculation

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.CalculationMethod
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.HighLatitudeRule
import com.aimers.waqt.core.domain.model.Prayer
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Espresso (used by Compose test sync) still calls InputManager.getInstance(), gone on newer SDKs.
@Config(sdk = [33])
@RunWith(RobolectricTestRunner::class)
class CalculationScreensTest {
    @get:Rule val compose = createComposeRule()

    private var backs = 0

    private fun ui(
        settings: CalculationSettings = CalculationSettings(),
        recommended: CalculationMethod? = null,
    ) = CalculationUiState(settings, recommended)

    /** The selectable radio row (children merged) whose text includes [text]. */
    private fun row(
        text: String,
        exact: Boolean = false,
    ) = compose.onNode(isSelectable() and hasText(text, substring = !exact))

    // region Method picker

    private val methods = mutableListOf<CalculationMethod>()
    private val angles = mutableListOf<Pair<Boolean, Double>>()
    private var openedHighLatitude = 0

    private fun showMethods(state: CalculationUiState) {
        compose.setContent {
            WaqtTheme(darkTheme = false) {
                MethodPickerScreen(
                    state = state,
                    onBack = { backs++ },
                    onOpenHighLatitude = { openedHighLatitude++ },
                    onSelectMethod = { methods += it },
                    onChangeAngle = { fajr, delta -> angles += fajr to delta },
                )
            }
        }
    }

    @Test
    fun FR_PT_02_methodPickerShowsTitleIntroAndBack() {
        showMethods(ui())
        compose.onNodeWithText("Calculation method").assertExists()
        compose.onNode(hasText("Pick the one your local mosque follows", substring = true)).assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun FR_PT_02_listsTheRequiredMethodsWithTheirAnglesAndRegions() {
        showMethods(ui())
        row("Karachi (Univ. of Islamic Sciences)").assertExists()
        compose.onNode(hasText("Fajr 18° · Isha 18° · Bangladesh, Pakistan, India")).assertExists()
        row("Muslim World League").performScrollTo().assertExists()
        compose.onNode(hasText("Fajr 18° · Isha 17° · Europe, Far East")).performScrollTo().assertExists()
        row("ISNA").performScrollTo().assertExists()
        row("Umm al-Qura, Makkah").performScrollTo().assertExists()
        row("Egyptian General Authority").performScrollTo().assertExists()
        row("Custom angles").performScrollTo().assertExists()
    }

    @Test
    fun FR_PT_02_theCurrentMethodIsSelected() {
        showMethods(ui(CalculationSettings(method = CalculationMethod.EGYPTIAN)))
        row("Egyptian General Authority").performScrollTo().assertIsSelected()
        row("Karachi (Univ. of Islamic Sciences)").assertIsNotSelected()
    }

    @Test
    fun FR_PT_02_tappingAMethodSelectsIt() {
        showMethods(ui())
        row("Muslim World League").performScrollTo().performClick()
        row("Umm al-Qura, Makkah").performScrollTo().performClick()
        assertEquals(listOf(CalculationMethod.MUSLIM_WORLD_LEAGUE, CalculationMethod.UMM_AL_QURA), methods)
    }

    @Test
    fun FR_PT_02_theCountrysRecommendationIsBadged() {
        showMethods(ui(recommended = CalculationMethod.KARACHI))
        compose.onAllNodesWithText("For you").assertCountEquals(1)
    }

    @Test
    fun withoutARecommendation_noBadge() {
        showMethods(ui(recommended = null))
        compose.onNodeWithText("For you").assertDoesNotExist()
    }

    @Test
    fun customAngles_areHiddenUnlessCustomIsSelected() {
        showMethods(ui())
        compose.onNodeWithText("Fajr angle").assertDoesNotExist()
    }

    @Test
    fun FR_PT_02_customShowsFajrAndIshaAngleSteppers() {
        showMethods(
            ui(
                CalculationSettings(
                    method = CalculationMethod.CUSTOM,
                    customFajrAngle = 16.5,
                    customIshaAngle = 14.0,
                ),
            ),
        )
        compose.onNodeWithText("Fajr angle").performScrollTo().assertExists()
        compose.onNodeWithText("Isha angle").performScrollTo().assertExists()
        compose.onNodeWithText("16.5°").performScrollTo().assertExists()
        compose.onNodeWithText("14.0°").performScrollTo().assertExists()
    }

    @Test
    fun FR_PT_02_customAngleSteppersMoveInHalfDegrees() {
        showMethods(ui(CalculationSettings(method = CalculationMethod.CUSTOM)))
        compose.onAllNodesWithContentDescription("Decrease angle")[0].performScrollTo().performClick()
        compose.onAllNodesWithContentDescription("Increase angle")[0].performScrollTo().performClick()
        compose.onAllNodesWithContentDescription("Increase angle")[1].performScrollTo().performClick()
        assertEquals(listOf(true to -0.5, true to 0.5, false to 0.5), angles)
    }

    @Test
    fun FR_PT_02_anAngleAtItsLimitCannotGoFurther() {
        showMethods(
            ui(
                CalculationSettings(
                    method = CalculationMethod.CUSTOM,
                    customFajrAngle = CalculationSettings.ANGLE_RANGE.start,
                    customIshaAngle = CalculationSettings.ANGLE_RANGE.endInclusive,
                ),
            ),
        )
        compose.onAllNodesWithContentDescription("Decrease angle")[0].performScrollTo().assertIsNotEnabled()
        compose.onAllNodesWithContentDescription("Increase angle")[0].performScrollTo().assertIsEnabled()
        compose.onAllNodesWithContentDescription("Increase angle")[1].performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun FR_PT_04_methodPickerLinksToTheHighLatitudeRuleShowingTheCurrentOne() {
        showMethods(ui(CalculationSettings(highLatitudeRule = HighLatitudeRule.MIDDLE_OF_THE_NIGHT)))
        compose.onNodeWithText("Middle of the night · only used far north or south").performScrollTo().assertExists()
        compose.onNodeWithText("High-latitude rule").performScrollTo().performClick()
        assertEquals(1, openedHighLatitude)
    }

    // endregion

    // region High-latitude rule

    private val rules = mutableListOf<HighLatitudeRule?>()

    private fun showHighLatitude(state: CalculationUiState) {
        compose.setContent {
            WaqtTheme(darkTheme = false) {
                HighLatitudeScreen(state = state, onBack = { backs++ }, onSelect = { rules += it })
            }
        }
    }

    @Test
    fun FR_PT_04_offersAutomaticAndTheThreeRules() {
        showHighLatitude(ui())
        compose.onNodeWithText("High-latitude rule").assertExists()
        listOf("Automatic", "Middle of the night", "Seventh of the night", "Twilight angle").forEach {
            row(it, exact = true).performScrollTo().assertExists()
        }
        compose.onNodeWithText("Seventh of the night above 48° latitude").performScrollTo().assertExists()
    }

    @Test
    fun FR_PT_04_automaticIsSelectedByDefault() {
        showHighLatitude(ui())
        row("Automatic", exact = true).assertIsSelected()
        row("Twilight angle", exact = true).assertIsNotSelected()
    }

    @Test
    fun FR_PT_04_aChosenRuleIsSelected() {
        showHighLatitude(ui(CalculationSettings(highLatitudeRule = HighLatitudeRule.TWILIGHT_ANGLE)))
        row("Twilight angle", exact = true).performScrollTo().assertIsSelected()
        row("Automatic", exact = true).assertIsNotSelected()
    }

    @Test
    fun FR_PT_04_tappingARuleReportsIt_andAutomaticReportsNull() {
        showHighLatitude(ui(CalculationSettings(highLatitudeRule = HighLatitudeRule.TWILIGHT_ANGLE)))
        row("Middle of the night", exact = true).performScrollTo().performClick()
        row("Automatic", exact = true).performScrollTo().performClick()
        assertEquals(listOf(HighLatitudeRule.MIDDLE_OF_THE_NIGHT, null), rules)
    }

    @Test
    fun highLatitudeBackGoesBack() {
        showHighLatitude(ui())
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    // endregion

    // region Adjustments

    private val changes = mutableListOf<Pair<Prayer, Int>>()
    private var resets = 0

    private fun showAdjustments(state: CalculationUiState) {
        compose.setContent {
            WaqtTheme(darkTheme = false) {
                AdjustmentsScreen(
                    state = state,
                    onBack = { backs++ },
                    onChange = { prayer, delta -> changes += prayer to delta },
                    onReset = { resets++ },
                )
            }
        }
    }

    @Test
    fun FR_PT_05_listsAllSixTimesAtZeroByDefault() {
        showAdjustments(ui())
        listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha").forEach {
            compose.onNodeWithText(it).performScrollTo().assertExists()
        }
        compose.onAllNodesWithText("0 min").assertCountEquals(6)
    }

    @Test
    fun FR_PT_05_showsSignedAdjustments() {
        showAdjustments(
            ui(CalculationSettings(adjustmentsMinutes = mapOf(Prayer.FAJR to 5, Prayer.ISHA to -3))),
        )
        compose.onNodeWithText("+5 min").performScrollTo().assertExists()
        compose.onNodeWithText("−3 min").performScrollTo().assertExists()
        compose.onAllNodesWithText("0 min").assertCountEquals(4)
    }

    @Test
    fun FR_PT_05_steppersMoveOneMinuteAtATime() {
        showAdjustments(ui())
        compose.onNodeWithContentDescription("Make Asr one minute earlier").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Make Maghrib one minute later").performScrollTo().performClick()
        assertEquals(listOf(Prayer.ASR to -1, Prayer.MAGHRIB to 1), changes)
    }

    @Test
    fun FR_PT_05_adjustmentsStopAtPlusAndMinus30() {
        showAdjustments(
            ui(CalculationSettings(adjustmentsMinutes = mapOf(Prayer.FAJR to -30, Prayer.ISHA to 30))),
        )
        compose.onNodeWithContentDescription("Make Fajr one minute earlier").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithContentDescription("Make Fajr one minute later").performScrollTo().assertIsEnabled()
        compose.onNodeWithContentDescription("Make Isha one minute later").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithContentDescription("Make Isha one minute earlier").performScrollTo().assertIsEnabled()
    }

    @Test
    fun FR_PT_05_resetAllReportsTheTap() {
        showAdjustments(ui())
        compose.onNodeWithText("Reset all to 0").performScrollTo().performClick()
        assertEquals(1, resets)
    }

    @Test
    fun adjustmentsShowTheIntro_andBackGoesBack() {
        showAdjustments(ui())
        compose.onNode(hasText("up to 30 minutes", substring = true)).assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    // endregion
}
