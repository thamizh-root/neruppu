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

import org.havenapp.neruppu.domain.model.AlertPayload
import org.havenapp.neruppu.domain.repository.TelegramConfigRepository
import org.havenapp.neruppu.domain.transport.AlertTransport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TelegramSettingsViewModelTest {

    private val configRepository = TestTelegramConfigRepository()
    private val viewModel = TelegramSettingsViewModel(
        configRepository = configRepository,
        alertTransport = FakeTelegramAlertTransport()
    )

    @Test
    fun `TC-TELEGRAM-VM-01 save trims token and chat id`() {
        viewModel.onTokenChange("\n 123456:ABC-DEF \r\n")
        viewModel.onChatIdChange("\t -1001234567890 \n")

        assertTrue(viewModel.saveConfig())

        assertEquals("123456:ABC-DEF", configRepository.botToken)
        assertEquals("-1001234567890", configRepository.chatId)
        assertEquals("123456:ABC-DEF", viewModel.uiState.value.botToken)
        assertEquals("-1001234567890", viewModel.uiState.value.chatId)
        assertTrue(viewModel.uiState.value.isSaved)
    }

    @Test
    fun `TC-TELEGRAM-VM-02 whitespace-only token is rejected after trim`() {
        viewModel.onTokenChange(" \n\t ")
        viewModel.onChatIdChange(" 123456789 ")

        assertFalse(viewModel.saveConfig())

        assertEquals("", configRepository.botToken)
        assertEquals("123456789", configRepository.chatId)
        assertEquals("", viewModel.uiState.value.botToken)
        assertEquals("123456789", viewModel.uiState.value.chatId)
        assertFalse(viewModel.uiState.value.isSaved)
    }
}

private class TestTelegramConfigRepository : TelegramConfigRepository {
    override var botToken: String = ""
    override var chatId: String = ""
    override val isComplete: Boolean
        get() = botToken.isNotBlank() && chatId.isNotBlank()
    override fun clear() {
        botToken = ""
        chatId = ""
    }
}

private class FakeTelegramAlertTransport : AlertTransport {
    override val isConfigured: Boolean = true
    override val attachesMedia: Boolean = true
    override suspend fun send(payload: AlertPayload): Result<Unit> = Result.success(Unit)
    override suspend fun testConnection(): Result<Unit> = Result.success(Unit)
}
