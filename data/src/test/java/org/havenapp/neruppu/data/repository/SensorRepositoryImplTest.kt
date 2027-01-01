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

package org.havenapp.neruppu.data.repository

import android.content.Context
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.havenapp.neruppu.data.local.dao.EventDao
import org.havenapp.neruppu.data.local.entity.EventEntity
import org.havenapp.neruppu.domain.model.EvidenceKind
import org.havenapp.neruppu.domain.model.SensorType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Instant

class SensorRepositoryImplTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val eventDao = mockk<EventDao>()
    private val context = mockk<Context>(relaxed = true)
    private val repository = SensorRepositoryImpl(context, eventDao)

    private fun entity(
        id: Long,
        mediaUri: String? = null,
        videoUri: String? = null,
        audioUri: String? = null
    ) = EventEntity(
        id = id,
        timestamp = Instant.ofEpochMilli(1000L + id),
        sensorType = SensorType.CAMERA_MOTION,
        description = "Motion detected",
        mediaUri = mediaUri,
        audioUri = audioUri,
        videoUri = videoUri
    )

    @Test
    fun `TC-REPO-01 getEvidence flattens existing photo and video evidence with filters`() = runBlocking {
        val photo1 = tempFolder.newFile("photo1.jpg")
        val photo2 = tempFolder.newFile("photo2.jpg")
        val video2 = tempFolder.newFile("video2.mp4")
        every { eventDao.observeEvidenceEvents() } returns flowOf(
            listOf(
                entity(2L, mediaUri = photo2.absolutePath, videoUri = video2.absolutePath),
                entity(1L, mediaUri = photo1.absolutePath)
            )
        )

        val all = repository.getEvidence("All").first()
        assertEquals(3, all.size)
        assertEquals(listOf(EvidenceKind.PHOTO, EvidenceKind.VIDEO, EvidenceKind.PHOTO), all.map { it.kind })
        assertEquals(listOf(2L, 2L, 1L), all.map { it.eventId })

        val photos = repository.getEvidence("Photos").first()
        assertEquals(2, photos.size)
        assertTrue(photos.all { it.kind == EvidenceKind.PHOTO })

        val videos = repository.getEvidence("Videos").first()
        assertEquals(1, videos.size)
        assertEquals(video2.absolutePath, videos.single().uri)
    }

    @Test
    fun `getEvidence hides media whose file was deleted`() = runBlocking {
        val existing = tempFolder.newFile("still-there.mp4")
        val deleted = File(tempFolder.root, "gone.jpg").absolutePath
        every { eventDao.observeEvidenceEvents() } returns flowOf(
            listOf(entity(3L, mediaUri = deleted, videoUri = existing.absolutePath))
        )

        val all = repository.getEvidence("All").first()

        assertEquals(1, all.size)
        assertEquals(EvidenceKind.VIDEO, all.single().kind)
        assertEquals(existing.absolutePath, all.single().uri)
    }

    @Test
    fun `TC-REPO-02 updateEventVideo persists the video path`() = runBlocking {
        val existing = entity(5L)
        coEvery { eventDao.getEventById(5L) } returns existing
        val updated = slot<EventEntity>()
        coEvery { eventDao.updateEvent(capture(updated)) } returns Unit

        repository.updateEventVideo(5L, "/tmp/captures/neruppu_video_5.mp4")

        assertEquals("/tmp/captures/neruppu_video_5.mp4", updated.captured.videoUri)
    }

    @Test
    fun `TC-REPO-03 clearEvents with deleteFiles removes photo video and audio files`() = runBlocking {
        val image = tempFolder.newFile("photo.jpg")
        val video = tempFolder.newFile("video.mp4")
        val audio = tempFolder.newFile("audio.mp4")
        coEvery { eventDao.getEventsPage(0, 100) } returns listOf(
            entity(
                id = 1L,
                mediaUri = image.absolutePath,
                videoUri = video.absolutePath,
                audioUri = audio.absolutePath
            )
        )
        coEvery { eventDao.getEventsPage(100, 100) } returns emptyList()
        coEvery { eventDao.clearEvents() } returns Unit

        repository.clearEvents(deleteFiles = true)

        assertFalse(image.exists())
        assertFalse(video.exists())
        assertFalse(audio.exists())
        coVerify { eventDao.clearEvents() }
    }

    @Test
    fun `TC-REPO-04 deleteEvidenceItems deletes file but keeps URI on event`() = runBlocking {
        val image = tempFolder.newFile("photo.jpg")
        val video = tempFolder.newFile("video.mp4")
        val existing = entity(7L, mediaUri = image.absolutePath, videoUri = video.absolutePath)
        coEvery { eventDao.getEventById(7L) } returns existing
        val updated = slot<EventEntity>()
        coEvery { eventDao.updateEvent(capture(updated)) } returns Unit

        repository.deleteEvidenceItems(listOf(7L to EvidenceKind.PHOTO))

        assertFalse(image.exists())
        assertTrue(video.exists())
        assertEquals(image.absolutePath, updated.captured.mediaUri)
        assertEquals(video.absolutePath, updated.captured.videoUri)
    }
}
