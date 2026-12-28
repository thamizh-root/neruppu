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

package org.havenapp.neruppu.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import org.havenapp.neruppu.data.local.entity.EventEntity

@Dao
interface EventDao {
    @Query("""
        SELECT * FROM events WHERE (
            :filter = 'All'
            OR (:filter = 'Motion' AND sensorType IN ('CAMERA_MOTION', 'ACCELEROMETER'))
            OR (:filter = 'Sound'  AND sensorType = 'MICROPHONE')
            OR (:filter = 'Light'  AND sensorType = 'LIGHT')
            OR sensorType = :filter
        ) ORDER BY timestamp DESC
    """)
    fun getEventsPaging(filter: String): PagingSource<Int, EventEntity>

    @Query("""
        SELECT COUNT(*) FROM events WHERE (
            :filter = 'All'
            OR (:filter = 'Motion' AND sensorType IN ('CAMERA_MOTION', 'ACCELEROMETER'))
            OR (:filter = 'Sound'  AND sensorType = 'MICROPHONE')
            OR (:filter = 'Light'  AND sensorType = 'LIGHT')
            OR sensorType = :filter
        )
    """)
    fun observeEventCount(filter: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEvent(event: EventEntity): Long

    @Query("SELECT * FROM events WHERE id = :eventId")
    suspend fun getEventById(eventId: Long): EventEntity?

    @androidx.room.Update
    suspend fun updateEvent(event: EventEntity)

    @Query("SELECT * FROM events WHERE mediaUri IS NOT NULL OR videoUri IS NOT NULL OR audioUri IS NOT NULL ORDER BY timestamp DESC")
    fun observeEvidenceEvents(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events")
    suspend fun getAllEvents(): List<EventEntity>

    @Query("""
        UPDATE events SET
            photoDeletedReason = CASE WHEN mediaUri IS NOT NULL THEN 2 ELSE photoDeletedReason END,
            videoDeletedReason = CASE WHEN videoUri IS NOT NULL THEN 2 ELSE videoDeletedReason END,
            audioDeletedReason = CASE WHEN audioUri IS NOT NULL THEN 2 ELSE audioDeletedReason END,
            mediaUri = NULL,
            videoUri = NULL,
            audioUri = NULL
        WHERE id = :eventId
    """)
    suspend fun clearEventMedia(eventId: Long)

    @Query("SELECT * FROM events LIMIT :pageSize OFFSET :offset")
    suspend fun getEventsPage(offset: Int, pageSize: Int): List<EventEntity>

    @Query("DELETE FROM events")
    suspend fun clearEvents()

    @Query("SELECT * FROM events WHERE uploadStatusValue IN (1, 3) ORDER BY timestamp ASC LIMIT :limit")
    suspend fun getPendingUploadEvents(limit: Int): List<EventEntity>

    @Query("SELECT * FROM events ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastEventEntity(): EventEntity?

    suspend fun getLastEventTimestamp(): Long? {
        return getLastEventEntity()?.timestamp?.toEpochMilli()
    }
}
