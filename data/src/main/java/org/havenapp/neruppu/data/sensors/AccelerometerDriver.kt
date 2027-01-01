/*
 * Copyright (C) 2026 thamizh-root
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.havenapp.neruppu.data.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import org.havenapp.neruppu.domain.util.AccelerometerMotionTracker
import kotlin.math.sqrt

class AccelerometerDriver(context: Context) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private class MotionListener(
        private val threshold: Float,
        private val onSample: (AccelerometerSample) -> Unit,
    ) : SensorEventListener {
        private var gravityX = 0f
        private var gravityY = 0f
        private var gravityZ = 0f
        private var gravityReady = false

        override fun onSensorChanged(event: SensorEvent?) {
            if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]
            if (!gravityReady) {
                gravityX = x
                gravityY = y
                gravityZ = z
                gravityReady = true
            }
            gravityX = GRAVITY_FILTER * gravityX + (1f - GRAVITY_FILTER) * x
            gravityY = GRAVITY_FILTER * gravityY + (1f - GRAVITY_FILTER) * y
            gravityZ = GRAVITY_FILTER * gravityZ + (1f - GRAVITY_FILTER) * z

            val linearX = x - gravityX
            val linearY = y - gravityY
            val linearZ = z - gravityZ
            val magnitude = sqrt((x * x) + (y * y) + (z * z))
            val movementMagnitude = sqrt((linearX * linearX) + (linearY * linearY) + (linearZ * linearZ))
            onSample(
                AccelerometerSample(
                    magnitude = magnitude,
                    movementMagnitude = movementMagnitude,
                    triggered = movementMagnitude >= threshold
                )
            )
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    fun observeSamples(threshold: Float = DEFAULT_EVENT_THRESHOLD): Flow<AccelerometerSample> = callbackFlow {
        Log.d("AccelerometerDriver", "Registering accelerometer listener (Batched)")
        val listener = MotionListener(threshold) { sample ->
            trySend(sample)
        }

        val registered = sensorManager.registerListener(
            listener,
            accelerometer,
            SensorManager.SENSOR_DELAY_UI,
            LIVE_REPORT_LATENCY_US
        )
        Log.d("AccelerometerDriver", "Sensor listener registered: $registered")

        if (!registered) {
            Log.e("AccelerometerDriver", "Failed to register accelerometer listener!")
        }

        awaitClose {
            Log.d("AccelerometerDriver", "Unregistering accelerometer listener")
            sensorManager.unregisterListener(listener)
        }
    }

    companion object {
        const val DEFAULT_EVENT_THRESHOLD = AccelerometerMotionTracker.DEFAULT_THRESHOLD_MPS2
        const val LIVE_REPORT_LATENCY_US = 100_000
        private const val GRAVITY_FILTER = 0.85f
    }
}

data class AccelerometerSample(
    val magnitude: Float,
    val movementMagnitude: Float,
    val triggered: Boolean
)
