// Tests the calendar and monthly timetable use cases: Hijri dates in the month grid with the
// offset (FR-CAL-01, FR-CAL-03), the Saturday-first layout, events once per Hijri year
// (FR-CAL-05), headers spanning two Hijri years, and a month of prayer times equal to day-by-day
// calculation (FR-HOME-06).

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.DHAKA
import com.aimers.waqt.core.domain.KARACHI_HANAFI
import com.aimers.waqt.core.domain.calculation.AdhanPrayerTimeCalculator
import com.aimers.waqt.core.domain.getPrayerTimesForDate
import com.aimers.waqt.core.domain.model.HijriDate
import com.aimers.waqt.core.domain.model.IslamicEvent
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class CalendarUseCasesTest {
    private val calendar = GetMonthCalendarUseCase()

    @Test
    fun `FR-CAL-01 December 2026 maps 3 December to 23 Jumada al-Akhirah and starts on a Tuesday`() {
        val month = calendar(YearMonth.of(2026, 12), hijriOffsetDays = 0)

        assertEquals(31, month.days.size)
        assertEquals(HijriDate(1448, 6, 23), month.days[2].hijri)
        // 1 Dec 2026 is a Tuesday: Sat, Sun, Mon are blank in a Saturday-first week.
        assertEquals(3, month.leadingBlanks)
        assertTrue(month.days[3].isFriday)
    }

    @Test
    fun `FR-CAL-03 the offset shifts every Hijri date`() {
        val plain = calendar(YearMonth.of(2026, 12), 0).days.map { it.hijri }
        val minusOne = calendar(YearMonth.of(2026, 12), -1).days.map { it.hijri }
        assertEquals(plain.dropLast(1), minusOne.drop(1))
        assertNotEquals(plain, minusOne)
    }

    @Test
    fun `week start can be Monday`() {
        assertEquals(1, calendar(YearMonth.of(2026, 12), 0, DayOfWeek.MONDAY).leadingBlanks)
    }

    @Test
    fun `FR-CAL-05 every event appears exactly once in a Hijri year`() {
        val start = LocalDate.of(2026, 6, 16) // ≈ 1 Muharram 1448
        val days = (0L until 360).map { start.plusDays(it) }
        val events = days.mapNotNull { hijriFor(it, 0) }.filter { it.year == 1448 }.flatMap { IslamicEvent.on(it) }
        IslamicEvent.entries.forEach { e -> assertEquals(1, events.count { it == e }, "$e") }
    }

    @Test
    fun `the header can span two Hijri years`() {
        // Find a Gregorian month that contains both Dhu al-Hijjah and Muharram.
        val month =
            (0L..24)
                .map { YearMonth.of(2026, 1).plusMonths(it) }
                .map { calendar(it, 0) }
                .first { it.firstHijri?.month == 12 && it.lastHijri?.month == 1 }
        assertEquals(month.firstHijri!!.year + 1, month.lastHijri!!.year)
    }

    @Test
    fun `upcoming events come in date order from the given day`() {
        val events = GetUpcomingEventsUseCase()(LocalDate.of(2026, 12, 3), 0, count = 3)
        assertEquals(3, events.size)
        assertEquals(events.sortedBy { it.date }, events)
        assertEquals(IslamicEvent.SACRED_MONTH_RAJAB, events.first().event)
        assertTrue(events.first().date.isAfter(LocalDate.of(2026, 12, 3)))
    }

    @Test
    fun `dates outside the Umm al-Qura table have no Hijri date instead of crashing`() {
        assertEquals(null, hijriFor(LocalDate.of(2300, 1, 1), 0))
    }

    @Test
    fun `FR-HOME-06 a month of times equals day-by-day calculation`() {
        val month =
            GetMonthPrayerTimesUseCase(AdhanPrayerTimeCalculator())(YearMonth.of(2026, 12), DHAKA, KARACHI_HANAFI)
        val single = getPrayerTimesForDate()
        assertEquals(31, month.size)
        month.forEach { day -> assertEquals(single(day.date, DHAKA, KARACHI_HANAFI), day) }
    }
}
