// The place prayer times are calculated for: coordinates, that place's own time zone
// (used for all time maths, FR-PT-07), its English/Bangla name and country (FR-LOC-03).

package com.aimers.waqt.core.domain.model

import java.time.ZoneId

/**
 * A name in English and, when known, Bangla. [bn] falls back to [en] for places the
 * offline city index has no Bangla name for.
 */
data class LocalizedName(
    val en: String,
    val bn: String? = null,
) {
    fun forLanguage(language: AppLanguage): String =
        when (language) {
            AppLanguage.ENGLISH -> en
            AppLanguage.BANGLA -> bn ?: en
        }
}

/**
 * A place to calculate prayer times for. [zoneId] is the location's own time zone,
 * which is used for all prayer-time maths instead of the device zone (FR-PT-07).
 *
 * @property countryCode ISO 3166-1 alpha-2 (e.g. "BD"); drives the recommended method (FR-ONB-03).
 */
data class GeoLocation(
    val latitude: Double,
    val longitude: Double,
    val zoneId: ZoneId,
    val name: LocalizedName? = null,
    val countryCode: String? = null,
) {
    init {
        require(latitude in -90.0..90.0) { "Latitude must be in -90..90, was $latitude" }
        require(longitude in -180.0..180.0) { "Longitude must be in -180..180, was $longitude" }
    }
}

/** How the current location was chosen. */
enum class LocationMode {
    /** From the device's approximate location (FR-LOC-01). */
    GPS,

    /** Picked by the user from the offline city search (FR-LOC-02). */
    MANUAL,
}
