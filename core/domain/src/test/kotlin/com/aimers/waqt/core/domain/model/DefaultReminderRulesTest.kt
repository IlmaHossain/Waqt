// Tests the reminder defaults after setup: five prayers on at start with the Makkah
// adhan, Sunrise off (FR-ADH-14, FR-ADH-01).

package com.aimers.waqt.core.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class DefaultReminderRulesTest {

    @Test
    fun `FR-ADH-14 five prayers are on, at start, with the Makkah adhan`() {
        Prayer.obligatory.forEach { prayer ->
            val rule = DefaultReminderRules.forPrayer(prayer)
            assertTrue(rule.enabled, "$prayer should be on")
            assertEquals(ReminderTrigger.AtStart, rule.trigger)
            assertEquals(AdhanSound.MAKKAH, rule.sound)
        }
    }

    @Test
    fun `FR-ADH-14 Sunrise has no reminder by default`() {
        assertFalse(DefaultReminderRules.forPrayer(Prayer.SUNRISE).enabled)
    }

    @Test
    fun `FR-ADH-01 one rule per prayer`() {
        assertEquals(Prayer.entries, DefaultReminderRules.all.map { it.prayer })
    }
}
