// Robolectric tests of the AlarmManager scheduler (PLAN "Testing strategy" → Alarm): exact
// alarm-clock bookings when allowed, inexact fallback when exact alarms are denied
// (FR-ADH-16), replacing bookings cancels the old ones, and one-off snooze/test alarms.

package com.aimers.waqt.core.alarm

import android.app.AlarmManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.aimers.waqt.core.alarm.AlarmIntents.alarmOrNull
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAlarmManager
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
class AndroidAlarmSchedulerTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val scheduler = AndroidAlarmScheduler(context)
    private val base = Instant.parse("2026-12-03T09:36:00Z")

    private fun alarm(
        prayer: Prayer,
        minutes: Long,
        kind: AlarmKind = AlarmKind.ADHAN,
    ) = base.plusSeconds(minutes * 60).let {
        ScheduledAlarm(
            ScheduledAlarm.idFor(kind, prayer, it),
            kind,
            prayer,
            it,
            AdhanSound.MAKKAH,
            prayer == Prayer.FAJR,
            null,
        )
    }

    @After
    fun reset() = ShadowAlarmManager.setCanScheduleExactAlarms(true)

    @Test
    fun bookingTwoAlarmsUsesAlarmClocksWithTheAlarmInTheIntent() {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        scheduler.replaceUpcoming(listOf(alarm(Prayer.ASR, 0), alarm(Prayer.MAGHRIB, 97)))

        val booked = shadowOf(alarmManager).scheduledAlarms.sortedBy { it.triggerAtMs }
        assertEquals(2, booked.size)
        assertTrue(booked.all { it.alarmClockInfo != null })
        assertEquals(base.toEpochMilli(), booked[0].triggerAtMs)
        val fired = shadowOf(booked[0].operation).savedIntent.alarmOrNull()
        assertEquals(Prayer.ASR, fired?.prayer)
    }

    @Test
    fun FR_ADH_16_withoutExactAlarmsItStillBooksInexactly() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        scheduler.replaceUpcoming(listOf(alarm(Prayer.ASR, 0)))

        val booked = shadowOf(alarmManager).scheduledAlarms.single()
        assertNull(booked.alarmClockInfo)
        assertTrue(booked.isAllowWhileIdle)
        assertEquals(base.toEpochMilli(), booked.triggerAtMs)
    }

    @Test
    fun replacingWithFewerAlarmsCancelsTheOldSlot() {
        scheduler.replaceUpcoming(listOf(alarm(Prayer.ASR, 0), alarm(Prayer.MAGHRIB, 97)))
        scheduler.replaceUpcoming(listOf(alarm(Prayer.MAGHRIB, 97)))

        val booked = shadowOf(alarmManager).scheduledAlarms
        assertEquals(1, booked.size)
        assertEquals(Prayer.MAGHRIB, shadowOf(booked.single().operation).savedIntent.alarmOrNull()?.prayer)

        scheduler.replaceUpcoming(emptyList())
        assertTrue(shadowOf(alarmManager).scheduledAlarms.isEmpty())
    }

    @Test
    fun snoozeAndTestAreSeparateFromPrayerSlots() {
        scheduler.replaceUpcoming(listOf(alarm(Prayer.ASR, 0)))
        scheduler.scheduleOneOff(alarm(Prayer.ASR, 5, AlarmKind.SNOOZE))
        scheduler.scheduleOneOff(alarm(Prayer.ASR, 1, AlarmKind.TEST))
        assertEquals(3, shadowOf(alarmManager).scheduledAlarms.size)

        scheduler.cancelOneOff(AlarmKind.TEST)
        val kinds =
            shadowOf(
                alarmManager,
            ).scheduledAlarms.map { shadowOf(it.operation).savedIntent.alarmOrNull()?.kind }
        assertEquals(setOf(AlarmKind.ADHAN, AlarmKind.SNOOZE), kinds.toSet())
        assertNotNull(kinds)
    }
}
