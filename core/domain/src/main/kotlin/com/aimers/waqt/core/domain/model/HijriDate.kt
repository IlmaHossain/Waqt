// A date in the Hijri calendar (Umm al-Qura via java.time.chrono.HijrahDate plus the
// user's offset). Month is 1…12; names come from string resources in the UI layer.

package com.aimers.waqt.core.domain.model

data class HijriDate(
    val year: Int,
    val month: Int,
    val day: Int,
) {
    init {
        require(month in 1..12) { "month must be 1..12" }
        require(day in 1..30) { "day must be 1..30" }
    }
}
