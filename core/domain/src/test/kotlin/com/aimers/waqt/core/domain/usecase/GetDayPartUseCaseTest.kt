// FR-LANG-03: Bangla day-part words follow that day's prayer times at the location
// (ভোর Fajr–sunrise … রাত Isha–next Fajr), owner decision D8 of 16 Dec 2026.

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.DHAKA
import com.aimers.waqt.core.domain.KARACHI_HANAFI
import com.aimers.waqt.core.domain.KARACHI_SHAFI
import com.aimers.waqt.core.domain.calculation.AdhanPrayerTimeCalculator
import com.aimers.waqt.core.domain.calculation.PrayerTimeCalculator
import com.aimers.waqt.core.domain.dhakaInstant
import com.aimers.waqt.core.domain.getPrayerTimesForDate
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.DayPart
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.Prayer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.time.LocalDate
import java.time.ZoneId
import java.util.TimeZone

class GetDayPartUseCaseTest {
    private val dayPart = GetDayPartUseCase(getPrayerTimesForDate())
    private val december = getPrayerTimesForDate()(LocalDate.of(2026, 12, 3), DHAKA, KARACHI_HANAFI)

    private fun at(
        date: String,
        time: String,
        settings: CalculationSettings = KARACHI_HANAFI,
    ) = dayPart(dhakaInstant(date, time), DHAKA, settings)

    @ParameterizedTest(name = "{0} starts {1}")
    @CsvSource(
        "FAJR, DAWN",
        "SUNRISE, MORNING",
        "DHUHR, NOON",
        "ASR, AFTERNOON",
        "MAGHRIB, EVENING",
        "ISHA, NIGHT",
    )
    fun `FR-LANG-03 each prayer time starts its day part, and the minute before is still the previous one`(
        prayer: Prayer,
        part: DayPart,
    ) {
        val start = december[prayer].start
        assertEquals(part, dayPart(start, DHAKA, KARACHI_HANAFI), "at $prayer")
        val before = dayPart(start.minusSeconds(60), DHAKA, KARACHI_HANAFI)
        val expectedBefore = if (prayer == Prayer.FAJR) DayPart.NIGHT else DayPart.entries[part.ordinal - 1]
        assertEquals(expectedBefore, before, "a minute before $prayer")
    }

    @Test
    fun `FR-LANG-03 after midnight but before Fajr it is still night`() {
        assertEquals(DayPart.NIGHT, at("2026-12-04", "02:00"))
        assertEquals(DayPart.NIGHT, at("2026-12-04", "00:00"))
    }

    @Test
    fun `FR-LANG-03 Asr follows the school - 3 PM is afternoon for Shafi'i, still noon for Hanafi`() {
        assertEquals(DayPart.NOON, at("2026-12-03", "15:00", KARACHI_HANAFI))
        assertEquals(DayPart.AFTERNOON, at("2026-12-03", "15:00", KARACHI_SHAFI))
    }

    @Test
    fun `FR-LANG-03 the words follow the season - 6-30 PM in June is still afternoon, in December evening`() {
        assertEquals(DayPart.AFTERNOON, at("2026-06-21", "18:30"))
        assertEquals(DayPart.EVENING, at("2026-12-03", "18:00"))
        assertEquals(DayPart.NIGHT, at("2026-06-21", "20:30"))
    }

    @Test
    fun `FR-LANG-03 FR-PT-07 uses the location's zone, not the device default`() {
        val original = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
            assertEquals(DayPart.AFTERNOON, at("2026-12-03", "16:00"))
        } finally {
            TimeZone.setDefault(original)
        }
    }

    @Test
    fun `FR-LANG-03 no answer when the day's times can't be calculated, so the caller falls back`() {
        // Svalbard in midwinter: the sun never rises, so there is no sunrise.
        val longyearbyen = GeoLocation(78.2232, 15.6267, ZoneId.of("Arctic/Longyearbyen"))
        assertNull(dayPart(dhakaInstant("2026-12-21", "12:00"), longyearbyen, CalculationSettings()))
    }

    @Test
    fun `repeated calls for the same day reuse one calculation`() {
        val real = AdhanPrayerTimeCalculator()
        var calculations = 0
        val counting =
            object : PrayerTimeCalculator by real {
                override fun calculate(
                    date: LocalDate,
                    location: GeoLocation,
                    settings: CalculationSettings,
                ) = real.calculate(date, location, settings).also { calculations++ }
            }
        val cached = GetDayPartUseCase(GetPrayerTimesForDateUseCase(counting))
        repeat(20) { cached(dhakaInstant("2026-12-03", "10:00").plusSeconds(it * 600L), DHAKA, KARACHI_HANAFI) }
        // One day's windows need today's times plus the next Fajr: two calculations, once.
        assertEquals(2, calculations)
    }
}
