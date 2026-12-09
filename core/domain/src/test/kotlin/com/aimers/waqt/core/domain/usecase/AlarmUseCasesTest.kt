// Tests the alarm-engine use cases: booking only after setup (FR-ADH-14, AT-11), missed-adhan
// detection (FR-REL-05), snooze in 5 minutes (FR-ADH-09), test adhan in 60 s (FR-REL-04),
// the per-prayer silent override (FR-ADH-17) and the reliability checklist (FR-REL-01).

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.DHAKA
import com.aimers.waqt.core.domain.FakeAdhanLogRepository
import com.aimers.waqt.core.domain.FakeAlarmScheduler
import com.aimers.waqt.core.domain.FakeAppPreferencesRepository
import com.aimers.waqt.core.domain.FakeCalculationSettingsRepository
import com.aimers.waqt.core.domain.FakeDeviceStatusProvider
import com.aimers.waqt.core.domain.FakeLocationRepository
import com.aimers.waqt.core.domain.FakeReminderRuleRepository
import com.aimers.waqt.core.domain.FakeScheduledAlarmRepository
import com.aimers.waqt.core.domain.allowedStatus
import com.aimers.waqt.core.domain.dhakaInstant
import com.aimers.waqt.core.domain.getPrayerTimesForDate
import com.aimers.waqt.core.domain.model.AdhanOutcome
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.PlaybackMode
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReliabilityCheck
import com.aimers.waqt.core.domain.model.RingerMode
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

class AlarmUseCasesTest {
    private val now = dhakaInstant("2026-12-03", "13:00")
    private val clock = Clock.fixed(now, ZoneOffset.UTC)
    private val scheduler = FakeAlarmScheduler()
    private val booked = FakeScheduledAlarmRepository()
    private val log = FakeAdhanLogRepository()
    private val prefs = FakeAppPreferencesRepository(AppPreferences(onboardingDone = true))
    private val locations = FakeLocationRepository(DHAKA)

    private fun scheduleAll() =
        ScheduleAllRemindersUseCase(
            locationRepository = locations,
            calculationSettingsRepository = FakeCalculationSettingsRepository(),
            appPreferencesRepository = prefs,
            reminderRuleRepository = FakeReminderRuleRepository(),
            computeUpcomingAlarms = ComputeUpcomingAlarmsUseCase(getPrayerTimesForDate(), ResolveReminderTimeUseCase()),
            alarmScheduler = scheduler,
            scheduledAlarmRepository = booked,
            adhanLogRepository = log,
            clock = clock,
        )

    private fun alarm(
        kind: AlarmKind,
        at: Instant,
        prayer: Prayer? = Prayer.DHUHR,
    ) = ScheduledAlarm(ScheduledAlarm.idFor(kind, prayer, at), kind, prayer, at, AdhanSound.MAKKAH, false, null)

    @Test
    fun `AT-11 after setup the next two adhans are booked and recorded`() =
        runTest {
            val result = scheduleAll()()

            assertEquals(listOf(Prayer.ASR, Prayer.MAGHRIB), scheduler.upcoming.map { it.prayer })
            assertEquals(result, booked.current())
        }

    @Test
    fun `nothing is booked before onboarding is finished or without a location`() =
        runTest {
            prefs.preferences.value = AppPreferences(onboardingDone = false)
            scheduleAll()()
            assertEquals(emptyList<ScheduledAlarm>(), scheduler.upcoming)

            prefs.preferences.value = AppPreferences(onboardingDone = true)
            locations.currentLocation.value = null
            scheduleAll()()
            assertEquals(emptyList<ScheduledAlarm>(), scheduler.upcoming)
        }

    @Test
    fun `FR-REL-05 a booked alarm long past with no outcome is logged as missed`() =
        runTest {
            val old = alarm(AlarmKind.ADHAN, now.minus(Duration.ofHours(1)))
            val delivered = alarm(AlarmKind.ADHAN, now.minus(Duration.ofHours(2)), Prayer.FAJR)
            booked.replace(setOf(AlarmKind.ADHAN), listOf(old, delivered))
            log.record(
                com.aimers.waqt.core.domain.model.AdhanLogEntry(
                    delivered.id,
                    delivered.kind,
                    delivered.prayer,
                    delivered.triggerAt,
                    AdhanOutcome.STOPPED,
                    now,
                ),
            )

            scheduleAll()()

            val missed = log.entries.value.filter { it.outcome == AdhanOutcome.MISSED }
            assertEquals(listOf(old.id), missed.map { it.alarmId })
        }

    @Test
    fun `the alarm being delivered is not called missed`() =
        runTest {
            val firing = alarm(AlarmKind.ADHAN, now.minus(Duration.ofMinutes(30)))
            booked.replace(setOf(AlarmKind.ADHAN), listOf(firing))

            scheduleAll()(firingAlarmId = firing.id)

            assertTrue(log.entries.value.none { it.outcome == AdhanOutcome.MISSED })
        }

    @Test
    fun `concurrent calls end with one consistent booking`() =
        runTest {
            val useCase = scheduleAll()
            (1..5).map { async { useCase() } }.awaitAll()
            assertEquals(2, scheduler.upcoming.size)
            assertEquals(5, scheduler.replaceCalls)
            assertEquals(scheduler.upcoming, booked.current())
        }

    @Test
    fun `FR-ADH-09 snooze books the same adhan 5 minutes from now`() =
        runTest {
            val firing = alarm(AlarmKind.ADHAN, now, Prayer.ASR)
            val snooze = SnoozeAdhanUseCase(scheduler, booked, clock)(firing)

            assertEquals(now.plus(Duration.ofMinutes(5)), snooze.triggerAt)
            assertEquals(AlarmKind.SNOOZE, snooze.kind)
            assertEquals(Prayer.ASR, snooze.prayer)
            assertEquals(snooze, scheduler.oneOffs[AlarmKind.SNOOZE])
        }

    @Test
    fun `FR-REL-04 AT-10 test adhan is booked 60 seconds from now and can be cancelled`() =
        runTest {
            val useCase = TestAdhanUseCase(scheduler, booked, clock)
            val test = useCase.schedule()

            assertEquals(now.plusSeconds(60), test.triggerAt)
            assertEquals(test, scheduler.oneOffs[AlarmKind.TEST])
            useCase.cancel()
            assertTrue(AlarmKind.TEST !in scheduler.oneOffs)
            assertTrue(booked.current().none { it.kind == AlarmKind.TEST })
        }

    @Test
    fun `FR-ADH-17 the prayer's override beats the global silent setting`() =
        runTest {
            val device = FakeDeviceStatusProvider(allowedStatus(ringerMode = RingerMode.VIBRATE))
            val decide = DecidePlaybackUseCase(device, prefs) // global playOnSilent = true

            assertEquals(PlaybackMode.AUDIO, decide(alarm(AlarmKind.ADHAN, now)))
            assertEquals(PlaybackMode.VIBRATE, decide(alarm(AlarmKind.ADHAN, now).copy(playOnSilent = false)))
        }

    @Test
    fun `FR-ADH-16 with notifications blocked the adhan stays silent`() =
        runTest {
            val device = FakeDeviceStatusProvider(allowedStatus().copy(notificationsAllowed = false))
            assertEquals(PlaybackMode.SILENT, DecidePlaybackUseCase(device, prefs)(alarm(AlarmKind.ADHAN, now)))
        }

    @Test
    fun `FR-REL-01 autostart is listed only where the phone has such a setting`() {
        val pixel =
            GetReliabilityChecklistUseCase.checklist(
                allowedStatus(autostart = false),
                autostartConfirmed = false,
            )
        val xiaomi =
            GetReliabilityChecklistUseCase.checklist(
                allowedStatus(autostart = true),
                autostartConfirmed = false,
            )

        assertEquals(4, pixel.size)
        assertTrue(pixel.all { it.passed })
        assertEquals(ReliabilityCheck.AUTOSTART, xiaomi.last().check)
        assertEquals(false, xiaomi.last().passed)
    }
}
