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
import io.mockk.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class LightSensorDriverTest {

    private val context = mockk<Context>()
    private val sensorManager = mockk<SensorManager>()
    private val lightSensor = mockk<Sensor>()

    @Before
    fun setup() {
        every { context.getSystemService(Context.SENSOR_SERVICE) } returns sensorManager
        every { sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT) } returns lightSensor
        every { lightSensor.type } returns Sensor.TYPE_LIGHT
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `TC-LGT-01 Delta filtering uses first reading as reference`() = runTest {
        val listenerSlot = slot<SensorEventListener>()
        every {
            sensorManager.registerListener(capture(listenerSlot), any(), any(), any() as Int)
        } returns true
        every { sensorManager.unregisterListener(any<SensorEventListener>()) } just Runs

        val driver = LightSensorDriver(context)
        val results = mutableListOf<Float>()
        val job = launch(Dispatchers.Unconfined) {
            driver.observeLightChanges { 50 }.collect { results.add(it) }
        }

        val constructor = SensorEvent::class.java.getDeclaredConstructor()
        constructor.isAccessible = true
        val event = constructor.newInstance()

        val sensorField = SensorEvent::class.java.getField("sensor")
        sensorField.set(event, lightSensor)
        val valuesField = SensorEvent::class.java.getField("values")

        // First sample sets the reference, no event.
        valuesField.set(event, floatArrayOf(10f))
        listenerSlot.captured.onSensorChanged(event)
        assertEquals(0, results.size)

        // 11 lux: delta 1, below 2 lux floor for a 10 lux reference.
        valuesField.set(event, floatArrayOf(11f))
        listenerSlot.captured.onSensorChanged(event)
        assertEquals(0, results.size)

        // 13 lux: delta 3 > 2, emits and updates reference.
        valuesField.set(event, floatArrayOf(13f))
        listenerSlot.captured.onSensorChanged(event)
        assertEquals(1, results.size)
        assertEquals(13f, results[0])

        job.cancel()
    }

    @Test
    fun `TC-LGT-03 Relative threshold adapts to sensitivity and brightness`() = runTest {
        val listenerSlot = slot<SensorEventListener>()
        every {
            sensorManager.registerListener(capture(listenerSlot), any(), any(), any() as Int)
        } returns true
        every { sensorManager.unregisterListener(any<SensorEventListener>()) } just Runs

        val driver = LightSensorDriver(context)
        var sensitivity = 50
        val results = mutableListOf<Float>()
        val job = launch(Dispatchers.Unconfined) {
            driver.observeLightChanges { sensitivity }.collect { results.add(it) }
        }

        val constructor = SensorEvent::class.java.getDeclaredConstructor()
        constructor.isAccessible = true
        val event = constructor.newInstance()
        val sensorField = SensorEvent::class.java.getField("sensor")
        sensorField.set(event, lightSensor)
        val valuesField = SensorEvent::class.java.getField("values")

        valuesField.set(event, floatArrayOf(100f))
        listenerSlot.captured.onSensorChanged(event)
        assertEquals(0, results.size)

        // 50% => 12.5% of 100 = 12.5 lux threshold.
        valuesField.set(event, floatArrayOf(110f))
        listenerSlot.captured.onSensorChanged(event)
        assertEquals(0, results.size)

        valuesField.set(event, floatArrayOf(113f))
        listenerSlot.captured.onSensorChanged(event)
        assertEquals(1, results.size)
        assertEquals(113f, results[0])

        // Higher sensitivity lowers the threshold for the new reference.
        sensitivity = 100
        // 5% of 113 = 5.65 lux; +5 ignored, +6 triggers.
        valuesField.set(event, floatArrayOf(118f))
        listenerSlot.captured.onSensorChanged(event)
        assertEquals(1, results.size)
        valuesField.set(event, floatArrayOf(119f))
        listenerSlot.captured.onSensorChanged(event)
        assertEquals(2, results.size)
        assertEquals(119f, results[1])

        job.cancel()
    }

    @Test
    fun `TC-LGT-02 Batch latency is set to 2s`() = runTest {
        every { 
            sensorManager.registerListener(any(), any(), any(), 2_000_000 as Int) 
        } returns true
        every { sensorManager.unregisterListener(any<SensorEventListener>()) } just Runs

        val driver = LightSensorDriver(context)
        val job = launch(Dispatchers.Unconfined) {
            driver.observeLightChanges().first()
        }
        
        verify { sensorManager.registerListener(any(), any(), any(), 2_000_000 as Int) }
        job.cancel()
    }
    @Test
    fun `TC-LGT-04 Samples expose deltas and trigger state for calibration`() = runTest {
        val listenerSlot = slot<SensorEventListener>()
        every {
            sensorManager.registerListener(capture(listenerSlot), any(), any(), any() as Int)
        } returns true
        every { sensorManager.unregisterListener(any<SensorEventListener>()) } just Runs

        val driver = LightSensorDriver(context)
        val samples = mutableListOf<LightSample>()
        val job = launch(Dispatchers.Unconfined) {
            driver.observeLightSamples { 50 }.collect { samples.add(it) }
        }

        val constructor = SensorEvent::class.java.getDeclaredConstructor()
        constructor.isAccessible = true
        val event = constructor.newInstance()
        val sensorField = SensorEvent::class.java.getField("sensor")
        sensorField.set(event, lightSensor)
        val valuesField = SensorEvent::class.java.getField("values")

        valuesField.set(event, floatArrayOf(100f))
        listenerSlot.captured.onSensorChanged(event)
        assertEquals(1, samples.size)
        assertEquals(0f, samples[0].deltaLux, 0.001f)
        assertEquals(12.5f, samples[0].thresholdLux, 0.001f)
        assertEquals(false, samples[0].triggered)

        valuesField.set(event, floatArrayOf(105f))
        listenerSlot.captured.onSensorChanged(event)
        assertEquals(2, samples.size)
        assertEquals(5f, samples[1].deltaLux, 0.001f)
        assertEquals(false, samples[1].triggered)

        valuesField.set(event, floatArrayOf(113f))
        listenerSlot.captured.onSensorChanged(event)
        assertEquals(3, samples.size)
        assertEquals(13f, samples[2].deltaLux, 0.001f)
        assertEquals(true, samples[2].triggered)

        job.cancel()
    }

}
