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
import io.mockk.verify
import kotlinx.coroutines.runBlocking
import org.havenapp.neruppu.domain.model.AlertPayload
import org.havenapp.neruppu.domain.model.MediaFile
import org.havenapp.neruppu.domain.model.SensorType
import org.havenapp.neruppu.domain.util.NtfyConfig
import org.junit.After
import org.junit.Assert.assertFalse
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
    private val quotaTracker = mockk<NtfyQuotaTracker>(relaxed = true)
    private val activeSensors = mockk<NtfyActiveSensors>()
    private lateinit var transport: NtfyAlertTransport

    @Before
    fun setup() {
        transport = NtfyAlertTransport(apiClient, configStore, quotaTracker, activeSensors)
        every { configStore.isComplete } returns true
        every { configStore.attachMedia } returns false
        every { activeSensors.enabledLabels() } returns listOf("Camera motion", "Microphone")
        every { activeSensors.recordingDetails() } returns listOf(
            "Photos: All sensor events",
            "Videos: 10 s, Motion detection only",
            "Audio: 5 s, Sound events only"
        )
        every { activeSensors.cooldownSeconds() } returns 30
        every { quotaTracker.canUpload(any()) } returns true
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `TC-NTFY-01 text alert publishes clear sensor-titled text with active sensors`() = runBlocking {
        coEvery { apiClient.publishText(any(), any(), any()) } returns Result.success(Unit)
        val payload = AlertPayload.TextAlert(SensorType.CAMERA_MOTION, "Motion detected (167% of threshold)", 1000L)

        val result = transport.send(payload)

        assertTrue(result.isSuccess)
        coVerify {
            apiClient.publishText(
                text = match {
                    it.contains("Motion detected (167% of threshold).") &&
                        it.contains("---") &&
                        it.contains("Active sensors: Camera motion, Microphone") &&
                        it.contains("- Photos: All sensor events") &&
                        it.contains("- Videos: 10 s, Motion detection only") &&
                        it.contains("- Audio: 5 s, Sound events only") &&
                        it.contains("Media upload: Disabled") &&
                        it.contains("Cooldown: 30 s") &&
                        !it.contains("Security Alert") &&
                        !it.contains("12.34")
                },
                title = match { it.contains("Camera motion") },
                priority = NtfyConfig.PRIORITY_HIGH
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
        coEvery { apiClient.publishText(any(), any(), any()) } returns Result.success(Unit)

        val result = transport.send(payload)

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { apiClient.publishText(any(), any(), any()) }
        coVerify(exactly = 0) { apiClient.publishAttachment(any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `TC-NTFY-03 media alert with attachMedia publishes attachment and records quota`() = runBlocking {
        every { configStore.attachMedia } returns true
        val file = tempFolder.newFile("clip.mp4").apply { writeBytes(byteArrayOf(4, 5, 6)) }
        val payload = AlertPayload.MediaAlert(
            SensorType.MICROPHONE,
            "Acoustic spike detected: 1234",
            MediaFile(file.absolutePath, "audio/mp4", 3L, 1000L),
            1000L
        )
        coEvery { apiClient.publishAttachment(any(), any(), any(), any(), any(), any()) } returns Result.success(Unit)

        val result = transport.send(payload)

        assertTrue(result.isSuccess)
        assertTrue(file.exists())
        coVerify {
            apiClient.publishAttachment(
                bytes = byteArrayOf(4, 5, 6),
                mimeType = "audio/mp4",
                fileName = match { it.matches(Regex("alert-audio-\\d{4}-\\d{2}-\\d{2}-\\d{6}\\.mp4")) },
                message = match {
                    it.contains("Sound detected.") &&
                        it.contains("Active sensors: Camera motion, Microphone") &&
                        it.contains("Media upload: Enabled") &&
                        !it.contains("\n") &&
                        !it.contains("1234")
                },
                title = match { it.contains("Microphone") },
                priority = NtfyConfig.PRIORITY_HIGH
            )
        }
        verify { quotaTracker.recordUpload(3L) }
    }

    @Test
    fun `TC-NTFY-04 unconfigured transport skips dispatch`() = runBlocking {
        every { configStore.isComplete } returns false
        val payload = AlertPayload.TextAlert(SensorType.CAMERA_MOTION, "Motion", 1000L)

        val result = transport.send(payload)

        assertTrue(result.isSuccess)
        coVerify(exactly = 0) { apiClient.publishText(any(), any(), any()) }
    }

    @Test
    fun `TC-NTFY-05 attachment failure falls back to text and reports quota limits`() = runBlocking {
        every { configStore.attachMedia } returns true
        val file = tempFolder.newFile("clip.mp4").apply { writeBytes(byteArrayOf(1)) }
        val payload = AlertPayload.MediaAlert(
            SensorType.ACCELEROMETER,
            "Physical motion detected: Magnitude 3.123456789",
            MediaFile(file.absolutePath, "audio/mp4", 1L, 1000L),
            1000L
        )
        coEvery { apiClient.publishAttachment(any(), any(), any(), any(), any(), any()) } returns
            Result.failure(RuntimeException("HTTP 413"))
        coEvery { apiClient.publishText(any(), any(), any()) } returns Result.success(Unit)

        val result = transport.send(payload)

        assertTrue(result.isSuccess)
        coVerify {
            apiClient.publishText(
                text = match {
                    it.contains("Movement detected.") &&
                        !it.contains("3.123456789") &&
                        it.contains("Media not uploaded") &&
                        it.contains("250 messages/day") &&
                        it.contains("2 MB per file") &&
                        it.contains("20 MB per 3 hours") &&
                        it.contains("self-hosted")
                },
                title = match { it.contains("Accelerometer") },
                priority = NtfyConfig.PRIORITY_HIGH
            )
        }
        verify(exactly = 0) { quotaTracker.recordUpload(any()) }
    }

    @Test
    fun `TC-NTFY-06 testConnection delegates to API client`() = runBlocking {
        coEvery { apiClient.testConnection() } returns Result.success(Unit)

        assertTrue(transport.testConnection().isSuccess)
        coVerify { apiClient.testConnection() }
    }

    @Test
    fun `TC-NTFY-07 file rejected by quota sends text fallback without attachment`() = runBlocking {
        every { configStore.attachMedia } returns true
        every { quotaTracker.canUpload(any()) } returns false
        val file = tempFolder.newFile("big.mp4").apply { writeBytes(ByteArray(4)) }
        val payload = AlertPayload.MediaAlert(
            SensorType.LIGHT,
            "Light change detected: 123 lux",
            MediaFile(file.absolutePath, "audio/mp4", 4L, 1000L),
            1000L
        )
        coEvery { apiClient.publishText(any(), any(), any()) } returns Result.success(Unit)

        val result = transport.send(payload)

        assertTrue(result.isSuccess)
        coVerify(exactly = 0) { apiClient.publishAttachment(any(), any(), any(), any(), any(), any()) }
        coVerify {
            apiClient.publishText(
                text = match {
                    it.contains("Light change detected.") &&
                        !it.contains("123 lux") &&
                        it.contains("Media not uploaded") &&
                        it.contains("20 MB per 3 hours")
                },
                title = match { it.contains("Light") },
                priority = NtfyConfig.PRIORITY_HIGH
            )
        }
    }

    @Test
    fun `TC-NTFY-08 quota check failure does not mark attachment successful`() = runBlocking {
        every { configStore.attachMedia } returns true
        every { quotaTracker.canUpload(any()) } returns true
        val file = tempFolder.newFile("photo.jpg").apply { writeBytes(byteArrayOf(9, 8)) }
        val payload = AlertPayload.MediaAlert(
            SensorType.CAMERA_MOTION,
            "Motion",
            MediaFile(file.absolutePath, "image/jpeg", 2L, 1000L),
            1000L
        )
        coEvery { apiClient.publishAttachment(any(), any(), any(), any(), any(), any()) } returns
            Result.failure(RuntimeException("HTTP 500"))
        coEvery { apiClient.publishText(any(), any(), any()) } returns Result.success(Unit)

        val result = transport.send(payload)

        assertTrue(result.isSuccess)
        verify(exactly = 0) { quotaTracker.recordUpload(any()) }
        assertFalse(result.isFailure)
    }
}
