// Tests Qibla and compass maths (FR-QIB-01…03, NFR-02 ±0.5°): bearings and distances against an
// independent calculation (tools/qibla.py), geometric invariants, wrap-safe smoothing, the
// aligned hysteresis and the compass-words description.

package com.aimers.waqt.core.domain.calculation

import com.aimers.waqt.core.domain.model.CompassAccuracy
import com.aimers.waqt.core.domain.model.CompassPoint
import com.aimers.waqt.core.domain.model.DirectionDescription
import com.aimers.waqt.core.domain.model.Kaaba
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.math.abs

class QiblaMathTest {
    @ParameterizedTest(name = "{0}")
    @CsvSource(
        // From tools/qibla.py: place, lat, lon, bearing°, distance km
        "Dhaka, 23.8103, 90.4125, 277.57, 5172",
        "London, 51.5074, -0.1278, 118.99, 4794",
        "New York, 40.7128, -74.006, 58.48, 10306",
        "Auckland, -36.8485, 174.7633, 261.20, 15365",
        "Honolulu, 21.3069, -157.8583, 336.89, 14891",
        "Cape Town, -33.9249, 18.4241, 23.35, 6558",
        "Jakarta, -6.2088, 106.8456, 295.15, 7920",
    )
    fun `FR-QIB-01 NFR-02 bearing within 0,5 degree and distance within 1 km`(
        place: String,
        lat: Double,
        lon: Double,
        bearing: Double,
        km: Double,
    ) {
        val q = QiblaMath.qibla(lat, lon)
        assertTrue(abs(q.bearingDegrees!! - bearing) <= 0.5, "$place bearing ${q.bearingDegrees}")
        assertTrue(abs(q.distanceKm - km) <= 1.0, "$place distance ${q.distanceKm}")
    }

    @Test
    fun `due north of Makkah points south, due south points north`() {
        assertEquals(180.0, QiblaMath.qibla(40.0, Kaaba.LONGITUDE).bearingDegrees!!, 1e-6)
        assertEquals(0.0, QiblaMath.qibla(0.0, Kaaba.LONGITUDE).bearingDegrees!!, 1e-6)
    }

    @Test
    fun `at the Kaaba the bearing is undefined`() {
        val q = QiblaMath.qibla(Kaaba.LATITUDE, Kaaba.LONGITUDE)
        assertNull(q.bearingDegrees)
        assertTrue(q.distanceKm < 1.0)
    }

    @Test
    fun `angles wrap - delta is the shortest turn`() {
        assertEquals(2f, QiblaMath.delta(359f, 1f), 1e-4f)
        assertEquals(-2f, QiblaMath.delta(1f, 359f), 1e-4f)
        assertEquals(180f, QiblaMath.delta(0f, 180f), 1e-4f)
        assertEquals(0f, QiblaMath.normalize(360f), 1e-4f)
        assertEquals(350.0, QiblaMath.normalize(-10.0), 1e-9)
    }

    @Test
    fun `smoothing across north moves a little, never the long way round`() {
        val next = QiblaMath.smooth(359f, 1f, alpha = 0.5f)
        assertEquals(0f, next, 1e-4f)
        val far = QiblaMath.smooth(10f, 350f, alpha = 0.5f)
        assertEquals(0f, far, 1e-4f)
    }

    @Test
    fun `FR-QIB-03 aligned enters at 3 degrees and leaves only beyond 4`() {
        val tracker = AlignmentTracker()
        assertFalse(tracker.aligned)
        assertFalse(tracker.update(heading = 274.9f, bearing = 278f)) // 3.1° off: not yet
        assertFalse(tracker.aligned)
        assertTrue(tracker.update(heading = 275.5f, bearing = 278f)) // 2.5° off: enter
        assertTrue(tracker.aligned)
        assertFalse(tracker.update(heading = 274.5f, bearing = 278f)) // 3.5°: stays aligned
        assertTrue(tracker.aligned)
        assertTrue(tracker.update(heading = 273.5f, bearing = 278f)) // 4.5°: leave
        assertFalse(tracker.aligned)
    }

    @Test
    fun `alignment works across north`() {
        val tracker = AlignmentTracker()
        tracker.update(heading = 358.5f, bearing = 0.5f)
        assertTrue(tracker.aligned)
    }

    @ParameterizedTest(name = "{0}° → {1} {2}")
    @CsvSource(
        "278, W, N",
        "270, W, ",
        "262, W, S",
        "3, N, ",
        "357, N, ",
        "350, N, W",
        "10, N, E",
        "45, NE, ",
        "119, SE, ",
        "58, NE, ",
        "100, E, S",
        "190, S, W",
    )
    fun `bearings in compass words`(
        bearing: Double,
        main: CompassPoint,
        lean: CompassPoint?,
    ) {
        assertEquals(DirectionDescription(main, lean), QiblaMath.describe(bearing))
    }

    @Test
    fun `FR-QIB-05 a reading that needs calibration never aligns`() {
        val tracker = AlignmentTracker()
        assertEquals(false, tracker.update(278f, 278f, CompassAccuracy.LOW))
        assertEquals(Alignment.NOT_ALIGNED, tracker.alignment)
        assertEquals(true, tracker.update(278f, 278f, CompassAccuracy.HIGH))
        assertEquals(true, tracker.update(278f, 278f, CompassAccuracy.UNRELIABLE))
        assertEquals(Alignment.NOT_ALIGNED, tracker.alignment)
    }

    @Test
    fun `FR-QIB-03 D7 medium accuracy says roughly facing within 10 degrees, never aligned`() {
        val tracker = AlignmentTracker()
        assertEquals(false, tracker.update(278f, 278f, CompassAccuracy.MEDIUM), "no tick at medium")
        assertEquals(Alignment.ROUGHLY, tracker.alignment)
        tracker.update(270f, 278f, CompassAccuracy.MEDIUM)
        assertEquals(Alignment.ROUGHLY, tracker.alignment, "8° off")
        tracker.update(266f, 278f, CompassAccuracy.MEDIUM)
        assertEquals(Alignment.NOT_ALIGNED, tracker.alignment, "12° off")
    }

    @Test
    fun `FR-QIB-03 D7 high accuracy - aligned within 3 degrees, roughly within 10, ticks only on aligning`() {
        val tracker = AlignmentTracker()
        assertEquals(false, tracker.update(272f, 278f, CompassAccuracy.HIGH))
        assertEquals(Alignment.ROUGHLY, tracker.alignment)
        assertEquals(true, tracker.update(276f, 278f, CompassAccuracy.HIGH))
        assertEquals(Alignment.ALIGNED, tracker.alignment)
        assertEquals(true, tracker.update(270f, 278f, CompassAccuracy.HIGH))
        assertEquals(Alignment.ROUGHLY, tracker.alignment)
    }
}
