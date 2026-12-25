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
 * Global alert rate limiter shared by every sensor type.
 *
 * [tryAcquire] accepts the first event and then rejects every event for the
 * next [cooldownMillis] milliseconds. The check and timestamp update are
 * atomic so concurrent sensor triggers cannot both pass.
 */
class AlertCooldownGate {
    private var lastAcceptedAt: Long? = null

    @Synchronized
    fun tryAcquire(nowMillis: Long, cooldownMillis: Long): Boolean {
        val last = lastAcceptedAt
        if (last != null && nowMillis - last < cooldownMillis) {
            return false
        }
        lastAcceptedAt = nowMillis
        return true
    }

    @Synchronized
    fun reset() {
        lastAcceptedAt = null
    }

    @Synchronized
    fun remainingMillis(nowMillis: Long, cooldownMillis: Long): Long {
        val last = lastAcceptedAt ?: return 0L
        return (last + cooldownMillis - nowMillis).coerceAtLeast(0L)
    }
}
