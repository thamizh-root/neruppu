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
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll
import kotlinx.coroutines.runBlocking
import org.havenapp.neruppu.data.local.dao.EventDao
import org.havenapp.neruppu.data.local.entity.EventEntity
import org.havenapp.neruppu.domain.model.SensorType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Instant

class MediaStorageRepositoryImplTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var filesDir: File
    private lateinit var eventDao: EventDao
    private lateinit var repository: MediaStorageRepositoryImpl

    @Before
    fun setup() {
        filesDir = tempFolder.newFolder("files")
        File(filesDir, "captures").mkdirs()
        File(filesDir, "audio_captures").mkdirs()

        val context = mockk<Context>()
        every { context.filesDir } returns filesDir

        eventDao = mockk(relaxed = true)
        repository = MediaStorageRepositoryImpl(context, eventDao)
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `TC-MSR-01 saveImage writes jpeg under captures`() = runBlocking {
        val bytes = ByteArray(2048) { 7 }
        val result = repository.saveImage(bytes, 1234L)

        assertTrue(result.isSuccess)
        val media = result.getOrThrow()
        assertEquals("neruppu_motion_1234.jpg", File(media.absolutePath).name)
        assertEquals("image/jpeg", media.mimeType)
        assertEquals(2048L, media.sizeBytes)
        assertEquals(filesDir.canonicalPath + "/captures/neruppu_motion_1234.jpg", File(media.absolutePath).canonicalPath)
    }

    @Test
    fun `TC-MSR-02 storage usage sums captures and audio captures`() = runBlocking {
        writeFile("captures/a.jpg", 100)
        writeFile("captures/b.jpg", 200)
        writeFile("audio_captures/c.mp4", 300)

        assertEquals(600L, repository.getStorageUsageBytes())
    }

    @Test
    fun `TC-MSR-03 orphan cleanup removes unreferenced old files only`() = runBlocking {
        val now = System.currentTimeMillis()
        val referenced = writeFile("captures/referenced.jpg", 100, now - 120_000)
        val oldOrphan = writeFile("captures/old.jpg", 100, now - 120_000)
        val freshOrphan = writeFile("captures/fresh.jpg", 100, now)
        val oldAudioOrphan = writeFile("audio_captures/old.mp4", 100, now - 120_000)

        coEvery { eventDao.getAllEvents() } returns listOf(
            event(1L, now - 300_000, media = referenced)
        )

        val deleted = repository.cleanupOrphanedMedia(gracePeriodMs = 60_000)

        assertEquals(2, deleted)
        assertTrue(referenced.exists())
        assertFalse(oldOrphan.exists())
        assertTrue(freshOrphan.exists())
        assertFalse(oldAudioOrphan.exists())
    }

    @Test
    fun `TC-MSR-04 enforce limit deletes oldest media and clears references`() = runBlocking {
        val now = System.currentTimeMillis()
        val oldest = writeFile("captures/oldest.jpg", 100, now - 300_000)
        val middle = writeFile("captures/middle.jpg", 100, now - 200_000)
        val newest = writeFile("captures/newest.jpg", 100, now - 100_000)
        val events = listOf(
            event(1L, now - 300_000, media = oldest),
            event(2L, now - 200_000, media = middle),
            event(3L, now - 100_000, media = newest)
        )
        coEvery { eventDao.getAllEvents() } returns events
        val cleared = mutableListOf<Long>()
        coEvery { eventDao.clearEventMedia(any()) } answers { cleared.add(firstArg()) }

        val freed = repository.enforceStorageLimit(limitBytes = 250)

        assertEquals(100L, freed)
        assertEquals(listOf(1L), cleared)
        assertFalse(oldest.exists())
        assertTrue(middle.exists())
        assertTrue(newest.exists())
        assertEquals(200L, repository.getStorageUsageBytes())
    }

    @Test
    fun `TC-MSR-05 enforce limit keeps newest media even below quota`() = runBlocking {
        val newest = writeFile("captures/newest.jpg", 300, System.currentTimeMillis() - 1_000)
        coEvery { eventDao.getAllEvents() } returns listOf(event(1L, 1_000L, media = newest))
        val cleared = mutableListOf<Long>()
        coEvery { eventDao.clearEventMedia(any()) } answers { cleared.add(firstArg()) }

        val freed = repository.enforceStorageLimit(limitBytes = 100)

        assertEquals(0L, freed)
        assertTrue(cleared.isEmpty())
        assertTrue(newest.exists())
    }

    @Test
    fun `TC-MSR-06 pending uploads are evicted after already uploaded media`() = runBlocking {
        val now = System.currentTimeMillis()
        val pendingOlder = writeFile("captures/pending.jpg", 100, now - 300_000)
        val uploadedNewer = writeFile("captures/uploaded.jpg", 100, now - 200_000)
        val newest = writeFile("captures/newest.jpg", 100, now - 100_000)
        val events = listOf(
            event(1L, now - 300_000, media = pendingOlder, uploadStatusValue = 1),
            event(2L, now - 200_000, media = uploadedNewer, uploadStatusValue = 2),
            event(3L, now - 100_000, media = newest, uploadStatusValue = 2)
        )
        coEvery { eventDao.getAllEvents() } returns events
        val cleared = mutableListOf<Long>()
        coEvery { eventDao.clearEventMedia(any()) } answers { cleared.add(firstArg()) }

        repository.enforceStorageLimit(limitBytes = 100)

        assertEquals(listOf(2L, 1L), cleared)
        assertFalse(uploadedNewer.exists())
        assertFalse(pendingOlder.exists())
        assertTrue(newest.exists())
    }

    @Test
    fun `TC-MSR-07 protected event media is kept during cleanup`() = runBlocking {
        val now = System.currentTimeMillis()
        val protected = writeFile("captures/old.jpg", 100, now - 300_000)
        val newer = writeFile("captures/newer.jpg", 100, now - 200_000)
        val newest = writeFile("captures/newest.jpg", 100, now - 100_000)
        val events = listOf(
            event(1L, now - 300_000, media = protected),
            event(2L, now - 200_000, media = newer),
            event(3L, now - 100_000, media = newest)
        )
        coEvery { eventDao.getAllEvents() } returns events
        val cleared = mutableListOf<Long>()
        coEvery { eventDao.clearEventMedia(any()) } answers { cleared.add(firstArg()) }

        repository.enforceStorageLimit(limitBytes = 100, protectedEventId = 1L)

        assertEquals(listOf(2L), cleared)
        assertTrue(protected.exists())
        assertFalse(newer.exists())
        assertTrue(newest.exists())
    }

    private fun writeFile(relativePath: String, sizeBytes: Int, modifiedAt: Long = System.currentTimeMillis()): File {
        val file = File(filesDir, relativePath)
        file.parentFile?.mkdirs()
        file.writeBytes(ByteArray(sizeBytes) { 1 })
        file.setLastModified(modifiedAt)
        return file
    }

    private fun event(
        id: Long,
        timestampMs: Long,
        media: File? = null,
        audio: File? = null,
        uploadStatusValue: Int = 2
    ): EventEntity = EventEntity(
        id = id,
        timestamp = Instant.ofEpochMilli(timestampMs),
        sensorType = SensorType.CAMERA_MOTION,
        description = "Motion",
        mediaUri = media?.absolutePath,
        audioUri = audio?.absolutePath,
        uploadStatusValue = uploadStatusValue
    )
}
