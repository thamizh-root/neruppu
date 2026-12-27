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

object VideoCaptureScope {
    const val PREF_KEY = "save_videos_scope"
    const val MOTION_ONLY = "motion_only"
    const val ALL_SENSOR_EVENTS = "all_sensor_events"
    const val DEFAULT = MOTION_ONLY

    fun normalize(value: String?): String =
        if (value == ALL_SENSOR_EVENTS) ALL_SENSOR_EVENTS else MOTION_ONLY
}

object VideoCapturePolicy {
    fun shouldCapture(type: SensorType, enabled: Boolean, scope: String): Boolean {
        if (!enabled) return false
        if (type == SensorType.CAMERA_MOTION) return true
        if (scope != VideoCaptureScope.ALL_SENSOR_EVENTS) return false
        return type == SensorType.MICROPHONE ||
            type == SensorType.ACCELEROMETER ||
            type == SensorType.LIGHT ||
            type == SensorType.POWER ||
            type == SensorType.WIFI ||
            type == SensorType.BAROMETER
    }
}
