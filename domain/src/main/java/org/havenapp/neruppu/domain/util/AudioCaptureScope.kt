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

object AudioCaptureScope {
    const val PREF_KEY = "save_audio_scope"
    const val SOUND_ONLY = "sound_only"
    const val ALL_EVENTS = "all_events"
    const val DEFAULT = SOUND_ONLY

    fun normalize(value: String?): String = if (value == ALL_EVENTS) ALL_EVENTS else SOUND_ONLY
}

object AudioCapturePolicy {
    fun shouldRecord(
        type: org.havenapp.neruppu.domain.model.SensorType,
        enabled: Boolean,
        scope: String
    ): Boolean {
        if (!enabled) return false
        if (type == org.havenapp.neruppu.domain.model.SensorType.MICROPHONE) return true
        if (scope != AudioCaptureScope.ALL_EVENTS) return false
        return type == org.havenapp.neruppu.domain.model.SensorType.CAMERA_MOTION ||
            type == org.havenapp.neruppu.domain.model.SensorType.ACCELEROMETER ||
            type == org.havenapp.neruppu.domain.model.SensorType.LIGHT ||
            type == org.havenapp.neruppu.domain.model.SensorType.POWER ||
            type == org.havenapp.neruppu.domain.model.SensorType.WIFI ||
            type == org.havenapp.neruppu.domain.model.SensorType.BAROMETER
    }
}
