// Pure helper shared by GetNextPrayerUseCase and ObserveTodayUseCase: given prayer windows
// around "now", find the current obligatory prayer, the next one and the time left.

package com.aimers.waqt.core.domain.usecase

import com.aimers.waqt.core.domain.model.PrayerMoment
import com.aimers.waqt.core.domain.model.PrayerWindow
import java.time.Duration
import java.time.Instant

/**
 * @param windows windows covering yesterday, today and tomorrow, in order. Sunrise is ignored:
 *   it is never "current" and never "next".
 */
internal fun prayerMomentAt(
    now: Instant,
    windows: List<PrayerWindow>,
): PrayerMoment {
    val obligatory = windows.filter { it.prayer.isObligatory }
    val current = obligatory.lastOrNull { now in it }
    val next = obligatory.first { it.start.isAfter(now) }
    return PrayerMoment(current = current, next = next, timeUntilNext = Duration.between(now, next.start))
}
