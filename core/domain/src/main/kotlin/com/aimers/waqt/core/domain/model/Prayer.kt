// The six daily times (Fajr, Sunrise, Dhuhr, Asr, Maghrib, Isha) and which of them are
// obligatory prayers. Sunrise only marks the end of Fajr.

package com.aimers.waqt.core.domain.model

import androidx.annotation.Keep

/** The six daily times. [SUNRISE] is not a prayer; it marks the end of Fajr. */
@Keep
enum class Prayer {
    FAJR,
    SUNRISE,
    DHUHR,
    ASR,
    MAGHRIB,
    ISHA,
    ;

    val isObligatory: Boolean get() = this != SUNRISE

    companion object {
        /** The five obligatory prayers, in daily order. */
        val obligatory: List<Prayer> = entries.filter { it.isObligatory }
    }
}
