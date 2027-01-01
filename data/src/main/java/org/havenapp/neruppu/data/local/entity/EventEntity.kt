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

package org.havenapp.neruppu.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.havenapp.neruppu.domain.model.Event
import org.havenapp.neruppu.domain.model.MediaDeletionReason
import org.havenapp.neruppu.domain.model.SensorType
import org.havenapp.neruppu.domain.model.UploadStatus
import java.time.Instant

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Instant,
    val sensorType: SensorType,
    val description: String,
    val mediaUri: String?,
    val audioUri: String? = null,
    val videoUri: String? = null,
    val uploadStatusValue: Int = 1,
    val uploadTarget: String? = null,
    val uploadedAt: Long? = null,
    val failureReason: String? = null,
    val photoDeletedReason: Int = 0,
    val videoDeletedReason: Int = 0,
    val audioDeletedReason: Int = 0
) {
    val uploadStatus: UploadStatus get() = when (uploadStatusValue) {
        1 -> UploadStatus.PENDING
        2 -> UploadStatus.UPLOADED
        3 -> UploadStatus.FAILED
        else -> UploadStatus.PENDING
    }
}

fun EventEntity.toDomain(): Event = Event(
    id = id,
    timestamp = timestamp,
    sensorType = sensorType,
    description = description,
    mediaUri = mediaUri,
    audioUri = audioUri,
    videoUri = videoUri,
    uploadStatus = uploadStatus,
    uploadTarget = uploadTarget,
    uploadedAt = uploadedAt,
    failureReason = failureReason,
    photoDeletedReason = deletionReasonFromDb(photoDeletedReason),
    videoDeletedReason = deletionReasonFromDb(videoDeletedReason),
    audioDeletedReason = deletionReasonFromDb(audioDeletedReason)
)

fun Event.toEntity(): EventEntity = EventEntity(
    id = id,
    timestamp = timestamp,
    sensorType = sensorType,
    description = description,
    mediaUri = mediaUri,
    audioUri = audioUri,
    videoUri = videoUri,
    uploadStatusValue = when (uploadStatus) {
        UploadStatus.PENDING -> 1
        UploadStatus.UPLOADED -> 2
        UploadStatus.FAILED -> 3
    },
    uploadTarget = uploadTarget,
    uploadedAt = uploadedAt,
    failureReason = failureReason,
    photoDeletedReason = photoDeletedReason.toDbValue(),
    videoDeletedReason = videoDeletedReason.toDbValue(),
    audioDeletedReason = audioDeletedReason.toDbValue()
)

private fun deletionReasonFromDb(value: Int): MediaDeletionReason = when (value) {
    1 -> MediaDeletionReason.MANUAL
    2 -> MediaDeletionReason.AUTOMATIC
    else -> MediaDeletionReason.NONE
}

private fun MediaDeletionReason.toDbValue(): Int = when (this) {
    MediaDeletionReason.NONE -> 0
    MediaDeletionReason.MANUAL -> 1
    MediaDeletionReason.AUTOMATIC -> 2
}
