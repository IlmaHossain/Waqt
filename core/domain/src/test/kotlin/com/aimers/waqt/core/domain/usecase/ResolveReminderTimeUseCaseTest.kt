// Tests each reminder trigger and the window clamp, including an Isha window that
// crosses midnight (FR-ADH-02, FR-ADH-04, AT-03).

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.DHAKA_ZONE
import com.aimers.waqt.core.domain.dhakaInstant
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.PrayerWindow
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.model.ReminderTrigger
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalTime

class ResolveReminderTimeUseCaseTest {
    private val resolve = ResolveReminderTimeUseCase()

    // Asr 16:00–17:00, the example from the plan.
    private val asr = PrayerWindow(Prayer.ASR, dhakaInstant("2026-12-03", "16:00"), dhakaInstant("2026-12-03", "17:00"))

    // Isha crosses midnight.
    private val isha =
        PrayerWindow(Prayer.ISHA, dhakaInstant("2026-12-03", "18:31"), dhakaInstant("2026-12-04", "05:05"))

    private fun rule(
        trigger: ReminderTrigger,
        prayer: Prayer = Prayer.ASR,
    ) = ReminderRule(prayer, enabled = true, trigger = trigger, sound = AdhanSound.MAKKAH)

    @Test
    fun `FR-ADH-02 at start fires at window start`() {
        val result = resolve(asr, rule(ReminderTrigger.AtStart), DHAKA_ZONE)
        assertEquals(asr.start, result.triggerAt)
        assertFalse(result.wasClamped)
    }

    @Test
    fun `FR-ADH-02 N minutes after start`() {
        val result = resolve(asr, rule(ReminderTrigger.AfterStart(15)), DHAKA_ZONE)
        assertEquals(dhakaInstant("2026-12-03", "16:15"), result.triggerAt)
        assertFalse(result.wasClamped)
    }

    @Test
    fun `FR-ADH-02 exact time inside the window`() {
        val result = resolve(asr, rule(ReminderTrigger.ExactTime(LocalTime.of(16, 30))), DHAKA_ZONE)
        assertEquals(dhakaInstant("2026-12-03", "16:30"), result.triggerAt)
        assertFalse(result.wasClamped)
    }

    @Test
    fun `FR-ADH-02 N minutes before end`() {
        val result = resolve(asr, rule(ReminderTrigger.BeforeEnd(10)), DHAKA_ZONE)
        assertEquals(dhakaInstant("2026-12-03", "16:50"), result.triggerAt)
        assertFalse(result.wasClamped)
    }

    @Test
    fun `FR-ADH-04 AT-03 exact time after the window clamps to 1 minute before end`() {
        val result = resolve(asr, rule(ReminderTrigger.ExactTime(LocalTime.of(17, 30))), DHAKA_ZONE)
        assertEquals(dhakaInstant("2026-12-03", "16:59"), result.triggerAt)
        assertTrue(result.wasClamped)
    }

    @Test
    fun `FR-ADH-04 exact time before the window clamps to start`() {
        val result = resolve(asr, rule(ReminderTrigger.ExactTime(LocalTime.of(15, 0))), DHAKA_ZONE)
        assertEquals(asr.start, result.triggerAt)
        assertTrue(result.wasClamped)
    }

    @Test
    fun `FR-ADH-04 after-start beyond the window clamps to 1 minute before end`() {
        val result = resolve(asr, rule(ReminderTrigger.AfterStart(90)), DHAKA_ZONE)
        assertEquals(dhakaInstant("2026-12-03", "16:59"), result.triggerAt)
        assertTrue(result.wasClamped)
    }

    @Test
    fun `FR-ADH-04 before-end of zero minutes clamps to 1 minute before end`() {
        val result = resolve(asr, rule(ReminderTrigger.BeforeEnd(0)), DHAKA_ZONE)
        assertEquals(dhakaInstant("2026-12-03", "16:59"), result.triggerAt)
        assertTrue(result.wasClamped)
    }

    @Test
    fun `exact time after midnight stays inside an Isha window that crosses midnight`() {
        val result = resolve(isha, rule(ReminderTrigger.ExactTime(LocalTime.of(0, 30)), Prayer.ISHA), DHAKA_ZONE)
        assertEquals(dhakaInstant("2026-12-04", "00:30"), result.triggerAt)
        assertFalse(result.wasClamped)
    }

    @Test
    fun `exact time in the evening resolves on Isha's start date`() {
        val result = resolve(isha, rule(ReminderTrigger.ExactTime(LocalTime.of(21, 0)), Prayer.ISHA), DHAKA_ZONE)
        assertEquals(dhakaInstant("2026-12-03", "21:00"), result.triggerAt)
        assertFalse(result.wasClamped)
    }
}
