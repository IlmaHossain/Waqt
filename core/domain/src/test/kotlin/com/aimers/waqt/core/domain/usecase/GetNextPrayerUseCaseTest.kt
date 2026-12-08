// Tests current/next prayer detection at fixed clock times: before Fajr, between
// prayers, after Isha, between sunrise and Dhuhr, and exactly at a start time.

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.DHAKA
import com.aimers.waqt.core.domain.KARACHI_HANAFI
import com.aimers.waqt.core.domain.dhakaInstant
import com.aimers.waqt.core.domain.getPrayerTimesForDate
import com.aimers.waqt.core.domain.model.Prayer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class GetNextPrayerUseCaseTest {

    private val getPrayerTimes = getPrayerTimesForDate()
    private val dec3 = getPrayerTimes(LocalDate.of(2026, 12, 3), DHAKA, KARACHI_HANAFI)
    private val dec2 = getPrayerTimes(LocalDate.of(2026, 12, 2), DHAKA, KARACHI_HANAFI)
    private val dec4 = getPrayerTimes(LocalDate.of(2026, 12, 4), DHAKA, KARACHI_HANAFI)

    // The fixed clock is in UTC on purpose: "today" must come from the location's zone.
    private fun useCaseAt(instant: Instant) =
        GetNextPrayerUseCase(getPrayerTimes, Clock.fixed(instant, ZoneOffset.UTC))

    @Test
    fun `between Dhuhr and Asr, current is Dhuhr and next is Asr`() {
        val now = dhakaInstant("2026-12-03", "13:00")

        val moment = useCaseAt(now)(DHAKA, KARACHI_HANAFI)

        assertEquals(dec3[Prayer.DHUHR], moment.current)
        assertEquals(dec3[Prayer.ASR], moment.next)
        assertEquals(Duration.between(now, dec3[Prayer.ASR].start), moment.timeUntilNext)
    }

    @Test
    fun `before Fajr, current is yesterday's Isha and next is today's Fajr`() {
        // 03:00 Dhaka on 3 Dec is still 2 Dec in UTC (21:00), so this also checks FR-PT-07.
        val moment = useCaseAt(dhakaInstant("2026-12-03", "03:00"))(DHAKA, KARACHI_HANAFI)

        assertEquals(dec2[Prayer.ISHA], moment.current)
        assertEquals(dec3[Prayer.FAJR], moment.next)
    }

    @Test
    fun `after Isha starts, next is tomorrow's Fajr`() {
        val moment = useCaseAt(dhakaInstant("2026-12-03", "22:00"))(DHAKA, KARACHI_HANAFI)

        assertEquals(dec3[Prayer.ISHA], moment.current)
        assertEquals(dec4[Prayer.FAJR], moment.next)
    }

    @Test
    fun `between sunrise and Dhuhr no prayer is current and Sunrise is never next`() {
        val moment = useCaseAt(dhakaInstant("2026-12-03", "09:00"))(DHAKA, KARACHI_HANAFI)

        assertNull(moment.current)
        assertEquals(dec3[Prayer.DHUHR], moment.next)
    }

    @Test
    fun `exactly at Asr start, Asr is current and Maghrib is next`() {
        val moment = useCaseAt(dec3[Prayer.ASR].start)(DHAKA, KARACHI_HANAFI)

        assertEquals(dec3[Prayer.ASR], moment.current)
        assertEquals(dec3[Prayer.MAGHRIB], moment.next)
    }
}
