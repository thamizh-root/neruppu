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
import org.havenapp.neruppu.domain.util.NtfyConfig
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NtfyAlertTransport @Inject constructor(
    private val apiClient: NtfyApiClient,
    private val configStore: NtfyConfigStore,
    private val quotaTracker: NtfyQuotaTracker,
    private val activeSensors: NtfyActiveSensors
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
            val formatted = NtfyAlertFormatter.format(
                payload = payload,
                activeSensors = activeSensors.enabledLabels(),
                recordingDetails = activeSensors.recordingDetails(),
                mediaUploadEnabled = configStore.attachMedia,
                cooldownSeconds = activeSensors.cooldownSeconds()
            )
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
                if (!quotaTracker.canUpload(uploadBytes.size.toLong())) {
                    sendMediaQuotaFallback(formatted)
                } else {
                    val attachmentResult = apiClient.publishAttachment(
                        bytes = uploadBytes,
                        mimeType = payload.mediaFile.mimeType,
                        fileName = attachmentFileName(payload.mediaFile.mimeType, payload.timestamp),
                        message = singleLineMessage(formatted.body),
                        title = formatted.title,
                        priority = formatted.priority
                    )
                    if (attachmentResult.isFailure) {
                        if (BuildConfig.DEBUG) {
                            Log.w(
                                "NtfyAlertTransport",
                                "Attachment upload failed, falling back to text alert",
                                attachmentResult.exceptionOrNull()
                            )
                        }
                        sendMediaQuotaFallback(formatted)
                    } else {
                        quotaTracker.recordUpload(uploadBytes.size.toLong())
                    }
                }
            } else {
                apiClient.publishText(
                    text = formatted.body,
                    title = formatted.title,
                    priority = formatted.priority
                ).getOrThrow()
            }
            Unit
        }.onFailure {
            if (BuildConfig.DEBUG) {
                Log.e("NtfyAlertTransport", "Failed to send ntfy alert", it)
            }
        }
    }

    override suspend fun testConnection(): Result<Unit> = apiClient.testConnection()

    private suspend fun sendMediaQuotaFallback(formatted: NtfyFormattedAlert) {
        val fallbackMessage = "${formatted.body}\n\n${NtfyConfig.MEDIA_QUOTA_FALLBACK}"
        apiClient.publishText(
            text = fallbackMessage,
            title = formatted.title,
            priority = formatted.priority
        ).getOrThrow()
    }

    private fun singleLineMessage(body: String): String =
        body.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != "---" }
            .joinToString(" · ")
            .replace("Recordings: · - ", "Recordings: ")
            .replace(" · - ", "; ")

    private fun attachmentFileName(mimeType: String, timestampMs: Long): String {
        val time = FILE_TIME_FORMATTER.format(
            Instant.ofEpochMilli(timestampMs).atZone(ZoneId.systemDefault())
        )
        val kind = when {
            mimeType.startsWith("image/") -> "photo"
            mimeType.startsWith("video/") -> "video"
            mimeType.startsWith("audio/") -> "audio"
            else -> "media"
        }
        val extension = when {
            mimeType == "image/jpeg" -> "jpg"
            mimeType == "image/png" -> "png"
            mimeType == "image/webp" -> "webp"
            mimeType == "audio/mp4" -> "mp4"
            mimeType == "audio/mpeg" -> "mp3"
            mimeType == "video/mp4" -> "mp4"
            mimeType == "video/webm" -> "webm"
            else -> mimeType.substringAfter('/', "bin").substringBefore(';').filter { it.isLetterOrDigit() }.ifEmpty { "bin" }
        }
        return "alert-$kind-$time.$extension"
    }

    companion object {
        private val FILE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmmss")
    }
}
