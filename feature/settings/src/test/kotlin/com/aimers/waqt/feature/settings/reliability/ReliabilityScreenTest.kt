// Compose UI tests for "Make adhan reliable" (Robolectric, JVM): the progress summary, the five
// checks with Fix / Open buttons that report which check to fix (FR-REL-01, FR-REL-02), the
// maker-specific autostart note, "Test adhan in 1 minute", Diagnostics and Done (FR-REL-03,
// FR-ADH-16).

package com.aimers.waqt.feature.settings.reliability

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.aimers.waqt.core.designsystem.theme.WaqtTheme
import com.aimers.waqt.core.domain.model.DeviceStatus
import com.aimers.waqt.core.domain.model.ReliabilityCheck
import com.aimers.waqt.core.domain.model.ReliabilityItem
import com.aimers.waqt.core.domain.model.RingerMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Espresso (used by Compose test sync) still calls InputManager.getInstance(), gone on newer SDKs.
@Config(sdk = [33])
@RunWith(RobolectricTestRunner::class)
class ReliabilityScreenTest {
    @get:Rule val compose = createComposeRule()

    private val fixed = mutableListOf<ReliabilityCheck>()
    private var tests = 0
    private var dones = 0
    private var diagnostics = 0
    private var backs = 0

    private fun status(
        manufacturer: String = "google",
        autostart: Boolean = false,
    ) = DeviceStatus(
        notificationsAllowed = true,
        exactAlarmsAllowed = true,
        fullScreenAllowed = true,
        batteryUnrestricted = true,
        dndActive = false,
        ringerMode = RingerMode.NORMAL,
        alarmVolumePercent = 80,
        manufacturer = manufacturer,
        hasAutostartSetting = autostart,
    )

    private fun checklist(vararg failing: ReliabilityCheck) =
        ReliabilityCheck.entries.map { ReliabilityItem(it, it !in failing) }

    private fun show(
        checklist: List<ReliabilityItem> = checklist(),
        status: DeviceStatus? = status(),
    ) {
        compose.setContent {
            WaqtTheme(darkTheme = false) {
                ReliabilityScreen(
                    state = ReliabilityUiState(checklist = checklist, status = status),
                    onBack = { backs++ },
                    onDone = { dones++ },
                    onOpenDiagnostics = { diagnostics++ },
                    onFix = { fixed += it },
                    onTest = { tests++ },
                )
            }
        }
    }

    @Test
    fun showsTheTitle_andBackGoesBack() {
        show()
        compose.onNodeWithText("Make adhan reliable").assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun FR_REL_01_listsTheFiveChecks() {
        show()
        listOf("Notifications", "Alarms & reminders", "Show on lock screen", "Battery optimisation", "Autostart")
            .forEach { compose.onNodeWithText(it).performScrollTo().assertExists() }
    }

    @Test
    fun FR_REL_01_whenAllPass_summaryIsCompleteAndThereAreNoFixButtons() {
        show()
        compose.onNodeWithText("5 of 5 checks passed").assertExists()
        compose.onNodeWithText("Everything is set. The adhan will play on time.").assertExists()
        compose.onNode(hasText("left", substring = true)).assertDoesNotExist()
        compose.onAllNodesWithText("Fix").assertCountEquals(0)
        compose.onAllNodesWithText("Open").assertCountEquals(0)
    }

    @Test
    fun FR_REL_01_failingChecksCountAsLeft() {
        show(checklist(ReliabilityCheck.NOTIFICATIONS, ReliabilityCheck.BATTERY))
        compose.onNodeWithText("3 of 5 checks passed").assertExists()
        compose.onNodeWithText("2 left").assertExists()
        compose.onNodeWithText("Fix the remaining steps", substring = true).assertExists()
    }

    @Test
    fun FR_ADH_16_noExactAlarms_isFlaggedWithItsConsequence() {
        show(checklist(ReliabilityCheck.EXACT_ALARMS))
        compose
            .onNodeWithText("Off: adhan may be up to an hour late, or come as a silent notification")
            .performScrollTo()
            .assertExists()
    }

    @Test
    fun FR_ADH_16_noNotifications_isFlagged() {
        show(checklist(ReliabilityCheck.NOTIFICATIONS))
        compose.onNodeWithText("Needed for the adhan to show").performScrollTo().assertExists()
    }

    @Test
    fun passingChecksShowTheirOkText() {
        show(checklist(ReliabilityCheck.NOTIFICATIONS))
        compose.onNodeWithText("Exact alarms allowed").performScrollTo().assertExists()
        compose.onNodeWithText("No restrictions").performScrollTo().assertExists()
    }

    @Test
    fun FR_REL_01_fixButtonReportsTheFailingCheck() {
        show(checklist(ReliabilityCheck.EXACT_ALARMS, ReliabilityCheck.BATTERY))
        compose.onAllNodesWithText("Fix").assertCountEquals(2)
        compose.onAllNodesWithText("Fix")[0].performScrollTo().performClick()
        compose.onAllNodesWithText("Fix")[1].performScrollTo().performClick()
        assertEquals(listOf(ReliabilityCheck.EXACT_ALARMS, ReliabilityCheck.BATTERY), fixed)
    }

    @Test
    fun FR_REL_02_autostartHasAnOpenButton() {
        show(checklist(ReliabilityCheck.AUTOSTART))
        compose.onNodeWithText("Open").performScrollTo().performClick()
        assertEquals(listOf(ReliabilityCheck.AUTOSTART), fixed)
    }

    @Test
    fun FR_REL_02_aMakerWithAutostartIsNamedInTheNote() {
        show(checklist(ReliabilityCheck.AUTOSTART), status(manufacturer = "xiaomi", autostart = true))
        compose
            .onNodeWithText("Xiaomi phone detected. It closes apps in the background, so the steps below are needed.")
            .assertExists()
    }

    @Test
    fun aMakerWithoutAutostartGetsTheGenericNote() {
        show(checklist(ReliabilityCheck.BATTERY), status(manufacturer = "samsung", autostart = false))
        compose.onNode(hasText("phone detected", substring = true)).assertDoesNotExist()
        compose.onNodeWithText("Fix the remaining steps", substring = true).assertExists()
    }

    @Test
    fun FR_REL_03_testAdhanButtonReportsTheTap() {
        show()
        compose.onNodeWithText("Test adhan in 1 minute").performClick()
        assertEquals(1, tests)
    }

    @Test
    fun diagnosticsAndDoneReportTaps() {
        show()
        compose.onNodeWithText("Diagnostics").performScrollTo().performClick()
        compose.onNodeWithText("Done for now").performClick()
        assertEquals(1, diagnostics)
        assertEquals(1, dones)
    }
}
