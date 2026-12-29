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
