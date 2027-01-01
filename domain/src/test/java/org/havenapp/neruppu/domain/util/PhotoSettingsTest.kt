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

class PhotoSettingsTest {

    @Test
    fun `TC-PHOTO-01 scope defaults to motion and normalizes values`() {
        assertEquals(PhotoCaptureScope.MOTION_ONLY, PhotoCaptureScope.normalize(null))
        assertEquals(PhotoCaptureScope.MOTION_ONLY, PhotoCaptureScope.normalize("unknown"))
        assertEquals(PhotoCaptureScope.ALL_EVENTS, PhotoCaptureScope.normalize(PhotoCaptureScope.ALL_EVENTS))
    }

    @Test
    fun `TC-PHOTO-02 motion-only scope captures only camera motion`() {
        assertTrue(PhotoCapturePolicy.shouldCapture(SensorType.CAMERA_MOTION, true, PhotoCaptureScope.MOTION_ONLY))
        assertFalse(PhotoCapturePolicy.shouldCapture(SensorType.ACCELEROMETER, true, PhotoCaptureScope.MOTION_ONLY))
        assertFalse(PhotoCapturePolicy.shouldCapture(SensorType.MICROPHONE, true, PhotoCaptureScope.MOTION_ONLY))
    }

    @Test
    fun `TC-PHOTO-03 all-events scope captures only camera and sensor events`() {
        assertTrue(PhotoCapturePolicy.shouldCapture(SensorType.CAMERA_MOTION, true, PhotoCaptureScope.ALL_EVENTS))
        assertTrue(PhotoCapturePolicy.shouldCapture(SensorType.ACCELEROMETER, true, PhotoCaptureScope.ALL_EVENTS))
        assertTrue(PhotoCapturePolicy.shouldCapture(SensorType.MICROPHONE, true, PhotoCaptureScope.ALL_EVENTS))
        assertTrue(PhotoCapturePolicy.shouldCapture(SensorType.LIGHT, true, PhotoCaptureScope.ALL_EVENTS))
        assertFalse(PhotoCapturePolicy.shouldCapture(SensorType.POWER, true, PhotoCaptureScope.ALL_EVENTS))
        assertFalse(PhotoCapturePolicy.shouldCapture(SensorType.BAROMETER, true, PhotoCaptureScope.ALL_EVENTS))
    }

    @Test
    fun `TC-PHOTO-04 disabled photos record nothing`() {
        assertFalse(PhotoCapturePolicy.shouldCapture(SensorType.CAMERA_MOTION, false, PhotoCaptureScope.ALL_EVENTS))
        assertFalse(PhotoCapturePolicy.shouldCapture(SensorType.ACCELEROMETER, false, PhotoCaptureScope.ALL_EVENTS))
    }
}
