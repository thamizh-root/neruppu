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
 * Tracks low-battery thresholds crossed during one monitoring session.
 * Thresholds are re-armed when the battery rises above them or is charging.
 */
class BatteryAlertTracker(
    private val thresholds: List<Int> = listOf(20, 10, 5)
) {
    private val notified = mutableSetOf<Int>()

    fun update(percent: Int, charging: Boolean): Int? {
        if (charging) {
            notified.clear()
            return null
        }

        notified.removeAll { percent > it }
        val crossed = thresholds.filter { percent <= it && it !in notified }
        if (crossed.isEmpty()) return null

        notified.addAll(crossed)
        return crossed.minOrNull()
    }

    fun reset() {
        notified.clear()
    }
}
