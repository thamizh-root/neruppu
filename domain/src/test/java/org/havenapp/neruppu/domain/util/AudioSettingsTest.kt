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

class AudioSettingsTest {

    @Test
    fun `TC-AUDIO-01 duration sanitizes to supported presets`() {
        assertEquals(5, AudioDuration.sanitize(5))
        assertEquals(30, AudioDuration.sanitize(30))
        assertEquals(AudioDuration.DEFAULT_SECONDS, AudioDuration.sanitize(7))
        assertEquals(AudioDuration.DEFAULT_SECONDS, AudioDuration.sanitize(-1))
    }

    @Test
    fun `TC-AUDIO-02 duration labels and estimates follow selection`() {
        assertEquals("20 s", AudioDuration.label(20))
        assertEquals("~0.08 MB", AudioDuration.estimatedSizeLabel(5))
        assertEquals("~0.32 MB", AudioDuration.estimatedSizeLabel(20))
    }

    @Test
    fun `TC-AUDIO-03 capture scope defaults to sound and normalizes values`() {
        assertEquals(AudioCaptureScope.SOUND_ONLY, AudioCaptureScope.normalize("unknown"))
        assertEquals(AudioCaptureScope.SOUND_ONLY, AudioCaptureScope.normalize(null))
        assertEquals(AudioCaptureScope.ALL_EVENTS, AudioCaptureScope.normalize(AudioCaptureScope.ALL_EVENTS))
    }

    @Test
    fun `TC-AUDIO-04 sound-only scope records only microphone events`() {
        assertTrue(AudioCapturePolicy.shouldRecord(SensorType.MICROPHONE, true, AudioCaptureScope.SOUND_ONLY))
        assertFalse(AudioCapturePolicy.shouldRecord(SensorType.CAMERA_MOTION, true, AudioCaptureScope.SOUND_ONLY))
        assertFalse(AudioCapturePolicy.shouldRecord(SensorType.ACCELEROMETER, true, AudioCaptureScope.SOUND_ONLY))
        assertFalse(AudioCapturePolicy.shouldRecord(SensorType.LIGHT, true, AudioCaptureScope.SOUND_ONLY))
    }

    @Test
    fun `TC-AUDIO-05 all-events scope records only camera and sensor events`() {
        assertTrue(AudioCapturePolicy.shouldRecord(SensorType.CAMERA_MOTION, true, AudioCaptureScope.ALL_EVENTS))
        assertTrue(AudioCapturePolicy.shouldRecord(SensorType.MICROPHONE, true, AudioCaptureScope.ALL_EVENTS))
        assertTrue(AudioCapturePolicy.shouldRecord(SensorType.ACCELEROMETER, true, AudioCaptureScope.ALL_EVENTS))
        assertTrue(AudioCapturePolicy.shouldRecord(SensorType.LIGHT, true, AudioCaptureScope.ALL_EVENTS))
        assertFalse(AudioCapturePolicy.shouldRecord(SensorType.POWER, true, AudioCaptureScope.ALL_EVENTS))
        assertFalse(AudioCapturePolicy.shouldRecord(SensorType.BAROMETER, true, AudioCaptureScope.ALL_EVENTS))
    }

    @Test
    fun `TC-AUDIO-06 disabled audio records nothing`() {
        assertFalse(AudioCapturePolicy.shouldRecord(SensorType.MICROPHONE, false, AudioCaptureScope.ALL_EVENTS))
        assertFalse(AudioCapturePolicy.shouldRecord(SensorType.CAMERA_MOTION, false, AudioCaptureScope.ALL_EVENTS))
    }
}
