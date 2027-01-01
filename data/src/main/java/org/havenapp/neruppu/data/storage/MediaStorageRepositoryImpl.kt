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

package org.havenapp.neruppu.data.storage

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.havenapp.neruppu.data.BuildConfig
import org.havenapp.neruppu.data.local.dao.EventDao
import org.havenapp.neruppu.data.local.entity.EventEntity
import org.havenapp.neruppu.domain.model.MediaFile
import org.havenapp.neruppu.domain.util.MediaFileNames
import org.havenapp.neruppu.domain.repository.MediaStorageRepository
import org.havenapp.neruppu.domain.util.MediaStorageLimit
import java.io.File
import java.net.URI
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaStorageRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val eventDao: EventDao
) : MediaStorageRepository {

    private val storageMutex = Mutex()

    override suspend fun saveImage(
        jpegBytes: ByteArray,
        timestamp: Long
    ): Result<MediaFile> = runCatching {
        withContext(Dispatchers.IO) {
            val fileName = MediaFileNames.captureName("photo", timestamp, "jpg")
            val capturesDir = capturesDir().apply { mkdirs() }
            val file = File(capturesDir, fileName)
            file.writeBytes(jpegBytes)

            MediaFile(
                absolutePath = file.absolutePath,
                mimeType = "image/jpeg",
                sizeBytes = file.length(),
                timestamp = timestamp
            )
        }
    }

    override suspend fun saveAudio(
        audioFile: File,
        timestamp: Long
    ): Result<MediaFile> = runCatching {
        withContext(Dispatchers.IO) {
            val fileName = MediaFileNames.captureName("audio", timestamp, "mp4")
            val capturesDir = capturesDir().apply { mkdirs() }
            val file = File(capturesDir, fileName)
            audioFile.copyTo(file, overwrite = true)

            MediaFile(
                absolutePath = file.absolutePath,
                mimeType = "audio/mp4",
                sizeBytes = file.length(),
                timestamp = timestamp
            )
        }
    }

    override fun getNeruppuFolder(): File {
        return capturesDir().also { it.mkdirs() }
    }

    override suspend fun getStorageUsageBytes(): Long = withContext(Dispatchers.IO) {
        calculateStorageUsageBytes()
    }

    override suspend fun cleanupOrphanedMedia(gracePeriodMs: Long): Int =
        withContext(Dispatchers.IO) {
            storageMutex.withLock {
                val events = eventDao.getAllEvents()
                val referenced = referencePaths(events)
                deleteOrphanFiles(referenced, gracePeriodMs)
            }
        }

    override suspend fun enforceStorageLimit(limitBytes: Long): Long =
        withContext(Dispatchers.IO) {
            storageMutex.withLock {
                if (limitBytes <= 0L) return@withLock 0L

                val events = eventDao.getAllEvents()
                val referenced = referencePaths(events)
                deleteOrphanFiles(referenced, MediaStorageLimit.ORPHAN_GRACE_PERIOD_MS)

                var usedBytes = calculateStorageUsageBytes()
                if (usedBytes <= limitBytes) return@withLock 0L

                val candidates = events
                    .filter { it.mediaUri != null || it.audioUri != null || it.videoUri != null }
                    .sortedBy { it.timestamp }

                var freedBytes = 0L
                for (event in candidates) {
                    if (usedBytes <= limitBytes) break
                    val removedBytes = deleteEventMedia(event) ?: continue
                    eventDao.clearEventMedia(event.id)
                    freedBytes += removedBytes
                    usedBytes = (usedBytes - removedBytes).coerceAtLeast(0L)
                }

                if (freedBytes > 0 && BuildConfig.DEBUG) {
                    Log.d(
                        "MediaStorageRepository",
                        "Storage cleanup freed $freedBytes bytes; usage=$usedBytes limit=$limitBytes"
                    )
                }
                freedBytes
            }
        }

    private fun capturesDir(): File = File(context.filesDir, "captures")

    private fun audioCapturesDir(): File = File(context.filesDir, "audio_captures")

    private fun mediaDirectories(): List<File> = listOf(capturesDir(), audioCapturesDir())

    private fun calculateStorageUsageBytes(): Long {
        var total = 0L
        mediaDirectories().forEach { dir ->
            dir.listFiles()?.forEach { file ->
                if (file.isFile) total += file.length()
            }
        }
        return total
    }

    private fun referencePaths(events: List<EventEntity>): Set<String> {
        val paths = mutableSetOf<String>()
        events.forEach { event ->
            listOfNotNull(event.mediaUri, event.audioUri, event.videoUri).forEach { uriString ->
                canonicalPathOrNull(uriString)?.let { paths.add(it) }
            }
        }
        return paths
    }

    private fun deleteOrphanFiles(referenced: Set<String>, gracePeriodMs: Long): Int {
        val now = System.currentTimeMillis()
        var deleted = 0
        for (dir in mediaDirectories()) {
            val files = dir.listFiles() ?: continue
            for (file in files) {
                if (!file.isFile) continue
                val canonical = canonicalPathOrNull(file.absolutePath) ?: file.absolutePath
                if (canonical in referenced) continue
                if (gracePeriodMs > 0 && now - file.lastModified() < gracePeriodMs) continue
                if (file.delete()) deleted++
            }
        }
        return deleted
    }

    private fun deleteEventMedia(event: EventEntity): Long? {
        val uriStrings = listOfNotNull(event.mediaUri, event.audioUri, event.videoUri)
        if (uriStrings.isEmpty()) return null

        val files = uriStrings.map { uriString ->
            resolveMediaFile(uriString) ?: return null
        }
        var removedBytes = 0L
        var allDeleted = true
        for (file in files) {
            if (!file.exists()) continue
            val length = file.length()
            if (file.delete()) {
                removedBytes += length
            } else {
                allDeleted = false
            }
        }
        return if (allDeleted) removedBytes else null
    }

    private fun resolveMediaFile(uriString: String): File? {
        val canonical = canonicalPathOrNull(uriString) ?: return null
        val dirPrefixes = mediaDirectories().map { it.canonicalPath + File.separator }
        if (dirPrefixes.none { canonical.startsWith(it) }) return null
        return File(canonical)
    }

    private fun canonicalPathOrNull(uriString: String): String? {
        return try {
            val rawPath = if (uriString.startsWith("file:")) {
                URI(uriString).path ?: uriString
            } else {
                uriString
            }
            File(rawPath).canonicalPath
        } catch (e: Exception) {
            null
        }
    }
}
