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

package org.havenapp.neruppu.domain.model

import org.havenapp.neruppu.domain.util.AlertContentSettings

sealed class AlertPayload {
    abstract val sensorType: SensorType
    abstract val message: String
    abstract val timestamp: Long
    abstract val settings: AlertContentSettings?

    data class TextAlert(
        override val sensorType: SensorType,
        override val message: String,
        override val timestamp: Long,
        override val settings: AlertContentSettings? = null
    ) : AlertPayload()

    data class MediaAlert(
        override val sensorType: SensorType,
        override val message: String,
        val mediaFile: MediaFile,
        override val timestamp: Long,
        override val settings: AlertContentSettings? = null
    ) : AlertPayload()
}
