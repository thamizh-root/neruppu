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

package org.havenapp.neruppu.data.matrix

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import org.havenapp.neruppu.data.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.havenapp.neruppu.domain.model.AlertPayload
import org.havenapp.neruppu.domain.transport.AlertTransport
import org.havenapp.neruppu.domain.util.AlertMessageFormatter
import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MatrixAlertTransport @Inject constructor(
    private val apiClient: MatrixApiClient,
    private val configStore: MatrixConfigStore,
) : AlertTransport {

    override val isConfigured: Boolean get() = configStore.isComplete

    override suspend fun send(payload: AlertPayload): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isConfigured) {
                if (BuildConfig.DEBUG) {
                    Log.w("MatrixAlertTransport", "Transport not configured, skipping alert.")
                }
                return@runCatching
            }
            if (BuildConfig.DEBUG) {
                Log.d("MatrixAlertTransport", "Sending alert payload type: ${payload::class.simpleName}")
            }
            when (payload) {
                 is AlertPayload.TextAlert -> {
                     val msg = AlertMessageFormatter.format(payload)
                    if (BuildConfig.DEBUG) {
                        Log.d("MatrixAlertTransport", "Sending text event...")
                    }
                    apiClient.sendTextEvent(msg).getOrThrow()
                    if (BuildConfig.DEBUG) {
                        Log.d("MatrixAlertTransport", "Text event sent successfully.")
                    }
                }

                 is AlertPayload.MediaAlert -> {
                     val textMsg = AlertMessageFormatter.format(payload)
                    if (BuildConfig.DEBUG) {
                        Log.d("MatrixAlertTransport", "Sending initial text alert...")
                    }
                    apiClient.sendTextEvent(textMsg).onFailure {
                        if (BuildConfig.DEBUG) {
                            Log.w("MatrixAlertTransport", "Initial text alert failed: ${it.message}")
                        }
                    }

                    val file = payload.mediaFile
                    if (BuildConfig.DEBUG) {
                        Log.d("MatrixAlertTransport", "Reading media file: ${file.absolutePath}")
                    }
                    val bytes = try {
                        File(file.absolutePath).readBytes()
                    } catch (e: Exception) {
                        if (BuildConfig.DEBUG) {
                            Log.e("MatrixAlertTransport", "Failed to read media file", e)
                        }
                        throw e
                    }
                    if (BuildConfig.DEBUG) {
                        Log.d("MatrixAlertTransport", "Read ${bytes.size} bytes.")
                    }

                    val uploadBytes = if (file.mimeType == "image/jpeg" && bytes.size > 800_000) {
                        if (BuildConfig.DEBUG) {
                            Log.d("MatrixAlertTransport", "Compressing image (${bytes.size} bytes)...")
                        }
                        compressJpeg(bytes, targetKb = 800)
                    } else bytes

                    val fileName = file.absolutePath.substringAfterLast("/")
                    if (BuildConfig.DEBUG) {
                        Log.d("MatrixAlertTransport", "Uploading media: $fileName (${uploadBytes.size} bytes)...")
                    }
                    val mxcUri = apiClient.uploadMedia(uploadBytes, file.mimeType, fileName)
                        .getOrThrow()

                    if (BuildConfig.DEBUG) {
                        Log.d("MatrixAlertTransport", "Media uploaded. MXC URI: $mxcUri. Sending media event...")
                    }
                    val mediaResult = if (file.mimeType.startsWith("image/")) {
                        apiClient.sendImageEvent(mxcUri, textMsg, file.mimeType)
                    } else if (file.mimeType.startsWith("video/")) {
                        apiClient.sendVideoEvent(mxcUri, textMsg, file.mimeType)
                    } else if (file.mimeType.startsWith("audio/")) {
                        apiClient.sendAudioEvent(mxcUri, textMsg, file.mimeType)
                    } else {
                        if (BuildConfig.DEBUG) {
                            Log.w("MatrixAlertTransport", "Unsupported media type: ${file.mimeType}")
                        }
                        Result.success(Unit)
                    }

                    mediaResult.getOrThrow()
                    if (BuildConfig.DEBUG) {
                        Log.d("MatrixAlertTransport", "Media event sent successfully.")
                    }
                }
            }
            Unit
        }.onFailure {
            if (BuildConfig.DEBUG) {
                Log.e("MatrixAlertTransport", "CRITICAL: Failed to send Matrix alert", it)
            }
        }
    }

    override suspend fun testConnection(): Result<Unit> = apiClient.testConnection()

    private fun compressJpeg(bytes: ByteArray, targetKb: Int): ByteArray {
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return bytes
        var scaled: Bitmap? = null
        return try {
            scaled = if (bitmap.width > 1280) {
                Bitmap.createScaledBitmap(bitmap, 1280,
                    (1280f * bitmap.height / bitmap.width).toInt(), true)
            } else null

            val targetBitmap = scaled ?: bitmap

            ByteArrayOutputStream().also { out ->
                var quality = 85
                do {
                    out.reset()
                    targetBitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    quality -= 10
                    if (out.size() <= targetKb * 1024) break
                } while (quality > 20)
            }.toByteArray()
        } finally {
            scaled?.recycle()
            bitmap.recycle()
        }
    }
}