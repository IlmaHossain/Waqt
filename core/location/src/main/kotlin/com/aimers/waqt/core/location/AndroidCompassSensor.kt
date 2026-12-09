// CompassSensor on Android (FR-QIB-02, FR-QIB-05): azimuth from TYPE_ROTATION_VECTOR, remapped
// for the current screen rotation, with calibration accuracy from the magnetometer (the rotation
// vector's own accuracy is unreliable on many phones). Sensors are registered only while the
// flow is collected (NFR-09), at game rate for a smooth dial (NFR-08).

package com.aimers.waqt.core.location

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import com.aimers.waqt.core.domain.model.CompassAccuracy
import com.aimers.waqt.core.domain.model.CompassReading
import com.aimers.waqt.core.domain.repository.CompassSensor
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject

class AndroidCompassSensor
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : CompassSensor {
        private val sensorManager: SensorManager = context.getSystemService(SensorManager::class.java)

        override fun isAvailable(): Boolean =
            sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null &&
                sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null

        override fun readings(): Flow<CompassReading> =
            callbackFlow {
                val rotation = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
                val magnetic = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
                if (rotation == null || magnetic == null) {
                    close()
                    return@callbackFlow
                }
                var accuracy = CompassAccuracy.MEDIUM
                val matrix = FloatArray(9)
                val remapped = FloatArray(9)
                val orientation = FloatArray(3)

                val listener =
                    object : SensorEventListener {
                        override fun onSensorChanged(event: SensorEvent) {
                            when (event.sensor.type) {
                                Sensor.TYPE_MAGNETIC_FIELD -> accuracy = event.accuracy.toCompassAccuracy()
                                Sensor.TYPE_ROTATION_VECTOR -> {
                                    SensorManager.getRotationMatrixFromVector(matrix, event.values)
                                    remapForDisplay(matrix, remapped)
                                    SensorManager.getOrientation(remapped, orientation)
                                    val azimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
                                    trySend(CompassReading(((azimuth % 360) + 360) % 360, accuracy))
                                }
                            }
                        }

                        override fun onAccuracyChanged(
                            sensor: Sensor,
                            value: Int,
                        ) {
                            if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD) accuracy = value.toCompassAccuracy()
                        }
                    }
                sensorManager.registerListener(listener, rotation, SensorManager.SENSOR_DELAY_GAME)
                sensorManager.registerListener(listener, magnetic, SensorManager.SENSOR_DELAY_UI)
                awaitClose { sensorManager.unregisterListener(listener) }
            }

        /** Keeps "up" on screen as the heading when the phone is held in landscape. */
        private fun remapForDisplay(
            input: FloatArray,
            output: FloatArray,
        ) {
            val display = context.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
            val (x, y) =
                when (display?.rotation) {
                    Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                    Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                    Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                    else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
                }
            SensorManager.remapCoordinateSystem(input, x, y, output)
        }

        private fun Int.toCompassAccuracy(): CompassAccuracy =
            when (this) {
                SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> CompassAccuracy.HIGH
                SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> CompassAccuracy.MEDIUM
                SensorManager.SENSOR_STATUS_ACCURACY_LOW -> CompassAccuracy.LOW
                else -> CompassAccuracy.UNRELIABLE
            }
    }
