// Tests the English/Bangla formatter: Bangla digits, day-part words pinned to the samples
// in HomeBangla.png (FR-LANG-02, FR-LANG-03), 12-hour times, dates, Hijri dates and countdowns.

package com.aimers.waqt.core.ui

import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.HijriDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

class WaqtFormatterTest {
    private val english =
        WaqtFormatter(
            AppLanguage.ENGLISH,
            FormatterLabels(
                am = "AM",
                pm = "PM",
                dayParts = DayPartLabels("", "", "", "", "", ""),
                gregorianMonths =
                    listOf(
                        "January",
                        "February",
                        "March",
                        "April",
                        "May",
                        "June",
                        "July",
                        "August",
                        "September",
                        "October",
                        "November",
                        "December",
                    ),
                weekdays = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"),
                hijriMonths = (1..12).map { if (it == 6) "Jumada al-Akhirah" else "M$it" },
                hijriEra = "AH",
            ),
        )

    private val bangla =
        WaqtFormatter(
            AppLanguage.BANGLA,
            FormatterLabels(
                am = "",
                pm = "",
                dayParts = DayPartLabels("ভোর", "সকাল", "দুপুর", "বিকাল", "সন্ধ্যা", "রাত"),
                gregorianMonths = (1..12).map { if (it == 12) "ডিসেম্বর" else "m$it" },
                weekdays = listOf("সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার", "রবিবার"),
                hijriMonths = (1..12).map { if (it == 6) "জমাদিউস সানি" else "h$it" },
                hijriEra = "হিজরি",
            ),
        )

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource(
        // Every time shown in HomeBangla.png
        "05:03, ভোর ৫:০৩",
        "06:22, সকাল ৬:২২",
        "11:50, দুপুর ১১:৫০",
        "15:36, বিকাল ৩:৩৬",
        "17:13, সন্ধ্যা ৫:১৩",
        "18:32, সন্ধ্যা ৬:৩২",
        "05:04, ভোর ৫:০৪",
        // Summer extremes: early Fajr and late Isha
        "03:45, ভোর ৩:৪৫",
        "20:15, রাত ৮:১৫",
        "00:30, রাত ১২:৩০",
    )
    fun `FR-LANG-03 Bangla times use day-part words and Bangla digits`(
        time: String,
        expected: String,
    ) {
        assertEquals(expected, bangla.time(LocalTime.parse(time)))
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource("05:03, 5:03 AM", "11:50, 11:50 AM", "12:05, 12:05 PM", "15:36, 3:36 PM", "00:30, 12:30 AM")
    fun `English times use 12-hour clock with AM and PM`(
        time: String,
        expected: String,
    ) {
        assertEquals(expected, english.time(LocalTime.parse(time)))
    }

    @Test
    fun `FR-HOME-02 Gregorian and Hijri dates in both languages`() {
        val date = LocalDate.of(2026, 12, 3)
        assertEquals("Thursday, 3 December 2026", english.gregorianDate(date))
        assertEquals("বৃহস্পতিবার, ৩ ডিসেম্বর ২০২৬", bangla.gregorianDate(date))
        assertEquals("23 Jumada al-Akhirah 1448 AH", english.hijriDate(HijriDate(1448, 6, 23)))
        assertEquals("২৩ জমাদিউস সানি ১৪৪৮ হিজরি", bangla.hijriDate(HijriDate(1448, 6, 23)))
    }

    @Test
    fun `countdown shows hours and minutes, rounding seconds up`() {
        assertEquals("00:24", english.countdown(Duration.ofMinutes(23).plusSeconds(10)))
        assertEquals("02:05", english.countdown(Duration.ofMinutes(125)))
        assertEquals("০০:২৪", bangla.countdown(Duration.ofMinutes(24)))
        assertEquals("00:00", english.countdown(Duration.ZERO))
    }

    @Test
    fun `FR-LANG-02 digits and signed numbers`() {
        assertEquals("০১২৩৪৫৬৭৮৯", bangla.digits("0123456789"))
        assertEquals("−১", bangla.signedNumber(-1))
        assertEquals("+2", english.signedNumber(2))
        assertEquals("0", english.signedNumber(0))
    }

    @Test
    fun `country names follow the UI language`() {
        assertEquals("Bangladesh", english.countryName("BD"))
        assertEquals("বাংলাদেশ", bangla.countryName("BD"))
    }
}
