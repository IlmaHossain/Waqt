// Qibla models (FR-QIB-01…05): the Kaaba's position, the direction and distance from a place,
// compass readings and accuracy, and a plain-language description of a bearing.

package com.aimers.waqt.core.domain.model

object Kaaba {
    const val LATITUDE = 21.4225
    const val LONGITUDE = 39.8262
}

/**
 * @property bearingDegrees great-circle initial bearing from true north, in [0, 360); `null` at
 *   the Kaaba itself, where the direction is undefined.
 */
data class QiblaDirection(
    val bearingDegrees: Double?,
    val distanceKm: Double,
)

enum class CompassAccuracy { HIGH, MEDIUM, LOW, UNRELIABLE }

/** One reading from the phone's orientation sensor, relative to magnetic north. */
data class CompassReading(
    val magneticAzimuthDegrees: Float,
    val accuracy: CompassAccuracy,
)

/** Smoothed heading relative to true north (magnetic + declination). */
data class CompassHeading(
    val trueDegrees: Float,
    val accuracy: CompassAccuracy,
)

/** The eight compass points used to describe a bearing. */
enum class CompassPoint { N, NE, E, SE, S, SW, W, NW }

/**
 * "West, slightly north": [main] point, and the cardinal it leans towards when it is between
 * 5° and 22.5° off a cardinal point.
 */
data class DirectionDescription(
    val main: CompassPoint,
    val leaningTo: CompassPoint? = null,
)
