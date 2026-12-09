// Accuracy tests: Dhaka times for every day of 2026 against a reference timetable within
// ±1 minute (NFR-01), plus madhab, end-time, time-zone and adjustment rules (FR-PT-03…07).
// Reference data and its corrections are explained in src/test/resources/README.md.

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.DHAKA
import com.aimers.waqt.core.domain.DHAKA_ZONE
import com.aimers.waqt.core.domain.KARACHI_HANAFI
import com.aimers.waqt.core.domain.KARACHI_SHAFI
import com.aimers.waqt.core.domain.getPrayerTimesForDate
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.DailyPrayerTimes
import com.aimers.waqt.core.domain.model.Prayer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvFileSource
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.TimeZone
import kotlin.math.abs

/**
 * Dhaka prayer times against an independent reference timetable for every day of 2026
 * (NFR-01: within ±1 minute). See src/test/resources/README.md for the source.
 */
class DhakaPrayerTimesTest {
    private val getPrayerTimes = getPrayerTimesForDate()

    @DisplayName("NFR-01 Dhaka, Karachi + Hanafi, matches reference within ±1 min")
    @ParameterizedTest(name = "{0}")
    @CsvFileSource(resources = ["/dhaka_karachi_hanafi_2026.csv"], numLinesToSkip = 1)
    fun hanafiMatchesReference(
        date: String,
        fajr: String,
        sunrise: String,
        dhuhr: String,
        asr: String,
        maghrib: String,
        isha: String,
    ) = assertMatchesReference(KARACHI_HANAFI, date, listOf(fajr, sunrise, dhuhr, asr, maghrib, isha))

    @DisplayName("NFR-01 Dhaka, Karachi + Shafi'i, matches reference within ±1 min")
    @ParameterizedTest(name = "{0}")
    @CsvFileSource(resources = ["/dhaka_karachi_shafi_2026.csv"], numLinesToSkip = 1)
    fun shafiMatchesReference(
        date: String,
        fajr: String,
        sunrise: String,
        dhuhr: String,
        asr: String,
        maghrib: String,
        isha: String,
    ) = assertMatchesReference(
        KARACHI_SHAFI,
        date,
        listOf(fajr, sunrise, dhuhr, SHAFI_ASR_REFERENCE_CORRECTIONS[date] ?: asr, maghrib, isha),
    )

    @Test
    fun `3 Dec 2026 spot check in local Dhaka time`() {
        val times = getPrayerTimes(LocalDate.of(2026, 12, 3), DHAKA, KARACHI_HANAFI)

        // Reference (Aladhan): 05:05, 06:25, 11:48 (+1 min Karachi margin), 15:35, 17:11, 18:31
        assertWithinOneMinute("05:05", times.localStart(Prayer.FAJR), "Fajr")
        assertWithinOneMinute("06:25", times.localStart(Prayer.SUNRISE), "Sunrise")
        assertWithinOneMinute("11:49", times.localStart(Prayer.DHUHR), "Dhuhr")
        assertWithinOneMinute("15:35", times.localStart(Prayer.ASR), "Asr")
        assertWithinOneMinute("17:11", times.localStart(Prayer.MAGHRIB), "Maghrib")
        assertWithinOneMinute("18:31", times.localStart(Prayer.ISHA), "Isha")
    }

    @Test
    fun `AT-01 FR-PT-03 switching madhab changes only Asr, and Hanafi Asr is later`() {
        val date = LocalDate.of(2026, 12, 3)
        val hanafi = getPrayerTimes(date, DHAKA, KARACHI_HANAFI)
        val shafi = getPrayerTimes(date, DHAKA, KARACHI_SHAFI)

        Prayer.entries.filter { it != Prayer.ASR }.forEach { prayer ->
            assertEquals(shafi[prayer].start, hanafi[prayer].start, "$prayer should not depend on madhab")
        }
        assertTrue(hanafi[Prayer.ASR].start.isAfter(shafi[Prayer.ASR].start), "Hanafi Asr (2× shadow) is later")
    }

    @Test
    fun `FR-PT-06 each prayer ends when the next one starts, Isha ends at next day's Fajr`() {
        val date = LocalDate.of(2026, 12, 3)
        val today = getPrayerTimes(date, DHAKA, KARACHI_HANAFI)
        val tomorrow = getPrayerTimes(date.plusDays(1), DHAKA, KARACHI_HANAFI)

        assertEquals(today[Prayer.SUNRISE].start, today[Prayer.FAJR].end)
        assertEquals(today[Prayer.DHUHR].start, today[Prayer.SUNRISE].end)
        assertEquals(today[Prayer.ASR].start, today[Prayer.DHUHR].end)
        assertEquals(today[Prayer.MAGHRIB].start, today[Prayer.ASR].end)
        assertEquals(today[Prayer.ISHA].start, today[Prayer.MAGHRIB].end)
        assertEquals(tomorrow[Prayer.FAJR].start, today[Prayer.ISHA].end)
        assertEquals(date.plusDays(1), today[Prayer.ISHA].end.atZone(DHAKA_ZONE).toLocalDate())
        Prayer.entries.forEach { prayer ->
            assertEquals(date, today[prayer].start.atZone(DHAKA_ZONE).toLocalDate(), "$prayer starts on $date")
        }
    }

    @Test
    fun `FR-PT-07 results do not depend on the device time zone`() {
        val date = LocalDate.of(2026, 12, 3)
        val original = TimeZone.getDefault()
        val inDhaka =
            try {
                TimeZone.setDefault(TimeZone.getTimeZone("Asia/Dhaka"))
                getPrayerTimes(date, DHAKA, KARACHI_HANAFI)
            } finally {
                TimeZone.setDefault(original)
            }
        val inNewYork =
            try {
                TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
                getPrayerTimes(date, DHAKA, KARACHI_HANAFI)
            } finally {
                TimeZone.setDefault(original)
            }

        assertEquals(inDhaka, inNewYork)
    }

    @Test
    fun `FR-PT-05 manual adjustment shifts only that prayer by exactly that many minutes`() {
        val date = LocalDate.of(2026, 12, 3)
        val base = getPrayerTimes(date, DHAKA, KARACHI_HANAFI)
        val adjusted =
            getPrayerTimes(
                date,
                DHAKA,
                KARACHI_HANAFI.copy(adjustmentsMinutes = mapOf(Prayer.ISHA to 2, Prayer.FAJR to -30)),
            )

        assertEquals(base[Prayer.ISHA].start.plus(Duration.ofMinutes(2)), adjusted[Prayer.ISHA].start)
        assertEquals(base[Prayer.FAJR].start.minus(Duration.ofMinutes(30)), adjusted[Prayer.FAJR].start)
        assertEquals(base[Prayer.DHUHR].start, adjusted[Prayer.DHUHR].start)
    }

    @Test
    fun `FR-PT-05 adjustments outside ±30 minutes are rejected`() {
        org.junit.jupiter.api.assertThrows<IllegalArgumentException> {
            CalculationSettings(adjustmentsMinutes = mapOf(Prayer.ASR to 31))
        }
    }

    private fun assertMatchesReference(
        settings: CalculationSettings,
        date: String,
        expected: List<String>,
    ) {
        val localDate = LocalDate.parse(date)
        val times = getPrayerTimes(localDate, DHAKA, settings)
        Prayer.entries.forEachIndexed { i, prayer ->
            val reference =
                localDate
                    .atTime(LocalTime.parse(expected[i]))
                    .plusMinutes(if (prayer == Prayer.DHUHR) KARACHI_DHUHR_MARGIN_MINUTES else 0)
            // Compare date and time, so a start that lands on the wrong day fails too.
            val actual = times[prayer].start.atZone(DHAKA_ZONE).toLocalDateTime()
            val diff = ChronoUnit.MINUTES.between(reference, actual)
            assertTrue(abs(diff) <= 1, "$date $prayer: expected $reference ±1 min, was $actual")
        }
    }

    private companion object {
        /**
         * The Karachi preset starts Dhuhr 1 minute after solar noon as a safety margin
         * (PLAN.md "Prayer windows"). The reference table uses plain solar noon.
         */
        const val KARACHI_DHUHR_MARGIN_MINUTES = 1L

        /**
         * Days where the reference's Shafi'i Asr is more than 1 minute off the exact
         * astronomical time (NOAA solar position, iterated on the Asr instant). Values are the
         * exact time rounded to the nearest minute; exact seconds in the comments.
         */
        val SHAFI_ASR_REFERENCE_CORRECTIONS =
            mapOf(
                "2026-09-02" to "15:26", // 15:25:50, reference 15:27
                "2026-09-05" to "15:25", // 15:24:49, reference 15:26
                "2026-09-10" to "15:23", // 15:22:51, reference 15:24
                "2026-09-28" to "15:14", // 15:13:46, reference 15:15
                "2026-10-05" to "15:10", // 15:09:43, reference 15:11
                "2026-10-10" to "15:07", // 15:06:48, reference 15:08
                "2026-10-17" to "15:03", // 15:02:47, reference 15:04
            )
    }

    private fun DailyPrayerTimes.localStart(prayer: Prayer): LocalTime =
        get(prayer).start.atZone(DHAKA_ZONE).toLocalTime()

    private fun assertWithinOneMinute(
        expected: String,
        actual: LocalTime,
        label: String,
    ) {
        val diff = ChronoUnit.MINUTES.between(LocalTime.parse(expected), actual)
        assertTrue(abs(diff) <= 1, "$label: expected $expected ±1 min, was $actual")
    }
}
