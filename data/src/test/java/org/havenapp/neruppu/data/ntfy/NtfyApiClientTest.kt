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
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll
import kotlinx.coroutines.runBlocking
import org.havenapp.neruppu.domain.util.NtfyConfig
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NtfyApiClientTest {
    private val configStore = mockk<NtfyConfigStore>()

    @Before
    fun setup() {
        every { configStore.serverUrl } returns "https://ntfy.sh/"
        every { configStore.topic } returns "my-secret-topic"
        every { configStore.accessToken } returns "tk_secret"
    }

    @After
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `TC-NTFY-API-01 publishes text as UTF-8 POST with auth and title`() = runBlocking {
        var method: HttpMethod? = null
        var url = ""
        var authorization = ""
        var title = ""
        var body = ""
        val engine = MockEngine { request ->
            method = request.method
            url = request.url.toString()
            authorization = request.headers[HttpHeaders.Authorization].orEmpty()
            title = request.headers["Title"].orEmpty()
            body = request.body.toByteArray().decodeToString()
            respond("{}", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }
        val api = NtfyApiClient(configStore, HttpClient(engine))

        val result = api.publishText("Alerte sécurité")

        assertTrue(result.isSuccess)
        assertEquals(HttpMethod.Post, method)
        assertEquals("https://ntfy.sh/my-secret-topic", url)
        assertEquals("Bearer tk_secret", authorization)
        assertEquals(NtfyConfig.NOTIFICATION_TITLE, title)
        assertEquals("Alerte sécurité", body)
    }

    @Test
    fun `TC-NTFY-API-02 publishes attachment as PUT with ntfy headers`() = runBlocking {
        var method: HttpMethod? = null
        var filename = ""
        var message = ""
        var contentType = ""
        var cacheHeader: String? = null
        var priority = ""
        var body = byteArrayOf()
        val engine = MockEngine { request ->
            method = request.method
            filename = request.headers["Filename"].orEmpty()
            message = request.headers["Message"].orEmpty()
            priority = request.headers["Priority"].orEmpty()
            contentType = request.body.contentType?.toString().orEmpty()
            cacheHeader = request.headers[HttpHeaders.CacheControl]
            body = request.body.toByteArray()
            respond("{}", HttpStatusCode.OK)
        }
        val api = NtfyApiClient(configStore, HttpClient(engine))

        val result = api.publishAttachment(
            bytes = byteArrayOf(1, 2, 3),
            mimeType = "audio/mp4",
            fileName = "alert.mp4",
            message = "Motion detected\n\n---\nActive sensors: Microphone",
            priority = "high"
        )

        assertTrue(result.isSuccess)
        assertEquals(HttpMethod.Put, method)
        assertEquals("alert.mp4", filename)
        assertEquals("Motion detected\\n\\n---\\nActive sensors: Microphone", message)
        assertTrue(contentType.startsWith("audio/mp4"))
        assertEquals(null, cacheHeader)
        assertEquals("high", priority)
        assertEquals(listOf<Byte>(1, 2, 3), body.toList())
    }

    @Test
    fun `TC-NTFY-API-03 non 2xx response returns failure with status and body`() = runBlocking {
        val engine = MockEngine {
            respond("error detail", HttpStatusCode.InternalServerError)
        }
        val api = NtfyApiClient(configStore, HttpClient(engine))

        val result = api.publishText("hello")

        assertTrue(result.isFailure)
        val message = result.exceptionOrNull()?.message.orEmpty()
        assertTrue(message.contains("500"))
        assertTrue(message.contains("error detail"))
    }

    @Test
    fun `TC-NTFY-API-04 rejects invalid HTTPS or topic before request`() = runBlocking {
        var called = false
        val engine = MockEngine {
            called = true
            respond("{}", HttpStatusCode.OK)
        }
        val api = NtfyApiClient(configStore, HttpClient(engine))

        every { configStore.serverUrl } returns "http://ntfy.sh"
        assertTrue(api.publishText("hello").isFailure)

        every { configStore.serverUrl } returns "https://ntfy.sh"
        every { configStore.topic } returns "bad topic"
        assertTrue(api.publishText("hello").isFailure)
        assertTrue(!called)
    }

    @Test
    fun `TC-NTFY-API-05 testConnection publishes short test notification`() = runBlocking {
        var body = ""
        val engine = MockEngine { request ->
            body = request.body.toByteArray().decodeToString()
            respond("{}", HttpStatusCode.OK)
        }
        val api = NtfyApiClient(configStore, HttpClient(engine))

        val result = api.testConnection()

        assertTrue(result.isSuccess)
        assertEquals(NtfyConfig.TEST_NOTIFICATION, body)
    }
}
