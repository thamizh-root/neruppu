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

/**
 * Converts a user-facing sensitivity percentage (higher = more sensitive)
 * into the real thresholds used by the camera and microphone pipelines.
 */
object SensorSensitivity {
    const val DEFAULT_SENSITIVITY_PERCENT = 50
    const val MAX_MOTION_THRESHOLD_PERCENT = 30f
    const val MIN_MOTION_THRESHOLD_PERCENT = 1f
    const val MAX_AUDIO_MARGIN_RMS = 400f
    const val MIN_AUDIO_MARGIN_RMS = 5f
    const val MAX_LIGHT_CHANGE_FRACTION = 0.20f
    const val MIN_LIGHT_CHANGE_FRACTION = 0.05f
    const val MIN_LIGHT_CHANGE_LUX = 2f

    fun motionThresholdPercent(sensitivityPercent: Int): Float {
        val sensitivity = sensitivityPercent.coerceIn(0, 100)
        return (MAX_MOTION_THRESHOLD_PERCENT * (100 - sensitivity) / 100f)
            .coerceAtLeast(MIN_MOTION_THRESHOLD_PERCENT)
    }

    fun audioMarginRms(sensitivityPercent: Int): Float {
        val sensitivity = sensitivityPercent.coerceIn(0, 100)
        return (MAX_AUDIO_MARGIN_RMS * (100 - sensitivity) / 100f)
            .coerceAtLeast(MIN_AUDIO_MARGIN_RMS)
    }

    fun audioThresholdRms(noiseFloorRms: Float, sensitivityPercent: Int): Float {
        return noiseFloorRms.coerceAtLeast(0f) + audioMarginRms(sensitivityPercent)
    }

    fun lightChangeFraction(sensitivityPercent: Int): Float {
        val sensitivity = sensitivityPercent.coerceIn(0, 100)
        return MAX_LIGHT_CHANGE_FRACTION -
            (MAX_LIGHT_CHANGE_FRACTION - MIN_LIGHT_CHANGE_FRACTION) * sensitivity / 100f
    }

    fun lightChangeThreshold(referenceLux: Float, sensitivityPercent: Int): Float {
        return maxOf(
            MIN_LIGHT_CHANGE_LUX,
            referenceLux.coerceAtLeast(0f) * lightChangeFraction(sensitivityPercent)
        )
    }

    fun percentOfThreshold(level: Float, threshold: Float): Float {
        if (threshold <= 0f) return 0f
        return (level / threshold) * 100f
    }
}
