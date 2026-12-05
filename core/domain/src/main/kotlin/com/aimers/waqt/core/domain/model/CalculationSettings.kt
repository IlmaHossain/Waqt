// Settings that change how prayer times are calculated: method, madhab, high-latitude
// rule, manual per-prayer adjustments and custom angles (FR-PT-02…05).

package com.aimers.waqt.core.domain.model

/** Asr juristic method (FR-PT-03). */
enum class Madhab {
    /** Shadow length = 2× object height. */
    HANAFI,

    /** Shafi'i / Maliki / Hanbali: shadow length = 1× object height. */
    SHAFI,
}

/** Calculation methods (FR-PT-02). [CUSTOM] uses [CalculationSettings.customFajrAngle] and [CalculationSettings.customIshaAngle]. */
enum class CalculationMethod {
    KARACHI,
    MUSLIM_WORLD_LEAGUE,
    NORTH_AMERICA,
    UMM_AL_QURA,
    EGYPTIAN,
    DUBAI,
    QATAR,
    KUWAIT,
    SINGAPORE,
    TURKEY,
    MOONSIGHTING_COMMITTEE,
    CUSTOM,
}

/** Rule that bounds Fajr and Isha at high latitudes (FR-PT-04). */
enum class HighLatitudeRule {
    MIDDLE_OF_THE_NIGHT,
    SEVENTH_OF_THE_NIGHT,
    TWILIGHT_ANGLE,
    ;

    companion object {
        /** Latitude (absolute, either hemisphere) above which the automatic rule switches (FR-PT-04). */
        const val AUTO_THRESHOLD_LATITUDE = 48.0

        /** Rule used when the user has not chosen one. */
        fun automaticFor(latitude: Double): HighLatitudeRule =
            if (kotlin.math.abs(latitude) > AUTO_THRESHOLD_LATITUDE) SEVENTH_OF_THE_NIGHT else MIDDLE_OF_THE_NIGHT
    }
}

/**
 * Everything that changes how prayer times are calculated.
 *
 * Defaults match Bangladesh: Karachi (18°/18°), Hanafi.
 *
 * @property highLatitudeRule `null` means automatic by latitude (FR-PT-04).
 * @property adjustmentsMinutes manual per-prayer offset, −30…+30 minutes (FR-PT-05).
 */
data class CalculationSettings(
    val method: CalculationMethod = CalculationMethod.KARACHI,
    val madhab: Madhab = Madhab.HANAFI,
    val highLatitudeRule: HighLatitudeRule? = null,
    val adjustmentsMinutes: Map<Prayer, Int> = emptyMap(),
    val customFajrAngle: Double = 18.0,
    val customIshaAngle: Double = 18.0,
) {
    init {
        adjustmentsMinutes.forEach { (prayer, minutes) ->
            require(minutes in ADJUSTMENT_RANGE) { "Adjustment for $prayer must be in $ADJUSTMENT_RANGE, was $minutes" }
        }
        require(customFajrAngle in ANGLE_RANGE) { "Fajr angle must be in $ANGLE_RANGE" }
        require(customIshaAngle in ANGLE_RANGE) { "Isha angle must be in $ANGLE_RANGE" }
    }

    fun adjustmentFor(prayer: Prayer): Int = adjustmentsMinutes[prayer] ?: 0

    companion object {
        val ADJUSTMENT_RANGE = -30..30
        val ANGLE_RANGE = 10.0..25.0
    }
}
