// Tests for the preferred / makruh / excuse-only times of each prayer by school (FR-PT-09).
// Sun-altitude expectations come from tools/altitude.py (NOAA position), not from adhan2.

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.DHAKA
import com.aimers.waqt.core.domain.KARACHI_HANAFI
import com.aimers.waqt.core.domain.calculation.AdhanPrayerTimeCalculator
import com.aimers.waqt.core.domain.dhakaInstant
import com.aimers.waqt.core.domain.getPrayerTimesForDate
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.DailyPrayerTimes
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.Madhab
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.PrayerVirtue
import com.aimers.waqt.core.domain.model.VirtueKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.TimeZone
import kotlin.math.abs

class GetPrayerVirtuesUseCaseTest {
    private val getVirtues = GetPrayerVirtuesUseCase(AdhanPrayerTimeCalculator())
    private val date = LocalDate.of(2026, 12, 3)

    private fun virtues(madhab: Madhab): Pair<DailyPrayerTimes, Map<Prayer, PrayerVirtue>> {
        val settings = KARACHI_HANAFI.copy(madhab = madhab)
        val times = getPrayerTimesForDate()(date, DHAKA, settings)
        return times to getVirtues(times, DHAKA, settings).associateBy { it.prayer }
    }

    private fun assertNear(
        expected: Instant,
        actual: Instant?,
        what: String,
    ) {
        requireNotNull(actual) { "$what: expected $expected, was null" }
        val off = abs(Duration.between(expected, actual).seconds)
        assertTrue(off <= 60, "$what: expected $expected ±1 min, was $actual")
    }

    private fun nightPoint(
        times: DailyPrayerTimes,
        fraction: Double,
    ): Instant {
        val start = times[Prayer.MAGHRIB].start
        val end = times[Prayer.ISHA].end
        return start.plusMillis((Duration.between(start, end).toMillis() * fraction).toLong())
    }

    @Test
    fun `FR-PT-09 returns the five obligatory prayers, in order`() {
        val (_, byPrayer) = virtues(Madhab.HANAFI)
        assertEquals(Prayer.obligatory, byPrayer.keys.toList())
    }

    @Test
    fun `FR-PT-09 Hanafi - no marker on Fajr or Dhuhr`() {
        val (_, v) = virtues(Madhab.HANAFI)
        assertTrue(v.getValue(Prayer.FAJR).markers.isEmpty())
        assertTrue(v.getValue(Prayer.DHUHR).markers.isEmpty())
    }

    @Test
    fun `FR-PT-09 Hanafi - Asr makruh from the sun yellowing (altitude 4 degrees, 4-47 PM in Dhaka)`() {
        val (_, v) = virtues(Madhab.HANAFI)
        val marker = v.getValue(Prayer.ASR).dislikedFrom!!
        assertEquals(VirtueKind.MAKRUH_FROM, marker.kind)
        assertNear(dhakaInstant("2026-12-03", "16:47:25"), marker.at, "Hanafi Asr makruh")
        assertTrue(marker.needsScholarReview, "the 4° yellowing is an approximation")
    }

    @Test
    fun `FR-PT-09 Hanafi - Maghrib makruh once the stars are out (-6_5 degrees, 5-37 PM)`() {
        val (_, v) = virtues(Madhab.HANAFI)
        val marker = v.getValue(Prayer.MAGHRIB).dislikedFrom!!
        assertEquals(VirtueKind.MAKRUH_FROM, marker.kind)
        assertNear(dhakaInstant("2026-12-03", "17:37:37"), marker.at, "Hanafi Maghrib makruh")
    }

    @Test
    fun `FR-PT-09 Hanafi - Isha preferred until a third of the night, makruh after half, both approximate`() {
        val (times, v) = virtues(Madhab.HANAFI)
        val isha = v.getValue(Prayer.ISHA)
        assertNear(nightPoint(times, 1.0 / 3), isha.preferredUntil?.at, "preferred until")
        assertNear(nightPoint(times, 0.5), isha.dislikedFrom?.at, "makruh from")
        assertEquals(VirtueKind.MAKRUH_FROM, isha.dislikedFrom!!.kind)
        // Where the night ends (Fajr or sunrise) awaits a scholar's confirmation.
        assertTrue(isha.markers.all { it.needsScholarReview }, "Isha times are shown as 'about'")
    }

    @Test
    fun `FR-PT-09 Shafi'i - Fajr makruh 20 min before sunrise, Isha makruh 20 min before next Fajr`() {
        val (times, v) = virtues(Madhab.SHAFI)
        assertNear(times[Prayer.SUNRISE].start.minusSeconds(20 * 60), v.getValue(Prayer.FAJR).dislikedFrom?.at, "Fajr")
        assertNear(times[Prayer.ISHA].end.minusSeconds(20 * 60), v.getValue(Prayer.ISHA).dislikedFrom?.at, "Isha")
        assertNear(nightPoint(times, 1.0 / 3), v.getValue(Prayer.ISHA).preferredUntil?.at, "Isha preferred")
        assertTrue(v.getValue(Prayer.MAGHRIB).markers.isEmpty())
        assertTrue(v.getValue(Prayer.DHUHR).markers.isEmpty())
    }

    @Test
    fun `FR-PT-09 Maliki - Asr preferred until the 2x shadow, excuse-only from yellowing`() {
        val (_, v) = virtues(Madhab.MALIKI)
        val asr = v.getValue(Prayer.ASR)
        assertNear(dhakaInstant("2026-12-03", "15:34:57"), asr.preferredUntil?.at, "2× shadow")
        assertEquals(VirtueKind.EXCUSE_ONLY_FROM, asr.dislikedFrom!!.kind)
        assertNear(dhakaInstant("2026-12-03", "16:47:25"), asr.dislikedFrom?.at, "yellowing")
    }

    @Test
    fun `FR-PT-09 Maliki - Maghrib excuse-only 15 min after sunset, Isha after a third, Fajr 20 min before sunrise`() {
        val (times, v) = virtues(Madhab.MALIKI)
        assertNear(
            times[Prayer.MAGHRIB].start.plusSeconds(15 * 60),
            v.getValue(Prayer.MAGHRIB).dislikedFrom?.at,
            "Maghrib",
        )
        assertNear(nightPoint(times, 1.0 / 3), v.getValue(Prayer.ISHA).dislikedFrom?.at, "Isha")
        assertEquals(VirtueKind.EXCUSE_ONLY_FROM, v.getValue(Prayer.ISHA).dislikedFrom!!.kind)
        assertNear(times[Prayer.SUNRISE].start.minusSeconds(20 * 60), v.getValue(Prayer.FAJR).dislikedFrom?.at, "Fajr")
    }

    @Test
    fun `FR-PT-09 Hanbali - Asr excuse-only from the 2x shadow, Maghrib makruh at stars, Isha excuse after a third`() {
        val (times, v) = virtues(Madhab.HANBALI)
        val asr = v.getValue(Prayer.ASR).dislikedFrom!!
        assertEquals(VirtueKind.EXCUSE_ONLY_FROM, asr.kind)
        assertNear(dhakaInstant("2026-12-03", "15:34:57"), asr.at, "2× shadow")
        assertFalse(asr.needsScholarReview)
        assertNear(dhakaInstant("2026-12-03", "17:37:37"), v.getValue(Prayer.MAGHRIB).dislikedFrom?.at, "stars")
        assertNear(nightPoint(times, 1.0 / 3), v.getValue(Prayer.ISHA).dislikedFrom?.at, "Isha")
        assertTrue(v.getValue(Prayer.FAJR).markers.isEmpty())
    }

    @Test
    fun `FR-PT-09 isDislikedAt is true only inside the band`() {
        val (times, v) = virtues(Madhab.HANAFI)
        val asr = v.getValue(Prayer.ASR)
        val end = times[Prayer.ASR].end
        assertFalse(asr.isDislikedAt(dhakaInstant("2026-12-03", "16:30"), end))
        assertTrue(asr.isDislikedAt(dhakaInstant("2026-12-03", "16:55"), end))
        assertFalse(asr.isDislikedAt(end, end), "Maghrib has started")
    }

    @Test
    fun `FR-PT-09 every marker lies inside its prayer's window`() {
        Madhab.entries.forEach { madhab ->
            val (times, v) = virtues(madhab)
            v.values.forEach { virtue ->
                val window = times[virtue.prayer]
                virtue.markers.forEach {
                    assertTrue(
                        it.at.isAfter(window.start) && it.at.isBefore(window.end),
                        "$madhab ${virtue.prayer} $it",
                    )
                }
            }
        }
    }

    @Test
    fun `FR-PT-09 FR-PT-07 uses the location's zone, not the device default`() {
        val original = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
            val (_, v) = virtues(Madhab.HANAFI)
            assertNear(dhakaInstant("2026-12-03", "16:47:25"), v.getValue(Prayer.ASR).dislikedFrom?.at, "Asr")
        } finally {
            TimeZone.setDefault(original)
        }
    }

    @Test
    fun `FR-PT-09 high latitude - no Maghrib marker when the sun never gets to -6_5 degrees`() {
        // Helsinki at midsummer: the sun's lowest point is about -6.4°, so "stars out" never comes.
        val helsinki = GeoLocation(60.1699, 24.9384, ZoneId.of("Europe/Helsinki"))
        val settings = CalculationSettings(madhab = Madhab.HANAFI)
        val day = LocalDate.of(2026, 6, 21)
        val times = getPrayerTimesForDate()(day, helsinki, settings)
        val v = getVirtues(times, helsinki, settings).associateBy { it.prayer }
        assertNull(v.getValue(Prayer.MAGHRIB).dislikedFrom)
    }

    @Test
    fun `FR-PT-03 Shafi'i, Maliki and Hanbali share the 1x Asr - only Hanafi's is later, others unchanged`() {
        val byMadhab =
            Madhab.entries.associateWith {
                getPrayerTimesForDate()(
                    date,
                    DHAKA,
                    KARACHI_HANAFI.copy(madhab = it),
                )
            }
        val shafi = byMadhab.getValue(Madhab.SHAFI)
        listOf(Madhab.MALIKI, Madhab.HANBALI).forEach { assertEquals(shafi, byMadhab.getValue(it), "$it") }
        val hanafi = byMadhab.getValue(Madhab.HANAFI)
        assertTrue(hanafi[Prayer.ASR].start.isAfter(shafi[Prayer.ASR].start))
        Prayer.entries.filter { it != Prayer.ASR && it != Prayer.DHUHR }.forEach {
            assertEquals(shafi[it].start, hanafi[it].start, "$it start")
        }
    }

    @Test
    fun `FR-PT-09 every school's Isha times wait for a scholar's check`() {
        Madhab.entries.forEach { madhab ->
            val (_, v) = virtues(madhab)
            val isha = v.getValue(Prayer.ISHA).markers
            assertTrue(isha.isNotEmpty() && isha.all { it.needsScholarReview }, "$madhab")
        }
    }
}
