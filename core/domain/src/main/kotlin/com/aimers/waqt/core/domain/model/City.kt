// A row from the bundled offline city index (GeoNames), used by city search and to turn
// GPS coordinates into a named place with a time zone (FR-LOC-01…03).

package com.aimers.waqt.core.domain.model

import java.time.ZoneId

/**
 * @property region first-level region, e.g. "Chattogram Division", shown under the name.
 */
data class City(
    val id: Long,
    val name: LocalizedName,
    val region: LocalizedName?,
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val zoneId: ZoneId,
) {
    fun toGeoLocation(): GeoLocation =
        GeoLocation(
            latitude = latitude,
            longitude = longitude,
            zoneId = zoneId,
            name = name,
            countryCode = countryCode,
        )
}
