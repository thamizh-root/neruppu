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

import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.content.TextContent
import io.ktor.http.contentType
import org.havenapp.neruppu.domain.util.NtfyConfig
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NtfyApiClient @Inject constructor(
    private val configStore: NtfyConfigStore,
    private val client: HttpClient
) {
    private fun endpointUrl(): String {
        val baseUrl = NtfyConfig.normalizeServerUrl(configStore.serverUrl).getOrThrow()
        val topic = configStore.topic.trim()
        if (!NtfyConfig.isValidTopic(topic)) error("Invalid ntfy topic")
        return "$baseUrl/$topic"
    }

    private fun io.ktor.client.request.HttpRequestBuilder.addAuthorization() {
        val token = configStore.accessToken.trim()
        if (token.isNotEmpty()) {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
    }

    private fun String.toHeaderValue(): String = replace("\r\n", "\\n")
        .replace("\r", "\\n")
        .replace("\n", "\\n")
        .replace(Regex("[ \\t]+"), " ")
        .trim()

    private suspend fun requireSuccess(response: HttpResponse, operation: String) {
        if (response.status.value !in 200..299) {
            val body = runCatching { response.bodyAsText() }.getOrDefault("")
            val details = body.trim().take(200)
            error(
                "ntfy $operation failed: HTTP ${response.status.value}" +
                    if (details.isNotEmpty()) " ($details)" else ""
            )
        }
    }

    suspend fun publishText(
        text: String,
        title: String = NtfyConfig.NOTIFICATION_TITLE,
        priority: String? = null
    ): Result<Unit> = runCatching {
        val response = client.post(endpointUrl()) {
            addAuthorization()
            header("Title", title.toHeaderValue())
            if (priority != null) header("Priority", priority)
            setBody(TextContent(text, ContentType.Text.Plain))
        }
        requireSuccess(response, "publish")
    }

    suspend fun publishAttachment(
        bytes: ByteArray,
        mimeType: String,
        fileName: String,
        message: String,
        title: String = NtfyConfig.NOTIFICATION_TITLE,
        priority: String? = null
    ): Result<Unit> = runCatching {
        val response = client.put(endpointUrl()) {
            addAuthorization()
            header("Title", title.toHeaderValue())
            header("Message", message.toHeaderValue())
            header("Filename", fileName.toHeaderValue())
            if (priority != null) header("Priority", priority)
            contentType(ContentType.parse(mimeType))
            setBody(bytes)
        }
        requireSuccess(response, "publish attachment")
    }

    suspend fun testConnection(): Result<Unit> =
        publishText(NtfyConfig.TEST_NOTIFICATION)
}
