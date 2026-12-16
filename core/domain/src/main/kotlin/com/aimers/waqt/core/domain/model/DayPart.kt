// The part of the day a time falls in, for the Bangla day-part words (FR-LANG-03). Each part
// starts at a prayer time: ভোর at Fajr, সকাল at sunrise, দুপুর at Dhuhr, বিকাল at Asr, সন্ধ্যা at
// Maghrib and রাত at Isha (owner decision D8, 16 Dec 2026).

package com.aimers.waqt.core.domain.model

import java.time.Instant

/** In day order; each part begins at [startsAt] and lasts until the next part's prayer. */
enum class DayPart(
    val startsAt: Prayer,
) {
    DAWN(Prayer.FAJR),
    MORNING(Prayer.SUNRISE),
    NOON(Prayer.DHUHR),
    AFTERNOON(Prayer.ASR),
    EVENING(Prayer.MAGHRIB),
    NIGHT(Prayer.ISHA),
    ;

    companion object {
        /**
         * The part of the day [instant] falls in, given the prayer windows of its local date at
         * the location. Before that day's Fajr it is still last night's Isha: [NIGHT].
         */
        fun at(
            instant: Instant,
            times: DailyPrayerTimes,
        ): DayPart = entries.lastOrNull { !instant.isBefore(times[it.startsAt].start) } ?: NIGHT
    }
}
