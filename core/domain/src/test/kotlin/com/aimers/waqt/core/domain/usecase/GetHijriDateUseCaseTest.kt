// Tests the Hijri date: Umm al-Qura conversion, the day changing at Maghrib in the
// location's zone (not at midnight), and the −2…+2 user offset.

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.DHAKA
import com.aimers.waqt.core.domain.KARACHI_HANAFI
import com.aimers.waqt.core.domain.dhakaInstant
import com.aimers.waqt.core.domain.getPrayerTimesForDate
import com.aimers.waqt.core.domain.model.HijriDate
import com.aimers.waqt.core.domain.model.Prayer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Duration
import java.time.LocalDate

class GetHijriDateUseCaseTest {

    private val getPrayerTimes = getPrayerTimesForDate()
    private val getHijriDate = GetHijriDateUseCase(getPrayerTimes)
    private val dec3Maghrib = getPrayerTimes(LocalDate.of(2026, 12, 3), DHAKA, KARACHI_HANAFI)[Prayer.MAGHRIB].start

    @Test
    fun `3 Dec 2026 midday in Dhaka is 23 Jumada al-Akhirah 1448`() {
        val result = getHijriDate(dhakaInstant("2026-12-03", "12:00"), DHAKA, KARACHI_HANAFI, offsetDays = 0)
        assertEquals(HijriDate(1448, 6, 23), result)
    }

    @Test
    fun `one minute before Maghrib is still the same Hijri day`() {
        val result = getHijriDate(dec3Maghrib.minus(Duration.ofMinutes(1)), DHAKA, KARACHI_HANAFI, offsetDays = 0)
        assertEquals(HijriDate(1448, 6, 23), result)
    }

    @Test
    fun `at Maghrib the Hijri day advances`() {
        val result = getHijriDate(dec3Maghrib, DHAKA, KARACHI_HANAFI, offsetDays = 0)
        assertEquals(HijriDate(1448, 6, 24), result)
    }

    @Test
    fun `after midnight the Hijri day stays the one that began at Maghrib`() {
        // 01:00 Dhaka on 4 Dec: the Hijri day began at Maghrib on 3 Dec.
        val result = getHijriDate(dhakaInstant("2026-12-04", "01:00"), DHAKA, KARACHI_HANAFI, offsetDays = 0)
        assertEquals(HijriDate(1448, 6, 24), result)
    }

    @Test
    fun `offset shifts the date, within -2 to +2`() {
        val noon = dhakaInstant("2026-12-03", "12:00")
        assertEquals(HijriDate(1448, 6, 21), getHijriDate(noon, DHAKA, KARACHI_HANAFI, offsetDays = -2))
        assertEquals(HijriDate(1448, 6, 22), getHijriDate(noon, DHAKA, KARACHI_HANAFI, offsetDays = -1))
        assertEquals(HijriDate(1448, 6, 25), getHijriDate(noon, DHAKA, KARACHI_HANAFI, offsetDays = 2))
    }

    @Test
    fun `offset outside -2 to +2 is rejected`() {
        assertThrows<IllegalArgumentException> {
            getHijriDate(dhakaInstant("2026-12-03", "12:00"), DHAKA, KARACHI_HANAFI, offsetDays = 3)
        }
    }
}
