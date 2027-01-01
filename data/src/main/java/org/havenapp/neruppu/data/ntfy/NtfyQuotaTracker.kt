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

package org.havenapp.neruppu.data.ntfy

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.havenapp.neruppu.domain.util.NtfyConfig
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NtfyQuotaTracker @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private data class Entry(val timestampMs: Long, val bytes: Long)

    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun canUpload(bytes: Long): Boolean = canUploadAt(bytes, System.currentTimeMillis())

    @Synchronized
    fun canUploadAt(bytes: Long, nowMs: Long): Boolean {
        if (bytes <= 0) return false
        if (bytes > NtfyConfig.MAX_FILE_BYTES) return false
        return usedBytesAt(nowMs) + bytes <= NtfyConfig.MAX_WINDOW_BYTES
    }

    fun recordUpload(bytes: Long) = recordUploadAt(bytes, System.currentTimeMillis())

    @Synchronized
    fun recordUploadAt(bytes: Long, nowMs: Long) {
        if (bytes <= 0) return
        val entries = readEntries(nowMs).toMutableList()
        entries.add(Entry(nowMs, bytes))
        writeEntries(entries)
    }

    fun usedBytes(): Long = usedBytesAt(System.currentTimeMillis())

    @Synchronized
    fun usedBytesAt(nowMs: Long): Long =
        readEntries(nowMs).sumOf { it.bytes }

    private fun readEntries(nowMs: Long): List<Entry> {
        val cutoff = nowMs - NtfyConfig.QUOTA_WINDOW_MS
        return (prefs.getString(KEY_ENTRIES, "") ?: "")
            .split(',')
            .mapNotNull { raw ->
                val parts = raw.split(':')
                if (parts.size != 2) return@mapNotNull null
                val ts = parts[0].toLongOrNull() ?: return@mapNotNull null
                val bytes = parts[1].toLongOrNull() ?: return@mapNotNull null
                if (ts >= cutoff && ts <= nowMs) Entry(ts, bytes) else null
            }
    }

    private fun writeEntries(entries: List<Entry>) {
        prefs.edit()
            .putString(KEY_ENTRIES, entries.joinToString(",") { "${it.timestampMs}:${it.bytes}" })
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "neruppu_ntfy_quota"
        private const val KEY_ENTRIES = "entries"
    }
}
