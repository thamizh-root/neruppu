package org.havenapp.neruppu.data.ntfy

import org.havenapp.neruppu.domain.model.AlertPayload
import org.havenapp.neruppu.domain.util.AlertMessageFormatter
import org.havenapp.neruppu.domain.util.AlertContentSettings

data class NtfyFormattedAlert(
    val title: String,
    val body: String,
    val priority: String
)

object NtfyAlertFormatter {
    fun format(
        payload: AlertPayload,
        activeSensors: List<String>,
        recordingDetails: List<String>,
        mediaUploadEnabled: Boolean,
        cooldownSeconds: Int
    ): NtfyFormattedAlert {
        val content = AlertMessageFormatter.formatAlert(
            payload,
            AlertContentSettings(activeSensors, recordingDetails, mediaUploadEnabled, cooldownSeconds)
        )
        return NtfyFormattedAlert(
            title = content.title,
            body = content.body,
            priority = AlertMessageFormatter.priorityFor(payload.sensorType)
        )
    }
}
