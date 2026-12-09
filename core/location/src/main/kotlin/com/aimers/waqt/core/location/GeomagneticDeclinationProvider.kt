// DeclinationProvider from Android's built-in World Magnetic Model (GeomagneticField), so the
// compass points to true north rather than magnetic north (FR-QIB-02).

package com.aimers.waqt.core.location

import android.hardware.GeomagneticField
import com.aimers.waqt.core.domain.repository.DeclinationProvider
import java.time.Instant
import javax.inject.Inject

class GeomagneticDeclinationProvider
    @Inject
    constructor() : DeclinationProvider {
        override fun declinationDegrees(
            latitude: Double,
            longitude: Double,
            at: Instant,
        ): Float = GeomagneticField(latitude.toFloat(), longitude.toFloat(), 0f, at.toEpochMilli()).declination
    }
