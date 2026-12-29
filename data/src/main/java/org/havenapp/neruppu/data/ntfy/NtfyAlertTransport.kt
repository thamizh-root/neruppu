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

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.havenapp.neruppu.data.BuildConfig
import org.havenapp.neruppu.data.util.JpegCompressor
import org.havenapp.neruppu.domain.model.AlertPayload
import org.havenapp.neruppu.domain.transport.AlertTransport
import org.havenapp.neruppu.domain.util.AlertMessageFormatter
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NtfyAlertTransport @Inject constructor(
    private val apiClient: NtfyApiClient,
    private val configStore: NtfyConfigStore
) : AlertTransport {
    override val isConfigured: Boolean get() = configStore.isComplete

    override val attachesMedia: Boolean get() = configStore.attachMedia

    override suspend fun send(payload: AlertPayload): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isConfigured) {
                if (BuildConfig.DEBUG) {
                    Log.w("NtfyAlertTransport", "Transport not configured, skipping alert.")
                }
                return@runCatching
            }
            val message = AlertMessageFormatter.format(payload)
            if (payload is AlertPayload.MediaAlert && configStore.attachMedia) {
                val file = File(payload.mediaFile.absolutePath)
                val bytes = file.readBytes()
                val uploadBytes = if (
                    payload.mediaFile.mimeType == "image/jpeg" && bytes.size > 800_000
                ) {
                    JpegCompressor.compressJpeg(bytes, targetKb = 800)
                } else {
                    bytes
                }
                val attachmentResult = apiClient.publishAttachment(
                    bytes = uploadBytes,
                    mimeType = payload.mediaFile.mimeType,
                    fileName = attachmentFileName(payload.mediaFile.mimeType),
                    message = message
                )
                if (attachmentResult.isFailure) {
                    if (BuildConfig.DEBUG) {
                        Log.w(
                            "NtfyAlertTransport",
                            "Attachment upload failed, falling back to text alert",
                            attachmentResult.exceptionOrNull()
                        )
                    }
                    val fallbackMessage = "$message\n\nAttachment upload failed - sent as text only"
                    apiClient.publishText(fallbackMessage).getOrThrow()
                }
            } else {
                apiClient.publishText(message).getOrThrow()
            }
            Unit
        }.onFailure {
            if (BuildConfig.DEBUG) {
                Log.e("NtfyAlertTransport", "Failed to send ntfy alert", it)
            }
        }
    }

    override suspend fun testConnection(): Result<Unit> = apiClient.testConnection()

    private fun attachmentFileName(mimeType: String): String = when {
        mimeType.startsWith("image/png") -> "alert.png"
        mimeType.startsWith("image/") -> "alert.jpg"
        else -> "alert.mp4"
    }
}
