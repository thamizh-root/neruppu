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

package org.havenapp.neruppu.domain.usecase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.havenapp.neruppu.domain.model.MediaFile
import org.havenapp.neruppu.domain.model.SensorEvent
import org.havenapp.neruppu.domain.model.SensorType
import org.havenapp.neruppu.domain.repository.MediaStorageRepository
import org.havenapp.neruppu.domain.repository.SensorRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class HandleSensorEventUseCaseTest {

    private val mediaStorage = mockk<MediaStorageRepository>()
    private val sensorRepository = mockk<SensorRepository>()

    private lateinit var useCase: HandleSensorEventUseCase

    @Before
    fun setup() {
        useCase = HandleSensorEventUseCase(mediaStorage, sensorRepository)
        coEvery { sensorRepository.saveEvent(any()) } returns 1L
    }

    @Test
    fun `TC-ORCH-01 Image is saved locally if present`() = runBlocking {
        val sensorEvent = SensorEvent(
            sensorType = SensorType.CAMERA_MOTION,
            description = "Motion",
            timestamp = 1000L,
            imageBytes = byteArrayOf(1, 2, 3)
        )
        val mockMedia = MediaFile("path", "image/jpeg", 3L, 1000L)
        coEvery { mediaStorage.saveImage(any(), any()) } returns Result.success(mockMedia)

        useCase.execute(sensorEvent)

        coVerify { mediaStorage.saveImage(byteArrayOf(1, 2, 3), 1000L) }
        coVerify { sensorRepository.saveEvent(match { it.mediaUri == "path" }) }
    }

    @Test
    fun `TC-ORCH-02 Event is logged in database`() = runBlocking {
        val sensorEvent = SensorEvent(
            sensorType = SensorType.LIGHT,
            description = "Bright",
            timestamp = 1000L
        )

        useCase.execute(sensorEvent)

        coVerify { sensorRepository.saveEvent(match { it.sensorType == SensorType.LIGHT && it.description == "Bright" }) }
    }

    @Test
    fun `TC-ORCH-03 Audio is saved locally if present`() = runBlocking {
        val sensorEvent = SensorEvent(
            sensorType = SensorType.MICROPHONE,
            description = "Noise",
            timestamp = 1000L,
            audioFile = File("test.mp4")
        )
        coEvery { mediaStorage.saveAudio(any(), any()) } returns Result.success(
            MediaFile("audio.mp4", "audio/mp4", 1L, 1000L)
        )

        useCase.execute(sensorEvent)

        coVerify { mediaStorage.saveAudio(any(), 1000L) }
        coVerify { sensorRepository.saveEvent(match { it.audioUri == "audio.mp4" }) }
    }

    @Test
    fun `TC-ORCH-04 Returns the saved event id`() = runBlocking {
        val result = useCase.execute(
            SensorEvent(SensorType.ACCELEROMETER, "Shake", 1000L)
        )

        assertTrue(result.isSuccess)
        assertEquals(1L, result.getOrThrow())
    }
}
