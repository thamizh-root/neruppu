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

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll
import kotlinx.coroutines.runBlocking
import org.havenapp.neruppu.domain.model.AlertPayload
import org.havenapp.neruppu.domain.model.MediaFile
import org.havenapp.neruppu.domain.model.SensorType
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class NtfyAlertTransportTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private val apiClient = mockk<NtfyApiClient>()
    private val configStore = mockk<NtfyConfigStore>()
    private lateinit var transport: NtfyAlertTransport

    @Before
    fun setup() {
        transport = NtfyAlertTransport(apiClient, configStore)
        every { configStore.isComplete } returns true
        every { configStore.attachMedia } returns false
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `TC-NTFY-01 text alert publishes formatted text`() = runBlocking {
        coEvery { apiClient.publishText(any(), any()) } returns Result.success(Unit)
        val payload = AlertPayload.TextAlert(SensorType.CAMERA_MOTION, "Motion detected", 1000L)

        val result = transport.send(payload)

        assertTrue(result.isSuccess)
        coVerify {
            apiClient.publishText(
                match { it.contains("Security Alert") && it.contains("Motion detected") },
                any()
            )
        }
    }

    @Test
    fun `TC-NTFY-02 media alert without attachMedia sends text only`() = runBlocking {
        val file = tempFolder.newFile("photo.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val payload = AlertPayload.MediaAlert(
            SensorType.CAMERA_MOTION,
            "Motion",
            MediaFile(file.absolutePath, "image/jpeg", 3L, 1000L),
            1000L
        )
        coEvery { apiClient.publishText(any(), any()) } returns Result.success(Unit)

        val result = transport.send(payload)

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { apiClient.publishText(any(), any()) }
        coVerify(exactly = 0) { apiClient.publishAttachment(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `TC-NTFY-03 media alert with attachMedia publishes attachment and keeps file`() = runBlocking {
        every { configStore.attachMedia } returns true
        val file = tempFolder.newFile("clip.mp4").apply { writeBytes(byteArrayOf(4, 5, 6)) }
        val payload = AlertPayload.MediaAlert(
            SensorType.MICROPHONE,
            "Noise",
            MediaFile(file.absolutePath, "audio/mp4", 3L, 1000L),
            1000L
        )
        coEvery { apiClient.publishAttachment(any(), any(), any(), any(), any()) } returns Result.success(Unit)

        val result = transport.send(payload)

        assertTrue(result.isSuccess)
        assertTrue(file.exists())
        coVerify {
            apiClient.publishAttachment(
                bytes = byteArrayOf(4, 5, 6),
                mimeType = "audio/mp4",
                fileName = "alert.mp4",
                message = match { it.contains("Noise") },
                title = any()
            )
        }
    }

    @Test
    fun `TC-NTFY-04 unconfigured transport skips dispatch`() = runBlocking {
        every { configStore.isComplete } returns false
        val payload = AlertPayload.TextAlert(SensorType.CAMERA_MOTION, "Motion", 1000L)

        val result = transport.send(payload)

        assertTrue(result.isSuccess)
        coVerify(exactly = 0) { apiClient.publishText(any(), any()) }
    }

    @Test
    fun `TC-NTFY-05 attachment failure falls back to text with marker`() = runBlocking {
        every { configStore.attachMedia } returns true
        val file = tempFolder.newFile("clip.mp4").apply { writeBytes(byteArrayOf(1)) }
        val payload = AlertPayload.MediaAlert(
            SensorType.MICROPHONE,
            "Noise",
            MediaFile(file.absolutePath, "audio/mp4", 1L, 1000L),
            1000L
        )
        coEvery { apiClient.publishAttachment(any(), any(), any(), any(), any()) } returns
            Result.failure(RuntimeException("HTTP 500"))
        coEvery { apiClient.publishText(any(), any()) } returns Result.success(Unit)

        val result = transport.send(payload)

        assertTrue(result.isSuccess)
        coVerify {
            apiClient.publishText(
                match {
                    it.contains("Noise") &&
                        it.contains("Attachment upload failed - sent as text only")
                },
                any()
            )
        }
    }

    @Test
    fun `TC-NTFY-06 testConnection delegates to API client`() = runBlocking {
        coEvery { apiClient.testConnection() } returns Result.success(Unit)

        assertTrue(transport.testConnection().isSuccess)
        coVerify { apiClient.testConnection() }
    }
}
