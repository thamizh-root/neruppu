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

package org.havenapp.neruppu.domain.util

import java.net.URI

object NtfyConfig {
    const val DEFAULT_SERVER_URL = "https://ntfy.sh"
    const val NOTIFICATION_TITLE = "Neruppu Security Alert"
    const val TEST_NOTIFICATION = "Neruppu test notification"
    const val MAX_FILE_BYTES = 2L * 1024 * 1024
    const val MAX_WINDOW_BYTES = 20L * 1024 * 1024
    const val QUOTA_WINDOW_MS = 3L * 60 * 60 * 1000
    const val PRIORITY_LOW = "low"
    const val PRIORITY_HIGH = "high"
    const val SERVER_LIMITS_HELP = "ntfy.sh limits: 250 messages per day and 20 MB per 3 hours per topic or IP, and 2 MB per file. These limits apply only to ntfy.sh, not to self-hosted ntfy servers. Creating a free ntfy account lets you track your limits."
    const val MEDIA_QUOTA_FALLBACK = "Media not uploaded: ntfy.sh quota may be exceeded (max 250 messages/day, 2 MB per file, 20 MB per 3 hours per account or IP). These limits apply only to ntfy.sh, not to self-hosted servers."
    const val TOKEN_HELP = "Optional. Only needed to publish to your private topics on an ntfy account; leave empty for public topics."
    const val TOPIC_HELP = "Use a hard-to-guess topic. Anyone who knows it can read your alerts; tap Generate to create a random one."
    const val MEDIA_WARNING = "No end-to-end encryption: the ntfy server administrator and anyone who knows the topic can read alerts and attachments."

    private val TOPIC_PATTERN = Regex("^[-_A-Za-z0-9]{1,64}$")

    fun isValidTopic(topic: String): Boolean = TOPIC_PATTERN.matches(topic)

    fun normalizeServerUrl(rawValue: String): Result<String> = runCatching {
        var value = rawValue.trim()
        if (value.isEmpty()) value = DEFAULT_SERVER_URL
        if (!value.contains("://")) value = "https://$value"
        val schemeEnd = value.indexOf("://")
        val scheme = value.substring(0, schemeEnd)
        if (!scheme.equals("https", ignoreCase = true)) {
            error("Only HTTPS ntfy servers are supported")
        }
        val remainder = value.substring(schemeEnd + 3).trimEnd('/')
        if (remainder.isBlank()) error("Invalid ntfy server URL")
        val uri = URI("https://$remainder")
        if (uri.host.isNullOrBlank()) error("Invalid ntfy server URL")
        if (uri.rawQuery != null || uri.rawFragment != null) error("Invalid ntfy server URL")
        "https://$remainder"
    }
}
