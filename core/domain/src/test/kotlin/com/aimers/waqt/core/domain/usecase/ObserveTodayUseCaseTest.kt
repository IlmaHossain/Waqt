// Tests the live Home state: no location → null, countdown ticking every second on
// virtual time, the current prayer changing at a start time, Jumu'ah on Fridays, the
// local-midnight rollover, custom reminder info (FR-HOME-01…05), and Ramadan Sehri/Iftar at
// both edges of the month (FR-HOME-08).

package com.aimers.waqt.core.domain.usecase

import app.cash.turbine.test
import com.aimers.waqt.core.domain.DHAKA
import com.aimers.waqt.core.domain.FakeAppPreferencesRepository
import com.aimers.waqt.core.domain.FakeCalculationSettingsRepository
import com.aimers.waqt.core.domain.FakeLocationRepository
import com.aimers.waqt.core.domain.FakeReminderRuleRepository
import com.aimers.waqt.core.domain.KARACHI_HANAFI
import com.aimers.waqt.core.domain.VirtualClock
import com.aimers.waqt.core.domain.calculation.AdhanPrayerTimeCalculator
import com.aimers.waqt.core.domain.dhakaInstant
import com.aimers.waqt.core.domain.getPrayerTimesForDate
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.HijriDate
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
            // Plain Umm al-Qura dates (explicit 0), so Ramadan starts match HijrahDate.
            appPreferencesRepository = FakeAppPreferencesRepository(AppPreferences(hijriOffsetUserSet = true)),
            reminderRuleRepository = reminders,
            getPrayerTimesForDate = getPrayerTimes,
            getHijriDate = GetHijriDateUseCase(getPrayerTimes),
            resolveReminderTime = ResolveReminderTimeUseCase(),
            getPrayerVirtues = GetPrayerVirtuesUseCase(AdhanPrayerTimeCalculator()),
            clock = VirtualClock(start, testScheduler),
        )
    }

    @Test
    fun `emits null when no location is set`() =
        runTest {
            locations.currentLocation.value = null
            useCase(dhakaInstant("2026-12-03", "13:00"))().test {
                assertNull(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-HOME-01 countdown ticks every second`() =
        runTest {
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
    fun `current prayer changes when the next one starts`() =
        runTest {
            val asrStart = getPrayerTimesForDate()(LocalDate.of(2026, 12, 3), DHAKA, KARACHI_HANAFI)[Prayer.ASR].start
            useCase(asrStart.minusSeconds(1))().test {
                assertEquals(Prayer.DHUHR, awaitItem()!!.moment.current?.prayer)
                assertEquals(Prayer.ASR, awaitItem()!!.moment.current?.prayer)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `rolls over to the new day at local midnight`() =
        runTest {
            useCase(dhakaInstant("2026-12-03", "23:59:59"))().test {
                assertEquals(LocalDate.of(2026, 12, 3), awaitItem()!!.times.date)
                assertEquals(LocalDate.of(2026, 12, 4), awaitItem()!!.times.date)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-HOME-05 Friday is Jumu'ah, Thursday is not`() =
        runTest {
            useCase(dhakaInstant("2026-12-03", "23:59:59"))().test {
                assertFalse(awaitItem()!!.isJumuah) // Thursday 3 Dec
                assertTrue(awaitItem()!!.isJumuah) // Friday 4 Dec
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `FR-HOME-04 custom reminder is resolved and flagged, disabled prayer has none`() =
        runTest {
            reminders.save(
                ReminderRule(Prayer.ASR, true, ReminderTrigger.ExactTime(LocalTime.of(16, 30)), AdhanSound.MAKKAH),
            )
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
    fun `ticks land on whole seconds`() =
        runTest {
            useCase(dhakaInstant("2026-12-03", "13:00").plus(Duration.ofMillis(400)))().test {
                awaitItem()
                assertEquals(0, awaitItem()!!.now.toEpochMilli() % 1000)
                cancelAndIgnoreRemainingEvents()
            }
        }
}

/** FR-HOME-08: Sehri/Iftar follow the Maghrib-aware Hijri date at both ends of Ramadan. */
class RamadanTimesTest {
    private val times = getPrayerTimesForDate()

    private fun TestScope.state(at: Instant) =
        ObserveTodayUseCase(
            locationRepository = FakeLocationRepository(DHAKA),
            calculationSettingsRepository = FakeCalculationSettingsRepository(),
            // Plain Umm al-Qura dates (explicit 0), so Ramadan starts match HijrahDate.
            appPreferencesRepository = FakeAppPreferencesRepository(AppPreferences(hijriOffsetUserSet = true)),
            reminderRuleRepository = FakeReminderRuleRepository(),
            getPrayerTimesForDate = times,
            getHijriDate = GetHijriDateUseCase(times),
            resolveReminderTime = ResolveReminderTimeUseCase(),
            getPrayerVirtues = GetPrayerVirtuesUseCase(AdhanPrayerTimeCalculator()),
            clock = VirtualClock(at, testScheduler),
        )()

    /** First Gregorian date whose (civil) Hijri date is [month]/[day] in 1448. */
    private fun dateOf(
        month: Int,
        day: Int,
    ): LocalDate =
        generateSequence(LocalDate.of(2027, 1, 1)) { it.plusDays(1) }.first {
            hijriFor(it, 0) ==
                HijriDate(1448, month, day)
        }

    @Test
    fun `the evening before 1 Ramadan shows tomorrow's Sehri and Iftar`() =
        runTest {
            val eve = dateOf(9, 1).minusDays(1)
            val maghrib = times(eve, DHAKA, KARACHI_HANAFI)[Prayer.MAGHRIB].start
            val next = times(eve.plusDays(1), DHAKA, KARACHI_HANAFI)

            state(maghrib.plusSeconds(60)).test {
                val ramadan = awaitItem()!!.ramadan!!
                assertEquals(next[Prayer.FAJR].start, ramadan.sehriEnds)
                assertEquals(next[Prayer.MAGHRIB].start, ramadan.iftar)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `an hour before Maghrib on the eve there is no Ramadan yet`() =
        runTest {
            val eve = dateOf(9, 1).minusDays(1)
            val maghrib = times(eve, DHAKA, KARACHI_HANAFI)[Prayer.MAGHRIB].start
            state(maghrib.minusSeconds(3600)).test {
                assertNull(awaitItem()!!.ramadan)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `after Maghrib on the day before Eid it switches off`() =
        runTest {
            val eid = dateOf(10, 1)
            val maghrib = times(eid.minusDays(1), DHAKA, KARACHI_HANAFI)[Prayer.MAGHRIB].start
            state(maghrib.minusSeconds(60)).test {
                assertTrue(awaitItem()!!.ramadan != null)
                cancelAndIgnoreRemainingEvents()
            }
            state(maghrib.plusSeconds(60)).test {
                assertNull(awaitItem()!!.ramadan)
                cancelAndIgnoreRemainingEvents()
            }
        }
}
