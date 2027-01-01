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
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import org.havenapp.neruppu.domain.util.SensorSensitivity

data class LightSample(
    val lux: Float,
    val referenceLux: Float,
    val thresholdLux: Float,
    val deltaLux: Float,
    val triggered: Boolean
)

class LightSensorDriver(context: Context) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

    private class LightListener(
        private val sensitivityProvider: () -> Int,
        private val onSample: (LightSample) -> Unit,
    ) : SensorEventListener {
        private var lastValue: Float? = null
        override fun onSensorChanged(event: SensorEvent?) {
            if (event?.sensor?.type == Sensor.TYPE_LIGHT) {
                val currentValue = event.values[0]
                val previousValue = lastValue
                if (previousValue == null) {
                    lastValue = currentValue
                    val threshold = SensorSensitivity.lightChangeThreshold(
                        currentValue,
                        sensitivityProvider()
                    )
                    onSample(
                        LightSample(
                            lux = currentValue,
                            referenceLux = currentValue,
                            thresholdLux = threshold,
                            deltaLux = 0f,
                            triggered = false
                        )
                    )
                    return
                }
                val threshold = SensorSensitivity.lightChangeThreshold(
                    previousValue,
                    sensitivityProvider()
                )
                val delta = kotlin.math.abs(currentValue - previousValue)
                val triggered = delta > threshold
                if (triggered) {
                    lastValue = currentValue
                }
                onSample(
                    LightSample(
                        lux = currentValue,
                        referenceLux = previousValue,
                        thresholdLux = threshold,
                        deltaLux = delta,
                        triggered = triggered
                    )
                )
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    fun observeLightSamples(
        sensitivityPercentProvider: () -> Int = { SensorSensitivity.DEFAULT_SENSITIVITY_PERCENT }
    ): Flow<LightSample> = callbackFlow {
        Log.d("LightSensorDriver", "Registering light sensor listener")
        val listener = LightListener(sensitivityPercentProvider) { sample ->
            if (sample.triggered) {
                Log.d("LightSensorDriver", "Light change detected: ${sample.lux} lux")
            }
            trySend(sample)
        }

        val registered = sensorManager.registerListener(
            listener, 
            lightSensor, 
            SensorManager.SENSOR_DELAY_UI,
            2_000_000 // 2 second batch latency
        )
        Log.d("LightSensorDriver", "Sensor listener registered: $registered")

        if (!registered) {
            Log.e("LightSensorDriver", "Failed to register light sensor listener!")
        }

        awaitClose {
            Log.d("LightSensorDriver", "Unregistering light sensor listener")
            sensorManager.unregisterListener(listener)
        }
    }

    fun observeLightChanges(
        sensitivityPercentProvider: () -> Int = { SensorSensitivity.DEFAULT_SENSITIVITY_PERCENT }
    ): Flow<Float> = observeLightSamples(sensitivityPercentProvider)
        .filter { it.triggered }
        .map { it.lux }
}
