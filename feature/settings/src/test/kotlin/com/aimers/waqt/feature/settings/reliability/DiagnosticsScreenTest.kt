// Compose UI tests for Diagnostics (Robolectric, JVM): the "test adhan in 1 minute" card with its
// countdown and Cancel (FR-REL-04), phone status rows with Fix buttons (FR-REL-05), booked
// alarms, the last adhan's outcome and the support report button (FR-REL-06).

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
import com.aimers.waqt.core.domain.model.AdhanLogEntry
import com.aimers.waqt.core.domain.model.AdhanOutcome
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.DeviceStatus
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReliabilityCheck
import com.aimers.waqt.core.domain.model.RingerMode
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.ZoneId

// Espresso (used by Compose test sync) still calls InputManager.getInstance(), gone on newer SDKs.
@Config(sdk = [33])
@RunWith(RobolectricTestRunner::class)
class DiagnosticsScreenTest {
    @get:Rule val compose = createComposeRule()

    private val dhaka = ZoneId.of("Asia/Dhaka")
    private val now = Instant.parse("2026-12-03T12:00:00+06:00")

    private val fixed = mutableListOf<ReliabilityCheck>()
    private var tests = 0
    private var cancels = 0
    private var shares = 0
    private var backs = 0

    private fun status(
        notifications: Boolean = true,
        exactAlarms: Boolean = true,
        battery: Boolean = true,
        dnd: Boolean = false,
        volume: Int = 80,
    ) = DeviceStatus(
        notificationsAllowed = notifications,
        exactAlarmsAllowed = exactAlarms,
        fullScreenAllowed = true,
        batteryUnrestricted = battery,
        dndActive = dnd,
        ringerMode = RingerMode.NORMAL,
        alarmVolumePercent = volume,
        manufacturer = "google",
        hasAutostartSetting = false,
    )

    private fun alarm(
        kind: AlarmKind,
        prayer: Prayer?,
        at: Instant,
    ) = ScheduledAlarm("${kind}_$prayer", kind, prayer, at, AdhanSound.MAKKAH, false, null)

    private fun show(state: ReliabilityUiState) {
        compose.setContent {
            WaqtTheme(darkTheme = false) {
                DiagnosticsScreen(
                    state = state,
                    onBack = { backs++ },
                    onTest = { tests++ },
                    onCancelTest = { cancels++ },
                    onFix = { fixed += it },
                    onShare = { shares++ },
                    zone = dhaka,
                )
            }
        }
    }

    private fun state(
        status: DeviceStatus? = status(),
        booked: List<ScheduledAlarm> = emptyList(),
        last: AdhanLogEntry? = null,
    ) = ReliabilityUiState(status = status, booked = booked, lastOutcome = last, now = now)

    @Test
    fun showsTheTitle_andBackGoesBack() {
        show(state())
        compose.onNode(hasText("Diagnostics")).assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun FR_REL_04_withNoTest_offersToStartOne() {
        show(state())
        compose.onNodeWithText("Test the adhan").assertExists()
        compose.onNodeWithText("Test adhan in 1 minute").performClick()
        assertEquals(1, tests)
    }

    @Test
    fun FR_REL_04_withATestBooked_showsTheCountdownAndCancels() {
        show(state(booked = listOf(alarm(AlarmKind.TEST, null, now.plusSeconds(45)))))
        compose.onNodeWithText("Test adhan scheduled").assertExists()
        compose.onNodeWithText("0:45").assertExists()
        compose.onNodeWithText("Lock your phone now. Adhan should play in 45 seconds.").assertExists()
        compose.onNodeWithText("Test adhan in 1 minute").assertDoesNotExist()
        compose.onNodeWithText("Cancel test").performClick()
        assertEquals(1, cancels)
        assertEquals(0, tests)
    }

    @Test
    fun FR_REL_05_healthyStatusReadsAllowed() {
        show(state())
        compose.onNodeWithText("Status", ignoreCase = true).performScrollTo().assertExists()
        compose.onAllNodesWithText("Allowed").assertCountEquals(3)
        compose.onNodeWithText("No restrictions").performScrollTo().assertExists()
        compose.onNodeWithText("80%").performScrollTo().assertExists()
        compose.onNode(hasText("· Fix", substring = true)).assertDoesNotExist()
    }

    @Test
    fun FR_REL_05_blockedItemsOfferAFixThatReportsTheCheck() {
        show(state(status(notifications = false, exactAlarms = false, battery = false)))
        compose.onAllNodesWithText("Blocked · Fix").assertCountEquals(2)
        compose.onNodeWithText("Restricted · Fix").performScrollTo().performClick()
        compose.onAllNodesWithText("Blocked · Fix")[0].performScrollTo().performClick()
        compose.onAllNodesWithText("Blocked · Fix")[1].performScrollTo().performClick()
        assertEquals(
            listOf(ReliabilityCheck.BATTERY, ReliabilityCheck.NOTIFICATIONS, ReliabilityCheck.EXACT_ALARMS),
            fixed,
        )
    }

    @Test
    fun FR_REL_05_doNotDisturbAndVolumeAreShown() {
        show(state(status(dnd = true, volume = 35)))
        compose.onNodeWithText("On").performScrollTo().assertExists()
        compose.onNodeWithText("35%").performScrollTo().assertExists()
    }

    @Test
    fun withNothingBooked_saysSo() {
        show(state())
        compose.onNodeWithText("No alarms booked").performScrollTo().assertExists()
    }

    @Test
    fun bookedAlarmsShowKindPrayerSoundAndTime() {
        show(
            state(
                booked =
                    listOf(
                        alarm(AlarmKind.ADHAN, Prayer.ASR, Instant.parse("2026-12-03T15:30:00+06:00")),
                        alarm(AlarmKind.PRE_REMINDER, Prayer.MAGHRIB, Instant.parse("2026-12-03T17:00:00+06:00")),
                        alarm(AlarmKind.SNOOZE, Prayer.DHUHR, Instant.parse("2026-12-03T12:05:00+06:00")),
                    ),
            ),
        )
        compose.onNodeWithText("Asr adhan").performScrollTo().assertExists()
        compose.onNode(hasText("3:30", substring = true)).performScrollTo().assertExists()
        compose.onNodeWithText("Maghrib heads-up").performScrollTo().assertExists()
        compose.onNodeWithText("Dhuhr (snoozed)").performScrollTo().assertExists()
        compose.onNodeWithText("No alarms booked").assertDoesNotExist()
    }

    @Test
    fun theTestAlarmIsNotListedAsABookedPrayer() {
        show(state(booked = listOf(alarm(AlarmKind.TEST, null, now.plusSeconds(30)))))
        compose.onNodeWithText("No alarms booked").performScrollTo().assertExists()
    }

    @Test
    fun FR_REL_04_lastAdhanShowsItsOutcome() {
        val last = AdhanLogEntry("a", AlarmKind.ADHAN, Prayer.FAJR, now.minusSeconds(3600), AdhanOutcome.MISSED, now)
        show(state(last = last))
        compose.onNodeWithText("Last adhan · Fajr").performScrollTo().assertExists()
        compose.onNodeWithText("Missed: the phone didn't let it run").performScrollTo().assertExists()
    }

    @Test
    fun aLastTestAdhanIsNamedTest() {
        val last = AdhanLogEntry("t", AlarmKind.TEST, null, now.minusSeconds(60), AdhanOutcome.PLAYED_FULLY, now)
        show(state(last = last))
        compose.onNodeWithText("Last adhan · Test").performScrollTo().assertExists()
        compose.onNodeWithText("Played fully").performScrollTo().assertExists()
    }

    @Test
    fun FR_REL_06_shareReportReportsTheTap() {
        show(state())
        compose.onNodeWithText("Share report with support").performScrollTo().performClick()
        assertEquals(1, shares)
    }
}
