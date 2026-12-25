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

package org.havenapp.neruppu.ui.features.settings

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.havenapp.neruppu.domain.model.AlertPayload
import org.havenapp.neruppu.domain.model.AlertTarget
import org.havenapp.neruppu.domain.repository.AlertTargetRepository
import org.havenapp.neruppu.domain.repository.MatrixConfigRepository
import org.havenapp.neruppu.domain.repository.NtfyConfigRepository
import org.havenapp.neruppu.domain.repository.TelegramConfigRepository
import org.havenapp.neruppu.domain.transport.AlertTransport
import org.havenapp.neruppu.domain.util.NtfyConfig
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NtfySettingsViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val configRepository = TestNtfyConfigRepository()
    private val telegramConfigRepository = mockk<TelegramConfigRepository>(relaxed = true)
    private val matrixConfigRepository = mockk<MatrixConfigRepository>(relaxed = true)
    private val alertTargetRepository = mockk<AlertTargetRepository>(relaxed = true)
    private val alertTransport = mockk<AlertTransport>()

    private lateinit var viewModel: NtfySettingsViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { alertTransport.attachesMedia } returns false
        viewModel = NtfySettingsViewModel(
            configRepository = configRepository,
            telegramConfigRepository = telegramConfigRepository,
            matrixConfigRepository = matrixConfigRepository,
            alertTargetRepository = alertTargetRepository,
            alertTransport = alertTransport
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `TC-NTFY-VM-01 save normalizes URL and stores config without activating`() {
        viewModel.onServerUrlChange(" ntfy.example.com/ ")
        viewModel.onTopicChange("my-topic_123")
        viewModel.onTokenChange(" tk_secret ")
        viewModel.onAttachMediaChange(true)

        viewModel.saveConfig()

        assertEquals("https://ntfy.example.com", configRepository.serverUrl)
        assertEquals("my-topic_123", configRepository.topic)
        assertEquals("tk_secret", configRepository.accessToken)
        assertTrue(configRepository.attachMedia)
        assertTrue(viewModel.uiState.value.isSaved)
        assertEquals("https://ntfy.example.com", viewModel.uiState.value.serverUrl)
        verify(exactly = 0) { telegramConfigRepository.clear() }
        verify(exactly = 0) { matrixConfigRepository.clear() }
        verify(exactly = 0) { alertTargetRepository.setActiveTarget(any()) }
    }

    @Test
    fun `TC-NTFY-VM-06 activate clears other targets and selects NTFY`() {
        viewModel.onTopicChange("my-topic_123")
        assertTrue(viewModel.saveConfig())

        viewModel.activate()

        verify { telegramConfigRepository.clear() }
        verify { matrixConfigRepository.clear() }
        verify { alertTargetRepository.setActiveTarget(AlertTarget.NTFY) }
    }

    @Test
    fun `TC-NTFY-VM-02 invalid server or topic does not save or clear targets`() {
        viewModel.onServerUrlChange("http://ntfy.sh")
        viewModel.onTopicChange("valid-topic")

        viewModel.saveConfig()

        assertFalse(viewModel.uiState.value.isSaved)
        assertEquals(false, viewModel.uiState.value.testStatus?.success)
        assertTrue(viewModel.uiState.value.testStatus?.error?.contains("HTTPS") == true)
        verify(exactly = 0) { telegramConfigRepository.clear() }
        verify(exactly = 0) { matrixConfigRepository.clear() }
        verify(exactly = 0) { alertTargetRepository.setActiveTarget(any()) }

        viewModel.onServerUrlChange("https://ntfy.sh")
        viewModel.onTopicChange("bad topic")
        viewModel.saveConfig()

        assertFalse(viewModel.uiState.value.isSaved)
        assertTrue(viewModel.uiState.value.testStatus?.error?.contains("Topic") == true)
        verify(exactly = 0) { alertTargetRepository.setActiveTarget(any()) }
    }

    @Test
    fun `TC-NTFY-VM-03 generateTopic creates a valid five-word topic`() {
        viewModel.generateTopic()

        val topic = viewModel.uiState.value.topic
        assertEquals(5, topic.split("-").size)
        assertTrue(NtfyConfig.isValidTopic(topic))
    }

    @Test
    fun `TC-NTFY-VM-04 testConnection updates status`() {
        coEvery { alertTransport.testConnection() } returns Result.success(Unit)

        viewModel.testConnection()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(true, viewModel.uiState.value.testStatus?.success)
        coVerify { alertTransport.testConnection() }
    }

    @Test
    fun `TC-NTFY-VM-05 sendMockMessage publishes text alert`() {
        coEvery { alertTransport.send(any()) } returns Result.success(Unit)

        viewModel.sendMockMessage()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(true, viewModel.uiState.value.testStatus?.success)
        coVerify { alertTransport.send(match { it is AlertPayload.TextAlert && it.message.contains("test message") }) }
    }
}

private class TestNtfyConfigRepository : NtfyConfigRepository {
    override var serverUrl: String = NtfyConfig.DEFAULT_SERVER_URL
    override var topic: String = ""
    override var accessToken: String = ""
    override var attachMedia: Boolean = false
    override val isComplete: Boolean
        get() = NtfyConfig.normalizeServerUrl(serverUrl).isSuccess &&
            NtfyConfig.isValidTopic(topic)
    override fun clear() {
        serverUrl = NtfyConfig.DEFAULT_SERVER_URL
        topic = ""
        accessToken = ""
        attachMedia = false
    }
}
