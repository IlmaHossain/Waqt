// ReliabilityViewModel with in-memory ports: the checklist and device status read on refresh
// (FR-REL-01), autostart confirmation (FR-REL-01), booked alarms and last outcome for
// diagnostics (FR-REL-05) and the one-minute test adhan with its countdown (FR-REL-04).

package com.aimers.waqt.feature.settings.reliability

import app.cash.turbine.test
import com.aimers.waqt.core.domain.model.AdhanLogEntry
import com.aimers.waqt.core.domain.model.AdhanOutcome
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.DeviceStatus
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReliabilityCheck
import com.aimers.waqt.core.domain.model.RingerMode
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import com.aimers.waqt.core.domain.repository.AdhanLogRepository
import com.aimers.waqt.core.domain.repository.AlarmScheduler
import com.aimers.waqt.core.domain.repository.AppPreferencesRepository
import com.aimers.waqt.core.domain.repository.DeviceStatusProvider
import com.aimers.waqt.core.domain.repository.ScheduledAlarmRepository
import com.aimers.waqt.core.domain.usecase.ConfirmAutostartUseCase
import com.aimers.waqt.core.domain.usecase.GetDeviceStatusUseCase
import com.aimers.waqt.core.domain.usecase.GetReliabilityChecklistUseCase
import com.aimers.waqt.core.domain.usecase.ObserveClockUseCase
import com.aimers.waqt.core.domain.usecase.ObserveScheduledAlarmsUseCase
import com.aimers.waqt.core.domain.usecase.TestAdhanUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class ReliabilityViewModelTest {
    private val start = Instant.parse("2026-12-03T10:00:00+06:00")
    private var now = start
    private var status = deviceStatus()
    private val preferences = MutableStateFlow(AppPreferences())
    private val booked = MutableStateFlow(emptyList<ScheduledAlarm>())
    private val lastOutcome = MutableStateFlow<AdhanLogEntry?>(null)
    private val oneOffs = mutableListOf<ScheduledAlarm>()
    private val cancelled = mutableListOf<AlarmKind>()

    @BeforeEach fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun tearDown() = Dispatchers.resetMain()

    private fun deviceStatus(
        notifications: Boolean = true,
        exactAlarms: Boolean = true,
        autostart: Boolean = false,
    ) = DeviceStatus(
        notificationsAllowed = notifications,
        exactAlarmsAllowed = exactAlarms,
        fullScreenAllowed = true,
        batteryUnrestricted = true,
        dndActive = false,
        ringerMode = RingerMode.NORMAL,
        alarmVolumePercent = 80,
        manufacturer = if (autostart) "xiaomi" else "google",
        hasAutostartSetting = autostart,
    )

    private val clock =
        object : Clock() {
            override fun instant() = now

            override fun getZone(): ZoneId = ZoneOffset.UTC

            override fun withZone(zone: ZoneId?): Clock = this
        }

    private fun viewModel(): ReliabilityViewModel {
        val statusProvider =
            object : DeviceStatusProvider {
                override fun current() = status
            }
        val preferencesRepository =
            object : AppPreferencesRepository {
                override val preferences = this@ReliabilityViewModelTest.preferences

                override suspend fun update(transform: (AppPreferences) -> AppPreferences) {
                    preferences.value = transform(preferences.value)
                }
            }
        val alarmRepository =
            object : ScheduledAlarmRepository {
                override val booked = this@ReliabilityViewModelTest.booked

                override suspend fun current() = booked.value

                override suspend fun replace(
                    kinds: Set<AlarmKind>,
                    alarms: List<ScheduledAlarm>,
                ) {
                    booked.value = booked.value.filterNot { it.kind in kinds } + alarms
                }

                override suspend fun remove(id: String) {
                    booked.value = booked.value.filterNot { it.id == id }
                }
            }
        val scheduler =
            object : AlarmScheduler {
                override fun replaceUpcoming(alarms: List<ScheduledAlarm>) = Unit

                override fun scheduleOneOff(alarm: ScheduledAlarm) {
                    oneOffs += alarm
                }

                override fun cancelOneOff(kind: AlarmKind) {
                    cancelled += kind
                }

                override fun canScheduleExact() = true
            }
        val log =
            object : AdhanLogRepository {
                override val latest = lastOutcome

                override suspend fun record(entry: AdhanLogEntry) = Unit

                override suspend fun hasOutcome(alarmId: String) = false

                override suspend fun pruneBefore(instant: Instant) = Unit
            }
        return ReliabilityViewModel(
            GetReliabilityChecklistUseCase(statusProvider, preferencesRepository),
            GetDeviceStatusUseCase(statusProvider),
            ConfirmAutostartUseCase(preferencesRepository),
            TestAdhanUseCase(scheduler, alarmRepository, clock),
            ObserveScheduledAlarmsUseCase(alarmRepository, log),
            ObserveClockUseCase(clock),
        )
    }

    private fun alarm(
        kind: AlarmKind,
        prayer: Prayer?,
        at: Instant,
    ) = ScheduledAlarm(ScheduledAlarm.idFor(kind, prayer, at), kind, prayer, at, AdhanSound.MAKKAH, false, null)

    @Test
    fun `nothing is read until refresh`() =
        runTest {
            viewModel().uiState.test {
                val state = expectMostRecentItem()
                assertEquals(emptyList<Any>(), state.checklist)
                assertNull(state.status)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-REL-01 refresh reads the checklist and the device status`() =
        runTest {
            status = deviceStatus(notifications = false)
            val viewModel = viewModel()
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.refresh()
                val state = expectMostRecentItem()
                assertEquals(status, state.status)
                assertEquals(4, state.checklist.size)
                assertEquals(3, state.passed)
                assertFalse(state.checklist.first { it.check == ReliabilityCheck.NOTIFICATIONS }.passed)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-REL-01 opening the autostart screen marks it done`() =
        runTest {
            status = deviceStatus(autostart = true)
            val viewModel = viewModel()
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.refresh()
                val before = expectMostRecentItem()
                assertFalse(before.checklist.first { it.check == ReliabilityCheck.AUTOSTART }.passed)

                viewModel.onAutostartOpened()
                val after = expectMostRecentItem()
                assertTrue(preferences.value.autostartConfirmed)
                assertTrue(after.checklist.first { it.check == ReliabilityCheck.AUTOSTART }.passed)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-REL-05 diagnostics show the booked prayer alarms and the last outcome`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                expectMostRecentItem()
                val asr = alarm(AlarmKind.ADHAN, Prayer.ASR, start.plusSeconds(3600))
                val heads = alarm(AlarmKind.PRE_REMINDER, Prayer.ASR, start.plusSeconds(3000))
                booked.value = listOf(asr, heads)
                val entry =
                    AdhanLogEntry("x", AlarmKind.ADHAN, Prayer.DHUHR, start, AdhanOutcome.entries.first(), start)
                lastOutcome.value = entry
                val state = expectMostRecentItem()
                assertEquals(listOf(asr, heads), state.prayerAlarms)
                assertEquals(entry, state.lastOutcome)
                assertNull(state.testAlarm)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-REL-04 the test adhan is booked one minute ahead and counts down`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.scheduleTest()
                val state = expectMostRecentItem()
                val test = state.testAlarm!!
                assertEquals(start.plus(TestAdhanUseCase.DELAY), test.triggerAt)
                assertEquals(AdhanSound.MAKKAH, test.sound)
                assertEquals(listOf(test), oneOffs)
                assertEquals(emptyList<ScheduledAlarm>(), state.prayerAlarms)
                assertEquals(Duration.ofSeconds(60), state.testRemaining)

                now = start.plusSeconds(45)
                advanceTimeBy(1_100)
                assertEquals(Duration.ofSeconds(15), expectMostRecentItem().testRemaining)

                now = start.plusSeconds(61)
                advanceTimeBy(1_100)
                assertNull(expectMostRecentItem().testRemaining)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-REL-04 cancelling the test removes the booking`() =
        runTest {
            val viewModel = viewModel()
            viewModel.uiState.test {
                expectMostRecentItem()
                viewModel.scheduleTest()
                assertNotNull(expectMostRecentItem().testAlarm)
                viewModel.cancelTest()
                val state = expectMostRecentItem()
                assertNull(state.testAlarm)
                assertNull(state.testRemaining)
                assertEquals(listOf(AlarmKind.TEST), cancelled)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
