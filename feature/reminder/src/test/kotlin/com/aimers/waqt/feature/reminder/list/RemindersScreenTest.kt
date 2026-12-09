// Compose UI tests for the "Adhan & reminders" list (Robolectric, JVM): one row per prayer with
// its trigger and sound or "Off" (FR-ADH-01, FR-ADH-02), opening a prayer's editor, and the two
// global switches with their defaults, silent ON and Do Not Disturb OFF (FR-ADH-17, FR-ADH-11).

package com.aimers.waqt.feature.reminder.list

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.DefaultReminderRules
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.model.ReminderTrigger
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalTime

// Espresso (used by Compose test sync) still calls InputManager.getInstance(), gone on newer SDKs.
@Config(sdk = [33])
@RunWith(RobolectricTestRunner::class)
class RemindersScreenTest {
    @get:Rule val compose = createComposeRule()

    private val edited = mutableListOf<Prayer>()
    private val silent = mutableListOf<Boolean>()
    private val dnd = mutableListOf<Boolean>()
    private var backs = 0

    private fun show(
        rules: List<ReminderRule> = DefaultReminderRules.all,
        preferences: AppPreferences = AppPreferences(),
    ) {
        compose.setContent {
            WaqtTheme(darkTheme = false) {
                RemindersScreen(
                    state = RemindersUiState(rules, preferences),
                    onBack = { backs++ },
                    onEdit = { edited += it },
                    onPlayOnSilent = { silent += it },
                    onPlayDuringDnd = { dnd += it },
                )
            }
        }
    }

    private fun withTrigger(
        prayer: Prayer,
        trigger: ReminderTrigger,
        enabled: Boolean = true,
    ) = DefaultReminderRules.all.map {
        if (it.prayer == prayer) it.copy(trigger = trigger, enabled = enabled) else it
    }

    private fun expectText(
        text: String,
        substring: Boolean = false,
    ) {
        compose.onNode(hasText(text, substring = substring)).performScrollTo().assertExists()
    }

    @Test
    fun showsTheTitleAndBackGoesBack() {
        show()
        compose.onNodeWithText("Adhan & reminders").assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun FR_ADH_01_listsAllSixPrayers() {
        show()
        listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha").forEach { expectText(it) }
    }

    @Test
    fun FR_ADH_14_defaultsShowAtStartForFiveAndOffForSunrise() {
        show()
        compose.onAllNodes(hasText("At start · Adhan")).assertCountEquals(5)
        compose.onAllNodes(hasText("Off")).assertCountEquals(1)
    }

    @Test
    fun FR_ADH_02_afterStartSummary() {
        show(withTrigger(Prayer.ASR, ReminderTrigger.AfterStart(15)))
        expectText("15 min after start · Adhan")
    }

    @Test
    fun FR_ADH_02_beforeEndSummary() {
        show(withTrigger(Prayer.ISHA, ReminderTrigger.BeforeEnd(10)))
        expectText("10 min before end · Adhan")
    }

    @Test
    fun FR_ADH_02_exactTimeSummary() {
        show(withTrigger(Prayer.DHUHR, ReminderTrigger.ExactTime(LocalTime.of(13, 30))))
        expectText("At 1:30", substring = true)
    }

    @Test
    fun aTurnedOffPrayerSaysOffWhateverItsTrigger() {
        show(withTrigger(Prayer.FAJR, ReminderTrigger.AfterStart(15), enabled = false))
        compose.onNode(hasText("15 min after start", substring = true)).assertDoesNotExist()
        // Fajr and Sunrise are both off now.
        compose.onAllNodes(hasText("Off")).assertCountEquals(2)
    }

    @Test
    fun tappingARowOpensThatPrayersEditor() {
        show()
        compose.onNodeWithText("Asr").performScrollTo().performClick()
        compose.onNodeWithText("Sunrise").performScrollTo().performClick()
        assertEquals(listOf(Prayer.ASR, Prayer.SUNRISE), edited)
    }

    @Test
    fun FR_ADH_17_silentSwitch_isOnByDefault_andTurnsOff() {
        show()
        compose.onNodeWithText("Play adhan when phone is on silent").performScrollTo().assertIsOn()
        compose.onNodeWithText("Play adhan when phone is on silent").performClick()
        assertEquals(listOf(false), silent)
    }

    @Test
    fun FR_ADH_11_dndSwitch_isOffByDefault_andTurnsOn() {
        show()
        compose.onNodeWithText("Play adhan during Do Not Disturb").performScrollTo().assertIsOff()
        compose.onNodeWithText("Play adhan during Do Not Disturb").performClick()
        assertEquals(listOf(true), dnd)
    }

    @Test
    fun theSwitchesFollowThePreferences() {
        show(preferences = AppPreferences(playOnSilent = false, playDuringDnd = true))
        compose.onNodeWithText("Play adhan when phone is on silent").performScrollTo().assertIsOff()
        compose.onNodeWithText("Play adhan during Do Not Disturb").performScrollTo().assertIsOn()
    }
}
