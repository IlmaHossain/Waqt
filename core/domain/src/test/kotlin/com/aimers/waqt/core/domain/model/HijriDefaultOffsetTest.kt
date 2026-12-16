// FR-CAL-03: the default Hijri offset by location, checked against Islamic Foundation
// Bangladesh's official 2027 list of month starts (docs/references/ifb-2027-hijri-month-starts-and-events.pdf).

package com.aimers.waqt.core.domain.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit

class HijriDefaultOffsetTest {
    private val dhaka = ZoneId.of("Asia/Dhaka")

    @Test
    fun `FR-CAL-03 default is -1 in Bangladesh and 0 elsewhere`() {
        assertEquals(-1, AppPreferences.defaultHijriOffset(dhaka))
        assertEquals(0, AppPreferences.defaultHijriOffset(ZoneId.of("Europe/London")))
        assertEquals(0, AppPreferences.defaultHijriOffset(ZoneId.of("Asia/Riyadh")))
    }

    @Test
    fun `FR-CAL-03 the user's own offset always wins, including an explicit 0`() {
        val chosen = AppPreferences(hijriOffsetDays = 0, hijriOffsetUserSet = true)
        assertEquals(0, chosen.effectiveHijriOffset(dhaka))
        assertEquals(1, AppPreferences(hijriOffsetDays = 1, hijriOffsetUserSet = true).effectiveHijriOffset(dhaka))
        assertEquals(-1, AppPreferences().effectiveHijriOffset(dhaka))
    }

    /** IFB's official 2027 month starts: with the Bangladesh default, each date is the 1st. */
    @ParameterizedTest(name = "{0} is 1/{1}/{2}")
    @CsvSource(
        "2026-12-11, 7, 1448",
        "2027-01-10, 8, 1448",
        "2027-02-09, 9, 1448",
        "2027-03-10, 10, 1448",
        "2027-04-09, 11, 1448",
        "2027-05-08, 12, 1448",
        "2027-06-07, 1, 1449",
        "2027-07-06, 2, 1449",
        "2027-08-04, 3, 1449",
        "2027-09-03, 4, 1449",
        "2027-10-02, 5, 1449",
        "2027-11-01, 6, 1449",
        "2027-11-30, 7, 1449",
        "2027-12-30, 8, 1449",
    )
    fun `FR-CAL-03 Bangladesh default matches IFB month starts`(
        date: String,
        month: Int,
        year: Int,
    ) {
        val offset = AppPreferences().effectiveHijriOffset(dhaka).toLong()
        val hijri = HijrahDate.from(LocalDate.parse(date)).plus(offset, ChronoUnit.DAYS)
        assertEquals(1, hijri.get(ChronoField.DAY_OF_MONTH))
        assertEquals(month, hijri.get(ChronoField.MONTH_OF_YEAR))
        assertEquals(year, hijri.get(ChronoField.YEAR))
    }
}
