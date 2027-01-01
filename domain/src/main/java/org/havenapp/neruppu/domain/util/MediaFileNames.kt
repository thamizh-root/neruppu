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

import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object MediaFileNames {
    private val TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss-SSS")
        .withZone(ZoneId.systemDefault())
    private val EPOCH_SUFFIX = Regex("_(\\d{13})\\.[A-Za-z0-9]+$")

    fun formatTimestamp(timestampMs: Long): String =
        TIMESTAMP_FORMATTER.format(Instant.ofEpochMilli(timestampMs))

    fun captureName(kind: String, timestampMs: Long, extension: String): String =
        "neruppu_${kind}_${formatTimestamp(timestampMs)}.$extension"

    fun exportName(source: File, kind: String, fallbackTimestampMs: Long? = null): String {
        val timestamp = EPOCH_SUFFIX.find(source.name)?.groupValues?.getOrNull(1)?.toLongOrNull()
            ?: fallbackTimestampMs
            ?: source.lastModified()
        val extension = source.extension.takeIf { it.isNotBlank() }?.let { ".$it" } ?: ""
        return "neruppu_${kind}_${formatTimestamp(timestamp)}$extension"
    }
}
