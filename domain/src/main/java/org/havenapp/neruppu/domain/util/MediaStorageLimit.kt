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

object MediaStorageLimit {
    const val DEFAULT_MB = 500
    const val ORPHAN_GRACE_PERIOD_MS = 60_000L
    const val PREF_STORAGE_LIMIT_MB = "media_storage_limit_mb"
    const val PREF_AUTO_DELETE = "auto_delete_enabled"
    const val DEFAULT_AUTO_DELETE = true

    val PRESETS_MB: List<Int> = listOf(500, 1024, 5120)

    fun bytesFor(megabytes: Int): Long = megabytes.toLong() * 1024L * 1024L

    fun sanitize(megabytes: Int): Int = if (megabytes in PRESETS_MB) megabytes else DEFAULT_MB

    fun label(megabytes: Int): String {
        val sanitized = sanitize(megabytes)
        return if (sanitized >= 1024) "${sanitized / 1024} GB" else "$sanitized MB"
    }
}
