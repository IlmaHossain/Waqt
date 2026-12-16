// Compose UI tests for the stateless Home screen (Robolectric, JVM): states, the "Adhan is off"
// banner (FR-ADH-16), bell toggles (FR-HOME-03), reminder editing by long press (UC-02),
// Jumu'ah on Fridays (FR-HOME-05) and the monthly table link (FR-HOME-06).

package com.aimers.waqt.feature.home

import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.calculation.AdhanPrayerTimeCalculator
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.PrayerVirtue
import com.aimers.waqt.core.domain.model.VirtueBoundary
import com.aimers.waqt.core.domain.model.VirtueKind
import com.aimers.waqt.core.domain.model.VirtueMarker
import com.aimers.waqt.core.domain.usecase.GetDayPartUseCase
import com.aimers.waqt.core.domain.usecase.GetPrayerTimesForDateUseCase
import com.aimers.waqt.core.ui.DayPartSource
import com.aimers.waqt.core.ui.LocalDayPartSource
import com.aimers.waqt.core.ui.PrayerVirtueSheetContent
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

// Espresso (used by Compose test sync) still calls InputManager.getInstance(), gone on newer SDKs.
@Config(sdk = [33])
@RunWith(RobolectricTestRunner::class)
class HomeScreenTest {
    @get:Rule val compose = createComposeRule()

    private val toggled = mutableListOf<Pair<Prayer, Boolean>>()
    private val edited = mutableListOf<Prayer>()
    private var allowTaps = 0
    private var monthlyTaps = 0

    private fun show(
        state: HomeUiState,
        notificationsOn: Boolean = true,
    ) {
        compose.setContent {
            WaqtTheme(darkTheme = false) {
                HomeScreen(
                    state = state,
                    notificationsOn = notificationsOn,
                    onAllowNotifications = { allowTaps++ },
                    onOpenLocation = {},
                    onToggleLanguage = {},
                    onOpenNotifications = {},
                    onBellToggle = { prayer, on -> toggled += prayer to on },
                    onEditReminder = { edited += it },
                    onOpenMonthlyTable = { monthlyTaps++ },
                )
            }
        }
    }

    @Test
    fun noLocation_showsTheChooseLocationMessage() {
        show(HomeUiState.NoLocation)
        compose.onNodeWithText("Choose a location in Settings to see prayer times.").assertIsDisplayed()
    }

    @Test
    fun ready_listsAllSixTimes() {
        show(HomeUiState.Ready(todayState()))
        compose.onNodeWithText("Today's prayers").assertExists()
        listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha").forEach {
            compose.onNodeWithText(it).assertExists()
        }
    }

    @Test
    fun FR_ADH_16_banner_isShownOnlyWhenNotificationsAreOff_andTapAsks() {
        show(HomeUiState.Ready(todayState()), notificationsOn = false)
        compose.onNodeWithText("Adhan is off — tap to allow").performClick()
        assertEquals(1, allowTaps)
    }

    @Test
    fun FR_ADH_16_banner_isHiddenWhenNotificationsAreOn() {
        show(HomeUiState.Ready(todayState()), notificationsOn = true)
        compose.onNodeWithText("Adhan is off — tap to allow").assertDoesNotExist()
    }

    @Test
    fun FR_HOME_03_bell_turnsAnEnabledPrayerOff() {
        show(HomeUiState.Ready(todayState()))
        compose.onNodeWithContentDescription("Turn off adhan for Asr").performScrollTo().performClick()
        assertEquals(listOf(Prayer.ASR to false), toggled)
    }

    @Test
    fun FR_HOME_03_bell_turnsSunriseOnBecauseItStartsOff() {
        show(HomeUiState.Ready(todayState()))
        compose.onNodeWithContentDescription("Turn on adhan for Sunrise").performScrollTo().performClick()
        assertEquals(listOf(Prayer.SUNRISE to true), toggled)
    }

    @Test
    fun UC_02_longPressOnARow_opensThatReminder() {
        show(HomeUiState.Ready(todayState()))
        compose.onNodeWithText("Asr").performScrollTo().performTouchInput { longClick() }
        assertEquals(listOf(Prayer.ASR), edited)
    }

    @Test
    fun UC_02_tapOnARow_opensThatReminder() {
        show(HomeUiState.Ready(todayState()))
        compose.onNodeWithText("Asr").performScrollTo().performClick()
        assertEquals(listOf(Prayer.ASR), edited)
    }

    @Test
    fun FR_HOME_05_dhuhrReadsJumuahOnFridays() {
        show(HomeUiState.Ready(todayState(instant = "2026-12-04T10:00:00+06:00")))
        compose.onNodeWithText("Jumu'ah").assertExists()
        compose.onAllNodesWithText("Dhuhr").assertCountEquals(0)
    }

    @Test
    fun FR_HOME_05_dhuhrReadsDhuhrOtherDays() {
        show(HomeUiState.Ready(todayState()))
        compose.onNodeWithText("Dhuhr").assertExists()
        compose.onAllNodesWithText("Jumu'ah").assertCountEquals(0)
    }

    @Test
    fun FR_HOME_06_monthlyTableLink_opensTheTable() {
        show(HomeUiState.Ready(todayState()))
        compose.onNode(hasText("Monthly table")).performClick()
        assertEquals(1, monthlyTaps)
    }

    @Test
    fun FR_PT_09_rows_showTheSchoolsMakruhTimes_withAboutWhenApproximate() {
        show(HomeUiState.Ready(todayState()))
        // Hanafi (default): Asr and Maghrib are approximate, Isha's night fractions are not.
        // Hanafi (default): Asr, Maghrib and Isha are all approximate until a scholar confirms them.
        compose.onAllNodes(hasText("Makruh from about", substring = true)).assertCountEquals(3)
        compose.onNode(hasText("Preferred until about", substring = true)).assertExists()
        // Fajr and Dhuhr have no makruh part for Hanafi, so only three info buttons.
        compose.onAllNodes(hasContentDescription("preferred and makruh times", substring = true)).assertCountEquals(3)
    }

    @Test
    fun FR_PT_09_currentPrayer_saysWhenTheMakruhTimeHasBegun() {
        show(HomeUiState.Ready(todayState(instant = "2026-12-03T16:55:00+06:00")))
        compose.onNode(hasText("Now · makruh time", substring = true)).assertExists()
    }

    @Test
    fun FR_PT_09_infoSheet_explainsTheRule_andAsksForAScholarsCheck() {
        // The sheet's own window isn't visible to Robolectric; test its content directly.
        val today = todayState()
        compose.setContent {
            WaqtTheme(darkTheme = false) {
                PrayerVirtueSheetContent(
                    "Asr: preferred and makruh times",
                    today.virtues.getValue(Prayer.ASR),
                    today.location.zoneId,
                )
            }
        }
        compose.onNodeWithText("Asr: preferred and makruh times").assertExists()
        compose.onNode(hasText("Makruh from about", substring = true)).assertExists()
        compose.onNode(hasText("When the sun turns yellow", substring = true)).assertExists()
        compose.onNode(hasText("still counts", substring = true)).assertExists()
        compose.onNodeWithText("Waiting for a scholar's check").assertExists()
    }

    @Test
    fun FR_PT_09_infoSheet_hasNoScholarNoteWhenEveryTimeIsConfirmed() {
        // Hanbali Asr: excuse-only from the 2x shadow, taken straight from the texts.
        val today = todayState()
        val confirmed =
            PrayerVirtue(
                Prayer.ASR,
                listOf(
                    VirtueMarker(
                        VirtueKind.EXCUSE_ONLY_FROM,
                        today.times[Prayer.ASR].start.plusSeconds(45 * 60),
                        VirtueBoundary.DoubleShadow,
                        needsScholarReview = false,
                    ),
                ),
            )
        compose.setContent {
            WaqtTheme(darkTheme = false) { PrayerVirtueSheetContent("Asr", confirmed, today.location.zoneId) }
        }
        compose.onNode(hasText("twice its object", substring = true)).assertExists()
        compose.onNodeWithText("Waiting for a scholar's check").assertDoesNotExist()
    }

    @Test
    fun FR_PT_09_ishaSheet_showsTheScholarNote() {
        val today = todayState()
        compose.setContent {
            WaqtTheme(darkTheme = false) {
                PrayerVirtueSheetContent("Isha", today.virtues.getValue(Prayer.ISHA), today.location.zoneId)
            }
        }
        compose.onNode(hasText("A third of the way through the night", substring = true)).assertExists()
        compose.onNodeWithText("Waiting for a scholar's check").assertExists()
    }

    @Test
    fun FR_PT_09_afterMidnight_lastNightsIshaIsMakruhPastHalfTheNight() {
        // 1 AM on 4 Dec: yesterday's Isha is still current and past half the night (Hanafi makruh).
        show(HomeUiState.Ready(todayState(instant = "2026-12-04T01:00:00+06:00")))
        compose.onNode(hasText("Now · makruh time", substring = true)).assertExists()
    }

    @Test
    fun FR_PT_09_lateEvening_ishaBeforeHalfTheNightIsNotMakruh() {
        show(HomeUiState.Ready(todayState(instant = "2026-12-03T21:00:00+06:00")))
        compose.onNode(hasText("Now · makruh time", substring = true)).assertDoesNotExist()
    }

    /** Home in Bangla, with day parts from the real prayer times in Dhaka (as the app provides them). */
    private fun showBangla(state: HomeUiState) {
        val getDayPart = GetDayPartUseCase(GetPrayerTimesForDateUseCase(AdhanPrayerTimeCalculator()))
        val source = DayPartSource { instant, _ -> getDayPart(instant, dhakaLocation, CalculationSettings()) }
        compose.setContent {
            val base = LocalContext.current
            val config = Configuration(LocalConfiguration.current).apply { setLocale(Locale.forLanguageTag("bn")) }
            val bangla = base.createConfigurationContext(config)
            CompositionLocalProvider(
                LocalContext provides bangla,
                LocalConfiguration provides config,
                LocalDayPartSource provides source,
            ) {
                WaqtTheme(darkTheme = false, bangla = true) {
                    HomeScreen(
                        state = state,
                        notificationsOn = true,
                        onAllowNotifications = {},
                        onOpenLocation = {},
                        onToggleLanguage = {},
                        onOpenNotifications = {},
                        onBellToggle = { _, _ -> },
                        onEditReminder = {},
                        onOpenMonthlyTable = {},
                    )
                }
            }
        }
    }

    @Test
    fun FR_LANG_03_banglaTimes_takeTheirWordFromThePrayerTimes() {
        showBangla(HomeUiState.Ready(todayState()))
        // 3 Dec 2026, Dhaka, Hanafi. Isha at 6:31 PM starts রাত (clock hours said সন্ধ্যা until 8 PM).
        compose.onNodeWithText("রাত ৬:৩১").assertExists()
        compose.onNodeWithText("সন্ধ্যা ৬:৩১").assertDoesNotExist()
        compose.onNodeWithText("বিকাল ৩:৩৫").assertExists()
        compose.onNode(hasText("শেষ ভোর", substring = true)).assertExists()
    }
}
