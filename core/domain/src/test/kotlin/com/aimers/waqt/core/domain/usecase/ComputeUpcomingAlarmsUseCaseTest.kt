// Tests which alarms get booked next (CLAUDE.md "Scheduling", FR-ADH-02/04/05/14): defaults,
// disabled prayers, heads-ups, Isha after midnight, never re-booking the firing alarm,
// clamping, and a London DST night computed in the location's zone (FR-PT-07).

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.DHAKA
import com.aimers.waqt.core.domain.KARACHI_HANAFI
import com.aimers.waqt.core.domain.dhakaInstant
import com.aimers.waqt.core.domain.getPrayerTimesForDate
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.CalculationMethod
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.DefaultReminderRules
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.Madhab
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.model.ReminderTrigger
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ComputeUpcomingAlarmsUseCaseTest {
    private val times = getPrayerTimesForDate()
    private val compute = ComputeUpcomingAlarmsUseCase(times, ResolveReminderTimeUseCase())
    private val dec3 = times(LocalDate.of(2026, 12, 3), DHAKA, KARACHI_HANAFI)
    private val dec4 = times(LocalDate.of(2026, 12, 4), DHAKA, KARACHI_HANAFI)
    private val defaults = DefaultReminderRules.all

    private fun List<ReminderRule>.with(rule: ReminderRule) = map { if (it.prayer == rule.prayer) rule else it }

    @Test
    fun `FR-ADH-14 defaults at 1 PM book Asr then Maghrib adhans`() {
        val result = compute(dhakaInstant("2026-12-03", "13:00"), DHAKA, KARACHI_HANAFI, defaults)

        assertEquals(listOf(Prayer.ASR, Prayer.MAGHRIB), result.map { it.prayer })
        assertEquals(listOf(dec3[Prayer.ASR].start, dec3[Prayer.MAGHRIB].start), result.map { it.triggerAt })
        assertTrue(result.all { it.kind == AlarmKind.ADHAN && it.sound == AdhanSound.MAKKAH })
    }

    @Test
    fun `FR-ADH-15 a disabled prayer is skipped`() {
        val rules = defaults.with(DefaultReminderRules.forPrayer(Prayer.ASR).copy(enabled = false))
        val result = compute(dhakaInstant("2026-12-03", "13:00"), DHAKA, KARACHI_HANAFI, rules)
        assertEquals(listOf(Prayer.MAGHRIB, Prayer.ISHA), result.map { it.prayer })
    }

    @Test
    fun `FR-ADH-14 Sunrise is silent by default, but books when turned on`() {
        val morning = dhakaInstant("2026-12-03", "05:30")
        assertEquals(
            listOf(Prayer.DHUHR, Prayer.ASR),
            compute(morning, DHAKA, KARACHI_HANAFI, defaults).map { it.prayer },
        )

        val withSunrise = defaults.with(DefaultReminderRules.forPrayer(Prayer.SUNRISE).copy(enabled = true))
        assertEquals(Prayer.SUNRISE, compute(morning, DHAKA, KARACHI_HANAFI, withSunrise).first().prayer)
    }

    @Test
    fun `FR-ADH-05 heads-up comes N minutes before the prayer, ahead of its adhan`() {
        val rules = defaults.with(DefaultReminderRules.forPrayer(Prayer.ASR).copy(preReminderMinutes = 10))
        val result = compute(dhakaInstant("2026-12-03", "13:00"), DHAKA, KARACHI_HANAFI, rules)

        assertEquals(AlarmKind.PRE_REMINDER, result[0].kind)
        assertEquals(dec3[Prayer.ASR].start.minus(Duration.ofMinutes(10)), result[0].triggerAt)
        assertEquals(AlarmKind.ADHAN, result[1].kind)
        assertEquals(Prayer.ASR, result[1].prayer)
    }

    @Test
    fun `a heads-up already past is dropped`() {
        val rules = defaults.with(DefaultReminderRules.forPrayer(Prayer.ASR).copy(preReminderMinutes = 10))
        val result = compute(dec3[Prayer.ASR].start.minus(Duration.ofMinutes(5)), DHAKA, KARACHI_HANAFI, rules)
        assertEquals(AlarmKind.ADHAN, result[0].kind)
        assertEquals(Prayer.ASR, result[0].prayer)
    }

    @Test
    fun `FR-ADH-07 after Isha the next alarm is tomorrow's Fajr in its Fajr version`() {
        val result = compute(dhakaInstant("2026-12-03", "22:00"), DHAKA, KARACHI_HANAFI, defaults)

        assertEquals(dec4[Prayer.FAJR].start, result[0].triggerAt)
        assertTrue(result[0].fajrVersion)
        assertEquals(Prayer.DHUHR, result[1].prayer)
        assertFalse(result[1].fajrVersion)
    }

    @Test
    fun `an Isha reminder after midnight comes from yesterday's still-open window`() {
        val rules =
            defaults.with(
                DefaultReminderRules
                    .forPrayer(
                        Prayer.ISHA,
                    ).copy(trigger = ReminderTrigger.ExactTime(LocalTime.of(2, 0))),
            )
        val result = compute(dhakaInstant("2026-12-04", "01:00"), DHAKA, KARACHI_HANAFI, rules)

        assertEquals(Prayer.ISHA, result[0].prayer)
        assertEquals(dhakaInstant("2026-12-04", "02:00"), result[0].triggerAt)
    }

    @Test
    fun `the alarm firing right now is never booked again`() {
        val asr = dec3[Prayer.ASR].start
        val firing = compute(asr.minusSeconds(1), DHAKA, KARACHI_HANAFI, defaults).first()

        val result = compute(asr.minusMillis(500), DHAKA, KARACHI_HANAFI, defaults, exclude = setOf(firing.id))

        assertEquals(Prayer.MAGHRIB, result.first().prayer)
    }

    @Test
    fun `FR-ADH-04 an exact time past the window is clamped and flagged`() {
        val rules =
            defaults.with(
                DefaultReminderRules
                    .forPrayer(
                        Prayer.ASR,
                    ).copy(trigger = ReminderTrigger.ExactTime(LocalTime.of(17, 30))),
            )
        val asr =
            compute(dhakaInstant("2026-12-03", "13:00"), DHAKA, KARACHI_HANAFI, rules).first {
                it.prayer ==
                    Prayer.ASR
            }

        assertEquals(dec3[Prayer.ASR].end.minus(Duration.ofMinutes(1)), asr.triggerAt)
        assertTrue(asr.clamped)
    }

    @Test
    fun `nothing is booked when every reminder is off`() {
        val rules = defaults.map { it.copy(enabled = false) }
        assertEquals(emptyList<Any>(), compute(dhakaInstant("2026-12-03", "13:00"), DHAKA, KARACHI_HANAFI, rules))
    }

    @Test
    fun `FR-PT-07 London across the start of BST keeps local clock times`() {
        val london = GeoLocation(51.5074, -0.1278, ZoneId.of("Europe/London"), countryCode = "GB")
        val settings = CalculationSettings(method = CalculationMethod.MUSLIM_WORLD_LEAGUE, madhab = Madhab.SHAFI)
        // Isha reminder at 00:30 on the night clocks go forward (29 Mar 2026, 01:00 GMT → 02:00 BST).
        val rules =
            defaults.with(
                DefaultReminderRules
                    .forPrayer(
                        Prayer.ISHA,
                    ).copy(trigger = ReminderTrigger.ExactTime(LocalTime.of(0, 30))),
            )
        val now = ZonedDateTime.of(2026, 3, 28, 23, 0, 0, 0, london.zoneId).toInstant()

        val result = compute(now, london, settings, rules)

        assertEquals(ZonedDateTime.of(2026, 3, 29, 0, 30, 0, 0, london.zoneId).toInstant(), result[0].triggerAt)
        val fajr29 = times(LocalDate.of(2026, 3, 29), london, settings)[Prayer.FAJR].start
        assertEquals(fajr29, result[1].triggerAt)
        assertEquals(LocalDate.of(2026, 3, 29), fajr29.atZone(london.zoneId).toLocalDate())
    }
}
