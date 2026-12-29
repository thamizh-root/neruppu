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

import org.havenapp.neruppu.domain.model.AlertPayload
import org.havenapp.neruppu.domain.model.SensorType
import org.havenapp.neruppu.domain.util.NtfyConfig
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class NtfyFormattedAlert(
    val title: String,
    val body: String,
    val priority: String
)

object NtfyAlertFormatter {
    private val TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        .withZone(ZoneId.systemDefault())
    private val INTENSITY_REGEX = Regex("""(\d+)% of threshold""")

    fun format(
        payload: AlertPayload,
        activeSensors: List<String>,
        recordingDetails: List<String>,
        mediaUploadEnabled: Boolean,
        cooldownSeconds: Int
    ): NtfyFormattedAlert {
        val time = TIME_FORMATTER.format(Instant.ofEpochMilli(payload.timestamp))
        val intensity = INTENSITY_REGEX.find(payload.message)?.groupValues?.getOrNull(1)
        val trigger = conciseMessage(payload).trimEnd('.')
        val body = buildString {
            if (intensity != null) {
                append(trigger).append(" (").append(intensity).append("% of threshold).")
            } else {
                append(trigger).append(".")
            }
            append("\nTime: ").append(time)
            append("\n\n---\n")
            append("Active sensors: ").append(activeSensors.joinToString(", ").ifEmpty { "None" })
            append("\nRecordings:\n")
            recordingDetails.forEach { line -> append("- ").append(line).append("\n") }
            append("Media upload: ").append(if (mediaUploadEnabled) "Enabled" else "Disabled")
            append("\nCooldown: ").append(cooldownSeconds).append(" s")
        }
        return NtfyFormattedAlert(
            title = "${NtfyConfig.NOTIFICATION_TITLE.split(" ").first()} - ${sensorDisplayName(payload.sensorType)}",
            body = body,
            priority = priorityFor(payload.sensorType)
        )
    }

    fun sensorDisplayName(type: SensorType): String = when (type.name) {
        "CAMERA_MOTION" -> "Camera motion"
        "MICROPHONE" -> "Microphone"
        "LIGHT" -> "Light"
        "ACCELEROMETER" -> "Accelerometer"
        "BAROMETER" -> "Barometer"
        "POWER" -> "Power"
        "WIFI" -> "Wi-Fi"
        "BATTERY" -> "Battery"
        "HEARTBEAT" -> "Heartbeat"
        "MONITORING_START" -> "Monitoring started"
        "MONITORING_STOP" -> "Monitoring stopped"
        else -> type.name.lowercase().replace('_', ' ').replaceFirstChar { it.titlecase() }
    }

    fun priorityFor(type: SensorType): String = when (type.name) {
        "HEARTBEAT", "MONITORING_START", "MONITORING_STOP" -> NtfyConfig.PRIORITY_LOW
        else -> NtfyConfig.PRIORITY_HIGH
    }

    private fun conciseMessage(payload: AlertPayload): String = when (payload.sensorType.name) {
        "CAMERA_MOTION" -> "Motion detected."
        "MICROPHONE" -> "Sound detected."
        "LIGHT" -> "Light change detected."
        "ACCELEROMETER" -> "Movement detected."
        "BAROMETER" -> "Pressure change detected."
        "HEARTBEAT" -> "Guard is still running."
        "BATTERY" -> "Battery level is low."
        "WIFI" -> "Wi-Fi connection lost."
        "MONITORING_START" -> "Guarding is now active."
        "MONITORING_STOP" -> "Guarding is now off."
        else -> payload.message.lineSequence().firstOrNull().orEmpty()
            .substringBefore(':').trim().ifEmpty { "Event detected." }
            .let { if (it.endsWith('.')) it else "$it." }
    }
}
