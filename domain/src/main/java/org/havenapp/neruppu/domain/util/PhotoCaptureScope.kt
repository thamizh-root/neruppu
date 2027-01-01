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

package org.havenapp.neruppu.domain.util

import org.havenapp.neruppu.domain.model.SensorType

object PhotoCaptureScope {
    const val PREF_KEY = "save_photos_scope"
    const val MOTION_ONLY = "motion_only"
    const val ALL_EVENTS = "all_events"
    const val DEFAULT = MOTION_ONLY

    fun normalize(value: String?): String =
        if (value == ALL_EVENTS) ALL_EVENTS else MOTION_ONLY
}

object PhotoCapturePolicy {
    fun shouldCapture(type: SensorType, enabled: Boolean, scope: String): Boolean {
        if (!enabled) return false
        if (type == SensorType.CAMERA_MOTION) return true
        if (scope != PhotoCaptureScope.ALL_EVENTS) return false
        return type == SensorType.MICROPHONE ||
            type == SensorType.ACCELEROMETER ||
            type == SensorType.LIGHT
    }
}
