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
import org.havenapp.neruppu.domain.repository.MatrixConfigRepository
import org.havenapp.neruppu.domain.transport.AlertTransport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MatrixSettingsViewModelTest {

    private val configRepository = TestMatrixConfigRepository()
    private val viewModel = MatrixSettingsViewModel(
        configRepository = configRepository,
        alertTransport = FakeMatrixAlertTransport()
    )

    @Test
    fun `TC-MATRIX-VM-01 save trims access token, room id and server url`() {
        viewModel.onHomeserverChange("\n https://matrix.example.org \t")
        viewModel.onRoomIdChange("\n !room:matrix.example.org \r\n")
        viewModel.onTokenChange(" \n syt_secret_token \r\n")

        assertTrue(viewModel.saveConfig())

        assertEquals("https://matrix.example.org", configRepository.homeserverUrl)
        assertEquals("!room:matrix.example.org", configRepository.roomId)
        assertEquals("syt_secret_token", configRepository.accessToken)
        assertEquals("https://matrix.example.org", viewModel.uiState.value.homeserverUrl)
        assertEquals("!room:matrix.example.org", viewModel.uiState.value.roomId)
        assertEquals("syt_secret_token", viewModel.uiState.value.accessToken)
        assertTrue(viewModel.uiState.value.isSaved)
    }

    @Test
    fun `TC-MATRIX-VM-02 whitespace-only token is rejected after trim`() {
        viewModel.onHomeserverChange("https://matrix.example.org")
        viewModel.onRoomIdChange("!room:matrix.example.org")
        viewModel.onTokenChange(" \n\t ")

        assertFalse(viewModel.saveConfig())

        assertEquals("", configRepository.accessToken)
        assertEquals("", viewModel.uiState.value.accessToken)
        assertFalse(viewModel.uiState.value.isSaved)
    }
}

private class TestMatrixConfigRepository : MatrixConfigRepository {
    override var homeserverUrl: String = ""
    override var roomId: String = ""
    override var accessToken: String = ""
    override val isComplete: Boolean
        get() = homeserverUrl.isNotBlank() && roomId.isNotBlank() && accessToken.isNotBlank()
    override fun clear() {
        homeserverUrl = ""
        roomId = ""
        accessToken = ""
    }
}

private class FakeMatrixAlertTransport : AlertTransport {
    override val isConfigured: Boolean = true
    override val attachesMedia: Boolean = true
    override suspend fun send(payload: AlertPayload): Result<Unit> = Result.success(Unit)
    override suspend fun testConnection(): Result<Unit> = Result.success(Unit)
}
