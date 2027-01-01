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

import java.util.Locale

object VideoDuration {
    const val DEFAULT_SECONDS = 10
    val PRESETS_SECONDS: List<Int> = listOf(5, 10, 20, 30)

    // 1.5 Mbps HD video plus ~128 kbps AAC audio.
    private const val ESTIMATED_MB_PER_SECOND = 0.2035f

    fun sanitize(seconds: Int): Int =
        if (seconds in PRESETS_SECONDS) seconds else DEFAULT_SECONDS

    fun durationMs(seconds: Int): Long = sanitize(seconds) * 1000L

    fun label(seconds: Int): String = "${sanitize(seconds)} s"

    fun estimatedSizeLabel(seconds: Int): String {
        val megabytes = sanitize(seconds) * ESTIMATED_MB_PER_SECOND
        return String.format(Locale.US, "~%.1f MB", megabytes)
    }
}
