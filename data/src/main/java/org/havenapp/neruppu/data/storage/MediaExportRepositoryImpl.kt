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

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.havenapp.neruppu.domain.model.EvidenceKind
import org.havenapp.neruppu.domain.util.MediaFileNames
import org.havenapp.neruppu.domain.repository.MediaExportRepository
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaExportRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : MediaExportRepository {

    override suspend fun exportToGallery(uri: String, kind: EvidenceKind): Result<Unit> =
        runCatching {
            withContext(Dispatchers.IO) {
                val source = File(uri)
                if (!source.exists()) error("Source media not found: $uri")
                val mimeType = when (kind) {
                    EvidenceKind.PHOTO -> "image/jpeg"
                    EvidenceKind.VIDEO -> "video/mp4"
                    EvidenceKind.AUDIO -> "audio/mp4"
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    exportWithMediaStore(source, kind, mimeType)
                } else {
                    exportLegacy(source, kind, mimeType)
                }
            }
        }

    private fun exportWithMediaStore(source: File, kind: EvidenceKind, mimeType: String) {
        val resolver = context.contentResolver
        val collection = when (kind) {
            EvidenceKind.PHOTO -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            EvidenceKind.VIDEO -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            EvidenceKind.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val relativePath = when (kind) {
            EvidenceKind.PHOTO -> "${Environment.DIRECTORY_PICTURES}/Neruppu/"
            EvidenceKind.VIDEO -> "${Environment.DIRECTORY_MOVIES}/Neruppu/"
            EvidenceKind.AUDIO -> "${Environment.DIRECTORY_MUSIC}/Neruppu/"
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, MediaFileNames.exportName(source, kind.name.lowercase()))
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val item = resolver.insert(collection, values) ?: error("Unable to create gallery entry")
        try {
            resolver.openOutputStream(item)?.use { output ->
                source.inputStream().use { input -> input.copyTo(output) }
            } ?: error("Unable to open gallery output stream")
            val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            resolver.update(item, done, null, null)
        } catch (e: Exception) {
            resolver.delete(item, null, null)
            throw e
        }
    }

    @Suppress("DEPRECATION")
    private fun exportLegacy(source: File, kind: EvidenceKind, mimeType: String) {
        val directoryType = when (kind) {
            EvidenceKind.PHOTO -> Environment.DIRECTORY_PICTURES
            EvidenceKind.VIDEO -> Environment.DIRECTORY_MOVIES
            EvidenceKind.AUDIO -> Environment.DIRECTORY_MUSIC
        }
        val directory = File(Environment.getExternalStoragePublicDirectory(directoryType), "Neruppu")
        if (!directory.exists() && !directory.mkdirs()) {
            error("Unable to create export directory")
        }
        val exportName = MediaFileNames.exportName(source, kind.name.lowercase())
        var destination = File(directory, exportName)
        if (destination.exists()) {
            val base = exportName.substringBeforeLast('.', exportName)
            val extension = exportName.substringAfterLast('.', "").let { if (it.isBlank()) "" else ".$it" }
            destination = File(directory, "${base}_${System.currentTimeMillis()}$extension")
        }
        source.copyTo(destination, overwrite = false)
        MediaScannerConnection.scanFile(
            context,
            arrayOf(destination.absolutePath),
            arrayOf(mimeType),
            null
        )
    }
}
