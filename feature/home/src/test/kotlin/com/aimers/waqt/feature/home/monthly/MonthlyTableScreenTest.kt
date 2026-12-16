// Compose UI tests for the monthly timetable (Robolectric, JVM): month title and method/madhab
// header, one spoken row per day with all six times (FR-HOME-06), the footnote, back, and large
// text (NFR-12).

package com.aimers.waqt.feature.home.monthly

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.calculation.AdhanPrayerTimeCalculator
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.Madhab
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.VirtueBoundary
import com.aimers.waqt.core.domain.model.VirtueKind
import com.aimers.waqt.core.domain.model.VirtueMarker
import com.aimers.waqt.core.domain.model.VirtueRules
import com.aimers.waqt.core.domain.usecase.GetMonthPrayerTimesUseCase
import com.aimers.waqt.feature.home.dhakaLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.YearMonth

// Espresso (used by Compose test sync) still calls InputManager.getInstance(), gone on newer SDKs.
@Config(sdk = [33])
@RunWith(RobolectricTestRunner::class)
class MonthlyTableScreenTest {
    @get:Rule val compose = createComposeRule()

    private var backs = 0

    private fun state(
        settings: CalculationSettings = CalculationSettings(),
        focused: LocalDate? = null,
    ) = MonthlyTableUiState(
        month = YearMonth.of(2026, 12),
        today = LocalDate.of(2026, 12, 3),
        focused = focused,
        location = dhakaLocation,
        settings = settings,
        days = GetMonthPrayerTimesUseCase(AdhanPrayerTimeCalculator())(YearMonth.of(2026, 12), dhakaLocation, settings),
    )

    private fun show(
        state: MonthlyTableUiState?,
        fontScale: Float? = null,
    ) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides if (fontScale == null) density else Density(density.density, fontScale),
            ) {
                WaqtTheme(darkTheme = false) { MonthlyTableScreen(state, onBack = { backs++ }) }
            }
        }
    }

    @Test
    fun showsTheMonthInTheTitle() {
        show(state())
        compose.onNodeWithText("December 2026").assertExists()
    }

    @Test
    fun backGoesBack() {
        show(state())
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun whileLoading_showsNoTable() {
        show(null)
        compose.onNodeWithText("Date").assertDoesNotExist()
        compose.onNode(hasText("Calculated on your phone", substring = true)).assertDoesNotExist()
    }

    @Test
    fun FR_HOME_06_headerNamesThePlaceMethodAndMadhab() {
        show(state(CalculationSettings(madhab = Madhab.HANAFI)))
        compose.onNodeWithText("Dhaka · Karachi method · Hanafi").assertExists()
    }

    @Test
    fun FR_HOME_06_headerFollowsTheMadhab() {
        show(state(CalculationSettings(madhab = Madhab.SHAFI)))
        compose.onNodeWithText("Dhaka · Karachi method · Shafi'i").assertExists()
    }

    @Test
    fun FR_HOME_06_columnHeadersAreDateAndTheSixTimes() {
        show(state())
        compose.onNodeWithText("Date").assertExists()
        listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha").forEach {
            compose.onAllNodesWithText(it).assertCountEquals(1)
        }
    }

    @Test
    fun FR_HOME_06_everyDayOfTheMonthHasASpokenRowWithAllSixTimes() {
        show(state())
        compose.onAllNodes(hasContentDescription("December 2026, Fajr ", substring = true)).assertCountEquals(31)
        compose
            .onNode(hasContentDescription("Thursday, 3 December 2026, Fajr ", substring = true))
            .assertExists()
        val spoken =
            compose
                .onNode(hasContentDescription("Thursday, 3 December 2026, Fajr ", substring = true))
                .fetchSemanticsNode()
                .config[SemanticsProperties.ContentDescription]
                .single()
        listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha").forEach {
            assertTrue("$it missing from: $spoken", spoken.contains("$it "))
        }
    }

    @Test
    fun showsTheFootnoteAboutOneMinuteDifferences() {
        show(state())
        compose.onNode(hasText("times may differ by a minute", substring = true)).assertExists()
    }

    @Test
    fun aFocusedDayStillShowsEveryRow() {
        show(state(focused = LocalDate.of(2026, 12, 15)))
        compose.onAllNodes(hasContentDescription("December 2026, Fajr ", substring = true)).assertCountEquals(31)
    }

    @Test
    fun NFR_12_stillShowsEveryRowAtTwiceTheFontSize() {
        show(state(), fontScale = 2f)
        compose.onNodeWithText("Date").assertExists()
        compose.onAllNodes(hasContentDescription("December 2026, Fajr ", substring = true)).assertCountEquals(31)
    }

    @Test
    fun FR_PT_09_makruhColumn_replacesSunriseWhenSwitchedOn() {
        val base = state()
        val withMakruh =
            base.copy(
                asrDisliked =
                    base.days.associate { day ->
                        day.date to
                            VirtueMarker(
                                VirtueKind.MAKRUH_FROM,
                                day[Prayer.MAGHRIB].start.minusSeconds(25 * 60),
                                VirtueRules.YELLOWING,
                                needsScholarReview = true,
                            )
                    },
            )
        show(withMakruh)
        compose.onNodeWithText("Makruh").assertDoesNotExist()
        compose.onNode(isToggleable()).performClick()
        compose.onNodeWithText("Makruh").assertExists()
        compose.onNodeWithText("Sunrise").assertDoesNotExist()
        compose.onNodeWithText("Waiting for a scholar's check").performScrollTo().assertExists()
    }

    @Test
    fun FR_PT_09_excuseOnlySchools_sayExcuseNotMakruh() {
        val base = state()
        show(
            base.copy(
                asrDisliked =
                    base.days.associate { day ->
                        day.date to
                            VirtueMarker(
                                VirtueKind.EXCUSE_ONLY_FROM,
                                day[Prayer.ASR].start.plusSeconds(45 * 60),
                                VirtueBoundary.DoubleShadow,
                                needsScholarReview = false,
                            )
                    },
            ),
        )
        compose.onNode(isToggleable()).performClick()
        compose.onNodeWithText("Excuse").assertExists()
        compose.onNodeWithText("Makruh").assertDoesNotExist()
    }
}
