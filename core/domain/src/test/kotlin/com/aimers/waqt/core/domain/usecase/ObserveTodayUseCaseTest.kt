// Tests the live Home state: no location → null, countdown ticking every second on
// virtual time, the current prayer changing at a start time, Jumu'ah on Fridays, the
// local-midnight rollover, and custom reminder info (FR-HOME-01…05).

package com.aimers.waqt.core.domain.usecase

import app.cash.turbine.test
import com.aimers.waqt.core.domain.DHAKA
import com.aimers.waqt.core.domain.FakeAppPreferencesRepository
import com.aimers.waqt.core.domain.FakeCalculationSettingsRepository
import com.aimers.waqt.core.domain.FakeLocationRepository
import com.aimers.waqt.core.domain.FakeReminderRuleRepository
import com.aimers.waqt.core.domain.VirtualClock
import com.aimers.waqt.core.domain.dhakaInstant
import com.aimers.waqt.core.domain.getPrayerTimesForDate
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.model.ReminderTrigger
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class ObserveTodayUseCaseTest {

    private val locations = FakeLocationRepository(DHAKA)
    private val reminders = FakeReminderRuleRepository()

    private fun TestScope.useCase(start: Instant): ObserveTodayUseCase {
        val getPrayerTimes = getPrayerTimesForDate()
        return ObserveTodayUseCase(
            locationRepository = locations,
            calculationSettingsRepository = FakeCalculationSettingsRepository(),
            appPreferencesRepository = FakeAppPreferencesRepository(),
            reminderRuleRepository = reminders,
            getPrayerTimesForDate = getPrayerTimes,
            getHijriDate = GetHijriDateUseCase(getPrayerTimes),
            resolveReminderTime = ResolveReminderTimeUseCase(),
            clock = VirtualClock(start, testScheduler),
        )
    }

    @Test
    fun `emits null when no location is set`() = runTest {
        locations.currentLocation.value = null
        useCase(dhakaInstant("2026-12-03", "13:00"))().test {
            assertNull(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `FR-HOME-01 countdown ticks every second`() = runTest {
        useCase(dhakaInstant("2026-12-03", "13:00"))().test {
            val first = awaitItem()!!
            val second = awaitItem()!!
            assertEquals(Prayer.DHUHR, first.moment.current?.prayer)
            assertEquals(Prayer.ASR, first.moment.next.prayer)
            assertEquals(first.moment.timeUntilNext.minusSeconds(1), second.moment.timeUntilNext)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `current prayer changes when the next one starts`() = runTest {
        val asrStart = getPrayerTimesForDate()(LocalDate.of(2026, 12, 3), DHAKA, com.aimers.waqt.core.domain.KARACHI_HANAFI)[Prayer.ASR].start
        useCase(asrStart.minusSeconds(1))().test {
            assertEquals(Prayer.DHUHR, awaitItem()!!.moment.current?.prayer)
            assertEquals(Prayer.ASR, awaitItem()!!.moment.current?.prayer)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `rolls over to the new day at local midnight`() = runTest {
        useCase(dhakaInstant("2026-12-03", "23:59:59"))().test {
            assertEquals(LocalDate.of(2026, 12, 3), awaitItem()!!.times.date)
            assertEquals(LocalDate.of(2026, 12, 4), awaitItem()!!.times.date)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `FR-HOME-05 Friday is Jumu'ah, Thursday is not`() = runTest {
        useCase(dhakaInstant("2026-12-03", "23:59:59"))().test {
            assertFalse(awaitItem()!!.isJumuah) // Thursday 3 Dec
            assertTrue(awaitItem()!!.isJumuah) // Friday 4 Dec
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `FR-HOME-04 custom reminder is resolved and flagged, disabled prayer has none`() = runTest {
        reminders.save(ReminderRule(Prayer.ASR, true, ReminderTrigger.ExactTime(LocalTime.of(16, 30)), AdhanSound.MAKKAH))
        reminders.setEnabled(Prayer.ISHA, false)

        useCase(dhakaInstant("2026-12-03", "13:00"))().test {
            val state = awaitItem()!!
            val asr = state.reminders.getValue(Prayer.ASR)
            assertTrue(asr.isCustom)
            assertEquals(dhakaInstant("2026-12-03", "16:30"), asr.resolved?.triggerAt)
            assertFalse(state.reminders.getValue(Prayer.DHUHR).isCustom)
            assertNull(state.reminders.getValue(Prayer.ISHA).resolved)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `ticks land on whole seconds`() = runTest {
        useCase(dhakaInstant("2026-12-03", "13:00").plus(Duration.ofMillis(400)))().test {
            awaitItem()
            assertEquals(0, awaitItem()!!.now.toEpochMilli() % 1000)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
