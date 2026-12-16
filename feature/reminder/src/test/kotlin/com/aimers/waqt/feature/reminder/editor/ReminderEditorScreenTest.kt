// Compose UI tests for the stateless reminder editor (Robolectric, JVM): the four trigger
// modes (FR-ADH-02), the minutes stepper, the clamp warning versus the info note (FR-ADH-04,
// AT-03), early heads-up (FR-ADH-05), the per-prayer silent override (FR-ADH-17) and
// Save / Cancel.

package com.aimers.waqt.feature.reminder.editor

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.calculation.AdhanPrayerTimeCalculator
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.DefaultReminderRules
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.model.ReminderTrigger
import com.aimers.waqt.core.domain.usecase.GetPrayerTimesForDateUseCase
import com.aimers.waqt.core.domain.usecase.GetPrayerVirtuesUseCase
import com.aimers.waqt.core.domain.usecase.ResolveReminderTimeUseCase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

// Espresso (used by Compose test sync) still calls InputManager.getInstance(), gone on newer SDKs.
@Config(sdk = [33])
@RunWith(RobolectricTestRunner::class)
class ReminderEditorScreenTest {
    @get:Rule val compose = createComposeRule()

    private val dhaka = GeoLocation(latitude = 23.8103, longitude = 90.4125, zoneId = ZoneId.of("Asia/Dhaka"))
    private val times =
        GetPrayerTimesForDateUseCase(AdhanPrayerTimeCalculator())(
            LocalDate.of(2026, 12, 3),
            dhaka,
            CalculationSettings(),
        )
    private val window = times[Prayer.ASR]

    private val modes = mutableListOf<TriggerMode>()
    private val minutes = mutableListOf<Int>()
    private val enabled = mutableListOf<Boolean>()
    private val headsUp = mutableListOf<Boolean>()
    private val silent = mutableListOf<Boolean?>()
    private var saves = 0
    private var closes = 0
    private var soundPickerOpens = 0

    private fun rule(
        trigger: ReminderTrigger = ReminderTrigger.AtStart,
        preReminderMinutes: Int? = null,
        playOnSilent: Boolean? = null,
    ) = DefaultReminderRules.forPrayer(Prayer.ASR).copy(
        trigger = trigger,
        preReminderMinutes = preReminderMinutes,
        playOnSilent = playOnSilent,
    )

    private val asrVirtue =
        GetPrayerVirtuesUseCase(AdhanPrayerTimeCalculator())(times, dhaka, CalculationSettings())
            .first { it.prayer == Prayer.ASR }

    private fun state(rule: ReminderRule?) =
        ReminderEditorUiState(
            prayer = Prayer.ASR,
            rule = rule,
            window = window,
            times = times,
            resolved = rule?.let { ResolveReminderTimeUseCase()(window, it, dhaka.zoneId) },
            virtue = asrVirtue,
        )

    private fun show(state: ReminderEditorUiState) {
        compose.setContent {
            WaqtTheme(darkTheme = false) {
                ReminderEditorScreen(
                    state = state,
                    onClose = { closes++ },
                    onEnabled = { enabled += it },
                    onMode = { modes += it },
                    onMinutes = { minutes += it },
                    onExactTime = {},
                    onOpenSoundPicker = { soundPickerOpens++ },
                    onHeadsUp = { headsUp += it },
                    onHeadsUpMinutes = {},
                    onPlayOnSilent = { silent += it },
                    onSave = { saves++ },
                )
            }
        }
    }

    private fun click(text: String) {
        compose.onNodeWithText(text).performScrollTo().performClick()
    }

    @Test
    fun showsTheTitleAndTodaysWindow() {
        show(state(rule()))
        compose.onNodeWithText("Asr reminder").assertExists()
        compose.onNode(hasText("Today's window", substring = true)).assertExists()
    }

    @Test
    fun FR_ADH_02_atStart_hasNoMinutesStepper() {
        show(state(rule()))
        compose.onNodeWithText("Minutes after start").assertDoesNotExist()
        compose.onNodeWithText("Minutes before end").assertDoesNotExist()
    }

    @Test
    fun FR_ADH_02_tappingAModeReportsIt() {
        show(state(rule()))
        click("After start")
        click("Exact time")
        click("Before end")
        click("At start")
        assertEquals(
            listOf(
                TriggerMode.AFTER_START,
                TriggerMode.EXACT_TIME,
                TriggerMode.BEFORE_END,
                TriggerMode.AT_START,
            ),
            modes,
        )
    }

    @Test
    fun FR_ADH_02_afterStart_showsTheStepper_andMoreAddsFive() {
        show(state(rule(ReminderTrigger.AfterStart(10))))
        compose.onNodeWithText("Minutes after start").assertExists()
        compose.onNodeWithText("10 min").assertExists()
        compose.onNodeWithContentDescription("5 minutes more").performScrollTo().performClick()
        compose.onNodeWithContentDescription("5 minutes less").performScrollTo().performClick()
        assertEquals(listOf(15, 5), minutes)
    }

    @Test
    fun FR_ADH_02_beforeEnd_showsItsOwnStepper() {
        show(state(rule(ReminderTrigger.BeforeEnd(10))))
        compose.onNodeWithText("Minutes before end").assertExists()
        compose.onNodeWithText("Minutes after start").assertDoesNotExist()
    }

    @Test
    fun stepperLessIsDisabledAtZero() {
        show(state(rule(ReminderTrigger.AfterStart(0))))
        compose.onNodeWithContentDescription("5 minutes less").assertIsNotEnabled()
        compose.onNodeWithContentDescription("5 minutes more").assertIsEnabled()
    }

    @Test
    fun FR_ADH_04_anExactTimeOutsideTheWindow_showsTheClampWarning() {
        show(state(rule(ReminderTrigger.ExactTime(LocalTime.of(3, 0)))))
        compose.onNode(hasText("Today's window doesn't include this time", substring = true)).assertExists()
    }

    @Test
    fun FR_ADH_04_anExactTimeInsideTheWindow_showsOnlyTheInfoNote() {
        val inside =
            window.start
                .atZone(dhaka.zoneId)
                .toLocalTime()
                .plusMinutes(20)
                .withSecond(0)
                .withNano(0)
        show(state(rule(ReminderTrigger.ExactTime(inside))))
        compose.onNode(hasText("Today's window doesn't include this time", substring = true)).assertDoesNotExist()
        compose.onNode(hasText("times shift through the year", substring = true)).assertExists()
    }

    @Test
    fun FR_ADH_04_otherModesShowNoClampNote() {
        show(state(rule(ReminderTrigger.AfterStart(10))))
        compose.onNode(hasText("times shift through the year", substring = true)).assertDoesNotExist()
        compose.onNode(hasText("doesn't include this time", substring = true)).assertDoesNotExist()
    }

    @Test
    fun FR_ADH_05_headsUp_turnsOnFromOff() {
        show(state(rule(preReminderMinutes = null)))
        compose.onNodeWithText("Minutes before").assertDoesNotExist()
        click("Early heads-up")
        assertEquals(listOf(true), headsUp)
    }

    @Test
    fun FR_ADH_05_headsUp_onShowsItsStepper_andTurnsOff() {
        show(state(rule(preReminderMinutes = 10)))
        compose.onNodeWithText("Minutes before").assertExists()
        click("Early heads-up")
        assertEquals(listOf(false), headsUp)
    }

    @Test
    fun FR_ADH_17_silentOverride_reportsEachChoice() {
        show(state(rule(playOnSilent = false)))
        click("Play adhan")
        click("Use setting")
        click("Stay quiet")
        assertEquals(listOf(true, null, false), silent)
    }

    @Test
    fun theSoundRowOpensThePicker() {
        show(state(rule()))
        click("Adhan sound")
        assertEquals(1, soundPickerOpens)
    }

    @Test
    fun saveAndCancel() {
        show(state(rule()))
        // The buttons are pinned below the scrolling content, so there is nothing to scroll to.
        compose.onNodeWithText("Save reminder").performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(1, saves)
        assertEquals(1, closes)
    }

    @Test
    fun whileLoading_saveIsDisabled() {
        show(ReminderEditorUiState(prayer = Prayer.ASR))
        compose.onNodeWithText("Save reminder").assertIsNotEnabled()
    }

    @Test
    fun FR_PT_09_windowBar_showsTheMakruhStart_andNoNoteBeforeIt() {
        show(state(rule()))
        compose.onNode(hasText("Makruh from about", substring = true)).assertExists()
        compose.onNode(hasText("in the makruh time", substring = true)).assertDoesNotExist()
    }

    @Test
    fun FR_PT_09_reminderInTheMakruhTime_showsAGentleNote_andCanStillBeSaved() {
        show(state(rule(trigger = ReminderTrigger.BeforeEnd(5))))
        compose.onNode(hasText("in the makruh time", substring = true)).performScrollTo().assertExists()
        compose.onNodeWithText("Save reminder").assertIsEnabled()
    }
}
