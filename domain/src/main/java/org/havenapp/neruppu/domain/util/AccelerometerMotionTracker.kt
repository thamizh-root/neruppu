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

import kotlin.math.exp

/**
 * Turns gravity-free acceleration into the live Dashboard threshold card state.
 * The ratio rises immediately with movement and decays smoothly after it stops;
 * Threshold reached is held briefly so a crossing stays visible.
 */
class AccelerometerMotionTracker(
    private val thresholdMps2: Float = DEFAULT_THRESHOLD_MPS2,
    private val holdMillis: Long = DEFAULT_HOLD_MS
) {
    data class State(val ratio: Float, val thresholdReached: Boolean)

    private var ratio = 0f
    private var lastThresholdAt = -1L
    private var lastUpdateAt: Long? = null

    fun update(movementMps2: Float, nowMillis: Long): State {
        val target = (movementMps2.coerceAtLeast(0f) / thresholdMps2).coerceIn(0f, MAX_RATIO)
        val previousTime = lastUpdateAt
        val dtSeconds = if (previousTime == null) {
            DEFAULT_STEP_SECONDS
        } else {
            (nowMillis - previousTime).coerceIn(0L, MAX_STEP_MILLIS) / 1000f
        }
        lastUpdateAt = nowMillis

        ratio = if (target >= ratio) {
            target
        } else if (dtSeconds > 0f) {
            target + (ratio - target) * exp(-dtSeconds / RELEASE_TAU_SECONDS)
        } else {
            ratio
        }

        if (movementMps2 >= thresholdMps2) {
            lastThresholdAt = nowMillis
        }
        val thresholdReached = lastThresholdAt >= 0L && nowMillis - lastThresholdAt < holdMillis
        return State(ratio = ratio.coerceIn(0f, MAX_RATIO), thresholdReached = thresholdReached)
    }

    fun reset() {
        ratio = 0f
        lastThresholdAt = -1L
        lastUpdateAt = null
    }

    companion object {
        const val DEFAULT_THRESHOLD_MPS2 = 3f
        const val DEFAULT_HOLD_MS = 1_000L
        private const val MAX_RATIO = 2f
        private const val RELEASE_TAU_SECONDS = 0.45f
        private const val DEFAULT_STEP_SECONDS = 0.1f
        private const val MAX_STEP_MILLIS = 500L
    }
}
