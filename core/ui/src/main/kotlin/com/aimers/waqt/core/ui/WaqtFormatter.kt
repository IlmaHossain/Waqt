// Formats times, dates, Hijri dates, countdowns and numbers for the current UI language
// (FR-LANG-02, FR-LANG-03). Pure Kotlin: every word comes in through FormatterLabels (read
// from string resources by rememberWaqtFormatter), so it is unit-tested on the JVM.

package com.aimers.waqt.core.ui

import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.DayPart
import com.aimers.waqt.core.domain.model.HijriDate
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

/** Words the formatter needs, in the UI language. Lists are in calendar order. */
data class FormatterLabels(
    val am: String,
    val pm: String,
    val dayParts: DayPartLabels,
    val gregorianMonths: List<String>,
    /** Monday first, matching java.time.DayOfWeek. */
    val weekdays: List<String>,
    val hijriMonths: List<String>,
    val hijriEra: String,
) {
    init {
        require(gregorianMonths.size == 12 && hijriMonths.size == 12) { "Need 12 month names" }
        require(weekdays.size == 7) { "Need 7 weekday names" }
    }
}

/** Bangla day-part words (FR-LANG-03); empty in English. */
data class DayPartLabels(
    val dawn: String,
    val morning: String,
    val noon: String,
    val afternoon: String,
    val evening: String,
    val night: String,
)

/**
 * Which part of the day an instant falls in, from that date's prayer times at the user's
 * location (FR-LANG-03); `null` when unknown (no location yet, or no times that day).
 */
fun interface DayPartSource {
    fun dayPartAt(
        instant: Instant,
        zone: ZoneId,
    ): DayPart?
}

class WaqtFormatter(
    val language: AppLanguage,
    private val labels: FormatterLabels,
    /** Prayer-based day parts; without it, or when it has no answer, clock hours are used. */
    private val dayParts: DayPartSource? = null,
) {
    /** "5:03 AM" in English, "ভোর ৫:০৩" in Bangla, where ভোর follows that day's prayer times. */
    fun time(
        instant: Instant,
        zone: ZoneId,
    ): String {
        val local = instant.atZone(zone).toLocalTime()
        if (language != AppLanguage.BANGLA) return time(local)
        val word = dayParts?.dayPartAt(instant, zone)?.let(::label) ?: dayPart(local)
        return "$word ${digits(clockDigits(local))}"
    }

    fun time(time: LocalTime): String {
        val clock = clockDigits(time)
        return when (language) {
            AppLanguage.ENGLISH -> "$clock ${if (time.hour < NOON_HOUR) labels.am else labels.pm}"
            AppLanguage.BANGLA -> "${dayPart(time)} ${digits(clock)}"
        }
    }

    /** "5:03" / "৫:০৩" without AM/PM or day part, for compact tables. */
    fun timeShort(
        instant: Instant,
        zone: ZoneId,
    ): String = digits(clockDigits(instant.atZone(zone).toLocalTime()))

    /** "Thursday, 3 December 2026" / "বৃহস্পতিবার, ৩ ডিসেম্বর ২০২৬". */
    fun gregorianDate(date: LocalDate): String {
        val weekday = labels.weekdays[date.dayOfWeek.value - 1]
        val month = labels.gregorianMonths[date.monthValue - 1]
        return digits("$weekday, ${date.dayOfMonth} $month ${date.year}")
    }

    /** "23 Jumada al-Akhirah 1448 AH" / "২৩ জমাদিউস সানি ১৪৪৮ হিজরি". */
    fun hijriDate(date: HijriDate): String =
        digits("${date.day} ${labels.hijriMonths[date.month - 1]} ${date.year} ${labels.hijriEra}")

    /** "December 2026" / "ডিসেম্বর ২০২৬". */
    fun monthYear(month: YearMonth): String = digits("${labels.gregorianMonths[month.monthValue - 1]} ${month.year}")

    fun hijriMonthName(month: Int): String = labels.hijriMonths[month - 1]

    val hijriEra: String get() = labels.hijriEra

    /** Hours and minutes left, "HH:MM" (seconds rounded up so it never shows 00:00 early). */
    fun countdown(duration: Duration): String {
        val totalMinutes = (duration.seconds + SECONDS_PER_MINUTE - 1).coerceAtLeast(0) / SECONDS_PER_MINUTE
        return digits("%02d:%02d".format(Locale.ROOT, totalMinutes / MINUTES_PER_HOUR, totalMinutes % MINUTES_PER_HOUR))
    }

    fun number(value: Int): String = digits(value.toString())

    /** Signed number such as "+2" / "−১", using a true minus sign. */
    fun signedNumber(value: Int): String =
        when {
            value > 0 -> "+${number(value)}"
            value < 0 -> "−${number(-value)}"
            else -> number(0)
        }

    /** Replaces ASCII digits with Bangla digits in Bangla mode. */
    fun digits(text: String): String =
        when (language) {
            AppLanguage.ENGLISH -> text
            AppLanguage.BANGLA ->
                buildString(text.length) {
                    text.forEach { c -> append(if (c in '0'..'9') BANGLA_DIGITS[c - '0'] else c) }
                }
        }

    /** Country name for an ISO code in the UI language ("Bangladesh" / "বাংলাদেশ"). */
    fun countryName(countryCode: String): String {
        val uiLocale =
            when (language) {
                AppLanguage.ENGLISH -> Locale.ENGLISH
                AppLanguage.BANGLA -> Locale.forLanguageTag("bn")
            }
        return Locale
            .Builder()
            .setRegion(countryCode)
            .build()
            .getDisplayCountry(uiLocale)
            .ifBlank { countryCode }
    }

    private fun clockDigits(time: LocalTime): String {
        val hour12 = (time.hour % HOURS_PER_HALF_DAY).let { if (it == 0) HOURS_PER_HALF_DAY else it }
        return "%d:%02d".format(Locale.ROOT, hour12, time.minute)
    }

    private fun label(part: DayPart): String =
        when (part) {
            DayPart.DAWN -> labels.dayParts.dawn
            DayPart.MORNING -> labels.dayParts.morning
            DayPart.NOON -> labels.dayParts.noon
            DayPart.AFTERNOON -> labels.dayParts.afternoon
            DayPart.EVENING -> labels.dayParts.evening
            DayPart.NIGHT -> labels.dayParts.night
        }

    /**
     * Fallback Bangla day part by clock hour, for a bare clock time (no date) or when the prayer
     * times aren't known. Normal times use [DayPartSource] (prayer-based, decided 16 Dec 2026).
     */
    private fun dayPart(time: LocalTime): String {
        val minutes = time.hour * MINUTES_PER_HOUR + time.minute
        return when {
            minutes < 3 * MINUTES_PER_HOUR -> labels.dayParts.night
            minutes < 6 * MINUTES_PER_HOUR -> labels.dayParts.dawn
            minutes < 11 * MINUTES_PER_HOUR + 30 -> labels.dayParts.morning
            minutes < 15 * MINUTES_PER_HOUR -> labels.dayParts.noon
            minutes < 17 * MINUTES_PER_HOUR -> labels.dayParts.afternoon
            minutes < 20 * MINUTES_PER_HOUR -> labels.dayParts.evening
            else -> labels.dayParts.night
        }
    }

    private companion object {
        const val BANGLA_DIGITS = "০১২৩৪৫৬৭৮৯"
        const val NOON_HOUR = 12
        const val HOURS_PER_HALF_DAY = 12
        const val MINUTES_PER_HOUR = 60
        const val SECONDS_PER_MINUTE = 60L
    }
}
