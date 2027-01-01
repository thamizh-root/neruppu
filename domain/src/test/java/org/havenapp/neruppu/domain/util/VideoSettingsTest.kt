/*
 * Copyright (C) 2026 thamizh-root
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.havenapp.neruppu.domain.util

import org.havenapp.neruppu.domain.model.SensorType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoSettingsTest {

    @Test
    fun `TC-VIDEO-01 scope defaults to motion and normalizes values`() {
        assertEquals(VideoCaptureScope.MOTION_ONLY, VideoCaptureScope.normalize(null))
        assertEquals(VideoCaptureScope.MOTION_ONLY, VideoCaptureScope.normalize("unknown"))
        assertEquals(VideoCaptureScope.ALL_SENSOR_EVENTS, VideoCaptureScope.normalize(VideoCaptureScope.ALL_SENSOR_EVENTS))
    }

    @Test
    fun `TC-VIDEO-02 motion-only scope captures only camera motion`() {
        assertTrue(VideoCapturePolicy.shouldCapture(SensorType.CAMERA_MOTION, true, VideoCaptureScope.MOTION_ONLY))
        assertFalse(VideoCapturePolicy.shouldCapture(SensorType.MICROPHONE, true, VideoCaptureScope.MOTION_ONLY))
        assertFalse(VideoCapturePolicy.shouldCapture(SensorType.ACCELEROMETER, true, VideoCaptureScope.MOTION_ONLY))
        assertFalse(VideoCapturePolicy.shouldCapture(SensorType.LIGHT, true, VideoCaptureScope.MOTION_ONLY))
    }

    @Test
    fun `TC-VIDEO-03 all-sensor-events scope captures only camera and sensor events`() {
        assertTrue(VideoCapturePolicy.shouldCapture(SensorType.CAMERA_MOTION, true, VideoCaptureScope.ALL_SENSOR_EVENTS))
        assertTrue(VideoCapturePolicy.shouldCapture(SensorType.MICROPHONE, true, VideoCaptureScope.ALL_SENSOR_EVENTS))
        assertTrue(VideoCapturePolicy.shouldCapture(SensorType.ACCELEROMETER, true, VideoCaptureScope.ALL_SENSOR_EVENTS))
        assertTrue(VideoCapturePolicy.shouldCapture(SensorType.LIGHT, true, VideoCaptureScope.ALL_SENSOR_EVENTS))
        assertFalse(VideoCapturePolicy.shouldCapture(SensorType.POWER, true, VideoCaptureScope.ALL_SENSOR_EVENTS))
        assertFalse(VideoCapturePolicy.shouldCapture(SensorType.BAROMETER, true, VideoCaptureScope.ALL_SENSOR_EVENTS))
    }

    @Test
    fun `TC-VIDEO-04 disabled video records nothing`() {
        assertFalse(VideoCapturePolicy.shouldCapture(SensorType.CAMERA_MOTION, false, VideoCaptureScope.ALL_SENSOR_EVENTS))
        assertFalse(VideoCapturePolicy.shouldCapture(SensorType.MICROPHONE, false, VideoCaptureScope.ALL_SENSOR_EVENTS))
    }
}
