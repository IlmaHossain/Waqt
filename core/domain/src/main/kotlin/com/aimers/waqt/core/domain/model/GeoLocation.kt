// The place prayer times are calculated for: coordinates plus that place's own time zone,
// which is used for all time maths (FR-PT-07).

package com.aimers.waqt.core.domain.model

import java.time.ZoneId

/**
 * A place to calculate prayer times for. [zoneId] is the location's own time zone,
 * which is used for all prayer-time maths instead of the device zone (FR-PT-07).
 */
data class GeoLocation(
    val latitude: Double,
    val longitude: Double,
    val zoneId: ZoneId,
    val name: String? = null,
) {
    init {
        require(latitude in -90.0..90.0) { "Latitude must be in -90..90, was $latitude" }
        require(longitude in -180.0..180.0) { "Longitude must be in -180..180, was $longitude" }
    }
}
