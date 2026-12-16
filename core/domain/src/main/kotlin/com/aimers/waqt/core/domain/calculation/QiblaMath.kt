// Pure Qibla and compass maths (FR-QIB-01…03): great-circle bearing and distance to the Kaaba,
// wrap-safe angle arithmetic and smoothing, the "aligned" check with hysteresis, and turning a
// bearing into compass words.

package com.aimers.waqt.core.domain.calculation

import com.aimers.waqt.core.domain.model.CompassAccuracy
import com.aimers.waqt.core.domain.model.CompassPoint
import com.aimers.waqt.core.domain.model.DirectionDescription
import com.aimers.waqt.core.domain.model.Kaaba
import com.aimers.waqt.core.domain.model.QiblaDirection
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object QiblaMath {
    /** Mean Earth radius (IUGG), km. */
    private const val EARTH_RADIUS_KM = 6371.0088

    /** Closer than this, the bearing is meaningless. */
    private const val AT_KAABA_KM = 1.0

    fun qibla(
        latitude: Double,
        longitude: Double,
    ): QiblaDirection {
        val distance = distanceKm(latitude, longitude, Kaaba.LATITUDE, Kaaba.LONGITUDE)
        val bearing =
            if (distance <
                AT_KAABA_KM
            ) {
                null
            } else {
                initialBearing(latitude, longitude, Kaaba.LATITUDE, Kaaba.LONGITUDE)
            }
        return QiblaDirection(bearing, distance)
    }

    /** θ = atan2(sin Δλ · cos φ2, cos φ1 · sin φ2 − sin φ1 · cos φ2 · cos Δλ), in [0, 360). */
    fun initialBearing(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double,
    ): Double {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dLambda = Math.toRadians(lon2 - lon1)
        val y = sin(dLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
        return normalize(Math.toDegrees(atan2(y, x)))
    }

    /** Haversine great-circle distance. */
    fun distanceKm(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double,
    ): Double {
        val dPhi = Math.toRadians(lat2 - lat1)
        val dLambda = Math.toRadians(lon2 - lon1)
        val a = sin(dPhi / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLambda / 2).pow(2)
        return 2 * EARTH_RADIUS_KM * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    fun normalize(degrees: Double): Double = ((degrees % 360) + 360) % 360

    fun normalize(degrees: Float): Float = ((degrees % 360) + 360) % 360

    /** Shortest signed turn from [from] to [to], in (−180, 180]. */
    fun delta(
        from: Float,
        to: Float,
    ): Float {
        val d = normalize(to - from)
        return if (d > 180f) d - 360f else d
    }

    /** Low-pass filter on the wrap-safe delta (PLAN: α ≈ 0.15), so 359° → 1° moves 2°, not 358°. */
    fun smooth(
        previous: Float?,
        next: Float,
        alpha: Float = SMOOTHING_ALPHA,
    ): Float = if (previous == null) normalize(next) else normalize(previous + alpha * delta(previous, next))

    const val SMOOTHING_ALPHA = 0.15f

    /**
     * Describes a bearing: within 5° of a cardinal → that cardinal; up to 22.5° off → the cardinal
     * "slightly" towards the next one; otherwise the intercardinal (NE, SE, SW, NW).
     */
    fun describe(bearing: Double): DirectionDescription {
        val b = normalize(bearing)
        val cardinals =
            listOf(
                0.0 to CompassPoint.N,
                90.0 to CompassPoint.E,
                180.0 to CompassPoint.S,
                270.0 to CompassPoint.W,
                360.0 to CompassPoint.N,
            )
        val (center, cardinal) = cardinals.minBy { abs(b - it.first) }
        val off = b - center
        return when {
            abs(off) < SLIGHT_DEGREES -> DirectionDescription(cardinal)
            abs(off) <= CARDINAL_SPAN -> {
                val index = CompassPoint.entries.indexOf(cardinal)
                // Leans towards the neighbouring cardinal: +off is clockwise.
                val lean = CompassPoint.entries[(index + if (off > 0) 2 else 6) % 8]
                DirectionDescription(cardinal, lean)
            }
            else -> DirectionDescription(CompassPoint.entries[((b + 22.5) / 45).toInt() % 8])
        }
    }

    private const val SLIGHT_DEGREES = 5.0
    private const val CARDINAL_SPAN = 22.5
}

/** How well the phone points at the Qibla (FR-QIB-03). */
enum class Alignment {
    /** Within ±3° on a high-accuracy compass: "Facing the Qibla", colour and haptic tick. */
    ALIGNED,

    /** Within ±10° on a medium- or high-accuracy compass: "Roughly facing", no tick. */
    ROUGHLY,
    NOT_ALIGNED,
}

/**
 * "Facing the Qibla" with hysteresis (FR-QIB-03): becomes aligned within [enterDegrees] and only
 * stops beyond [exitDegrees], so the haptic tick doesn't stutter at the boundary. Phone compasses
 * at medium accuracy are only good to about ±10–15°, so the strict ±3° claim needs HIGH accuracy;
 * medium accuracy can at most say "roughly facing" within [roughDegrees] (owner decision D7).
 * A reading that needs calibration is never aligned (FR-QIB-05).
 */
class AlignmentTracker(
    private val enterDegrees: Float = 3f,
    private val exitDegrees: Float = 4f,
    private val roughDegrees: Float = 10f,
) {
    var alignment: Alignment = Alignment.NOT_ALIGNED
        private set

    val aligned: Boolean get() = alignment == Alignment.ALIGNED

    /** @return true if [aligned] changed on this reading (the haptic tick follows it). */
    fun update(
        heading: Float,
        bearing: Float,
        accuracy: CompassAccuracy = CompassAccuracy.HIGH,
    ): Boolean {
        val off = abs(QiblaMath.delta(heading, bearing))
        val wasAligned = aligned
        val strictLimit = if (wasAligned) exitDegrees else enterDegrees
        alignment =
            when {
                accuracy == CompassAccuracy.HIGH && off <= strictLimit -> Alignment.ALIGNED
                (accuracy == CompassAccuracy.HIGH || accuracy == CompassAccuracy.MEDIUM) && off <= roughDegrees ->
                    Alignment.ROUGHLY
                else -> Alignment.NOT_ALIGNED
            }
        return aligned != wasAligned
    }
}
