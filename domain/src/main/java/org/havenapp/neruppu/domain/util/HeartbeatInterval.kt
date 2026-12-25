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

object HeartbeatInterval {
    const val DEFAULT_MINUTES = 60
    val OPTIONS_MINUTES = listOf(30, 60, 120, 360, 720)

    fun normalize(minutes: Int): Int =
        if (minutes in OPTIONS_MINUTES) minutes else DEFAULT_MINUTES

    fun label(minutes: Int): String = when (normalize(minutes)) {
        30 -> "30 min"
        60 -> "1 h"
        120 -> "2 h"
        360 -> "6 h"
        720 -> "12 h"
        else -> "1 h"
    }
}
