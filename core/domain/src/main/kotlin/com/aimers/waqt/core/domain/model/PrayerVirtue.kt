// Preferred, makruh and excuse-only parts of each prayer's window, by school (FR-PT-09).
// The rules table lives here; the instants are worked out by GetPrayerVirtuesUseCase.

package com.aimers.waqt.core.domain.model

import java.time.Instant

/** What a [VirtueMarker] means for delaying the prayer past it without an excuse. */
enum class VirtueKind {
    /** The recommended (ikhtiyar) time ends here; praying later is still fine. */
    PREFERRED_UNTIL,

    /** From here, delaying the prayer without an excuse is disliked (makruh). */
    MAKRUH_FROM,

    /** From here, only an excuse justifies the delay (Maliki/Hanbali darura); it still counts. */
    EXCUSE_ONLY_FROM,
}

/**
 * One boundary inside a prayer's window.
 * @property needsScholarReview the minutes or sun angle behind [at] are an approximation that a
 *   scholar has not confirmed yet; the UI says so in a friendly note (FR-PT-09).
 */
data class VirtueMarker(
    val kind: VirtueKind,
    val at: Instant,
    val rule: VirtueBoundary,
    val needsScholarReview: Boolean,
)

/** The markers for one prayer, earliest first; empty when the school marks no part of it. */
data class PrayerVirtue(
    val prayer: Prayer,
    val markers: List<VirtueMarker>,
) {
    /** The first marker after which delaying is makruh or excuse-only, if any. */
    val dislikedFrom: VirtueMarker? get() = markers.firstOrNull { it.kind != VirtueKind.PREFERRED_UNTIL }

    val preferredUntil: VirtueMarker? get() = markers.firstOrNull { it.kind == VirtueKind.PREFERRED_UNTIL }

    /** True when [instant] is inside the disliked part of the window ending at [windowEnd]. */
    fun isDislikedAt(
        instant: Instant,
        windowEnd: Instant,
    ): Boolean = dislikedFrom?.let { !instant.isBefore(it.at) && instant.isBefore(windowEnd) } == true
}

/**
 * How a boundary is found. Every value is worked out from that day's sun and prayer windows,
 * never stored. "Sunset" is the Maghrib start; "night" runs from Maghrib to the next Fajr.
 */
sealed interface VirtueBoundary {
    /** Sun at this altitude before sunset: the sun turning yellow (isfirar). */
    data class SunAltitudeBeforeSunset(
        val degrees: Double,
    ) : VirtueBoundary

    /** Sun this far below the horizon after sunset: the stars coming out. */
    data class SunAltitudeAfterSunset(
        val degrees: Double,
    ) : VirtueBoundary

    data class MinutesBeforeSunrise(
        val minutes: Long,
    ) : VirtueBoundary

    data class MinutesAfterSunset(
        val minutes: Long,
    ) : VirtueBoundary

    data class MinutesBeforeNextFajr(
        val minutes: Long,
    ) : VirtueBoundary

    /** A fraction of the night from Maghrib to the next Fajr, e.g. one third. */
    data class NightFraction(
        val numerator: Int,
        val denominator: Int,
    ) : VirtueBoundary

    /** When a shadow reaches twice its object (the Hanafi Asr start). */
    data object DoubleShadow : VirtueBoundary
}

/**
 * The rules, by school and prayer (FR-PT-09). Sources: Maraqi al-Falah and Deoband/Birmingham
 * fatwas (Hanafi), al-Nawawi's al-Majmu' (Shafi'i), al-Risala ch. 8 (Maliki), Hanbali fiqh
 * texts; see `.scratch/waqt-v1/issues/14-makruh-time-per-prayer-four-schools.md`.
 *
 * TODO(SRS-question): confirm with a scholar every rule built with [approx]: the minutes and
 * sun angles are approximations of "yellowing", "stars appearing", "reddening", "bright dawn"
 * and "false dawn". The app shows a friendly note on those times until this is done.
 */
object VirtueRules {
    /** Sun "yellowing" (isfirar): about 20–25 min before sunset in Bangladesh. */
    val YELLOWING = VirtueBoundary.SunAltitudeBeforeSunset(degrees = 4.0)

    /** Stars appearing / clustering after sunset. */
    val STARS = VirtueBoundary.SunAltitudeAfterSunset(degrees = -6.5)

    /**
     * Fractions of the night, counted from Maghrib to the next Fajr. TODO(SRS-question): some
     * timetables end the night at sunrise instead (about 40 min later in Dhaka in December), so
     * every Isha rule is marked approximate until a scholar confirms the definition (16 Dec 2026).
     */
    val NIGHT_THIRD = VirtueBoundary.NightFraction(1, 3)
    val NIGHT_HALF = VirtueBoundary.NightFraction(1, 2)

    /** A rule: what happens at [boundary], and whether a scholar still has to confirm it. */
    data class Rule(
        val kind: VirtueKind,
        val boundary: VirtueBoundary,
        val needsScholarReview: Boolean,
    )

    private fun exact(
        kind: VirtueKind,
        boundary: VirtueBoundary,
    ) = Rule(kind, boundary, needsScholarReview = false)

    private fun approx(
        kind: VirtueKind,
        boundary: VirtueBoundary,
    ) = Rule(kind, boundary, needsScholarReview = true)

    private val PREFERRED = VirtueKind.PREFERRED_UNTIL
    private val MAKRUH = VirtueKind.MAKRUH_FROM
    private val EXCUSE = VirtueKind.EXCUSE_ONLY_FROM

    /** "Reddening" / "bright dawn" before sunrise, and "false dawn" before Fajr. */
    private const val DAWN_MINUTES = 20L

    /** Maliki: Maghrib's one short preferred time (purify, call the adhan, pray). */
    private const val MALIKI_MAGHRIB_MINUTES = 15L

    fun rulesFor(
        madhab: Madhab,
        prayer: Prayer,
    ): List<Rule> =
        when (madhab) {
            Madhab.HANAFI -> hanafi(prayer)
            Madhab.SHAFI -> shafii(prayer)
            Madhab.MALIKI -> maliki(prayer)
            Madhab.HANBALI -> hanbali(prayer)
        }

    private fun hanafi(prayer: Prayer): List<Rule> =
        when (prayer) {
            Prayer.ASR -> listOf(approx(MAKRUH, YELLOWING))
            Prayer.MAGHRIB -> listOf(approx(MAKRUH, STARS))
            Prayer.ISHA -> listOf(approx(PREFERRED, NIGHT_THIRD), approx(MAKRUH, NIGHT_HALF))
            else -> emptyList()
        }

    private fun shafii(prayer: Prayer): List<Rule> =
        when (prayer) {
            Prayer.FAJR -> listOf(approx(MAKRUH, VirtueBoundary.MinutesBeforeSunrise(DAWN_MINUTES)))
            Prayer.ASR -> listOf(approx(MAKRUH, YELLOWING))
            Prayer.ISHA ->
                listOf(
                    approx(PREFERRED, NIGHT_THIRD),
                    approx(MAKRUH, VirtueBoundary.MinutesBeforeNextFajr(DAWN_MINUTES)),
                )
            else -> emptyList()
        }

    private fun maliki(prayer: Prayer): List<Rule> =
        when (prayer) {
            Prayer.FAJR -> listOf(approx(EXCUSE, VirtueBoundary.MinutesBeforeSunrise(DAWN_MINUTES)))
            Prayer.ASR -> listOf(exact(PREFERRED, VirtueBoundary.DoubleShadow), approx(EXCUSE, YELLOWING))
            Prayer.MAGHRIB -> listOf(approx(EXCUSE, VirtueBoundary.MinutesAfterSunset(MALIKI_MAGHRIB_MINUTES)))
            Prayer.ISHA -> listOf(approx(EXCUSE, NIGHT_THIRD))
            else -> emptyList()
        }

    private fun hanbali(prayer: Prayer): List<Rule> =
        when (prayer) {
            // The preferred time ends at the 2× shadow; excuse-only from there.
            Prayer.ASR -> listOf(exact(EXCUSE, VirtueBoundary.DoubleShadow))
            Prayer.MAGHRIB -> listOf(approx(MAKRUH, STARS))
            Prayer.ISHA -> listOf(approx(EXCUSE, NIGHT_THIRD))
            else -> emptyList()
        }
}
