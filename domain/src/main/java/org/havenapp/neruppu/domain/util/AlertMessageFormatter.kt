package org.havenapp.neruppu.domain.util

import org.havenapp.neruppu.domain.model.AlertPayload
import org.havenapp.neruppu.domain.model.SensorType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class AlertContentSettings(
    val activeSensors: List<String>,
    val recordingDetails: List<String>,
    val mediaUploadEnabled: Boolean,
    val cooldownSeconds: Int
)

data class AlertContent(
    val title: String,
    val body: String
)

object AlertMessageFormatter {
    private val TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        .withZone(ZoneId.systemDefault())
    private val INTENSITY_REGEX = Regex("""(\d+)% of threshold""")
    private val BATTERY_PERCENT_REGEX = Regex("""Battery low:\s*(\d+)%""")

    fun format(payload: AlertPayload): String = formatCompact(payload)

    fun formatText(payload: AlertPayload): String {
        val content = formatAlert(payload)
        return "${content.title}\n${content.body}"
    }

    fun formatCompact(payload: AlertPayload): String {
        val content = formatAlert(payload, settings = null)
        return "${content.title}: ${content.body}"
    }

    fun formatAlert(
        payload: AlertPayload,
        settings: AlertContentSettings? = payload.settings
    ): AlertContent {
        val time = TIME_FORMATTER.format(Instant.ofEpochMilli(payload.timestamp))
        val intensity = INTENSITY_REGEX.find(payload.message)?.groupValues?.getOrNull(1)
        val trigger = conciseMessage(payload).trimEnd('.')
        val body = buildString {
            if (intensity != null) append(trigger).append(" (").append(intensity).append("% of threshold).")
            else append(trigger).append('.')
            append("\nTime: ").append(time)
            if (settings != null) {
                append("\n\n---\n")
                append("Active sensors: ").append(settings.activeSensors.joinToString(", ").ifEmpty { "None" })
                append("\nRecordings:\n")
                settings.recordingDetails.forEach { append("- ").append(it).append('\n') }
                append("Media upload: ").append(if (settings.mediaUploadEnabled) "Enabled" else "Disabled")
                append("\nCooldown: ").append(settings.cooldownSeconds).append(" s")
            }
        }
        return AlertContent(
            title = "Neruppu - ${sensorDisplayName(payload.sensorType)}",
            body = body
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
        "CAMERA_MOTION" -> "Motion detected"
        "MICROPHONE" -> "Sound detected"
        "LIGHT" -> "Light change detected"
        "ACCELEROMETER" -> "Movement detected"
        "BAROMETER" -> "Pressure change detected"
        "HEARTBEAT" -> "Guard is still running"
        "BATTERY" -> BATTERY_PERCENT_REGEX.find(payload.message)?.groupValues?.getOrNull(1)
            ?.let { "Battery level is low ($it%)" }
            ?: "Battery level is low"
        "WIFI" -> "Wi-Fi connection lost"
        "MONITORING_START" -> "Guarding is now active"
        "MONITORING_STOP" -> "Guarding is now off"
        else -> payload.message.lineSequence().firstOrNull().orEmpty()
            .substringBefore(':').trim().ifEmpty { "Event detected" }
    }
}
