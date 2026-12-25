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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.havenapp.neruppu.domain.di.NtfyTransport
import org.havenapp.neruppu.domain.model.AlertPayload
import org.havenapp.neruppu.domain.model.AlertTarget
import org.havenapp.neruppu.domain.model.SensorType
import org.havenapp.neruppu.domain.repository.AlertTargetRepository
import org.havenapp.neruppu.domain.repository.MatrixConfigRepository
import org.havenapp.neruppu.domain.repository.NtfyConfigRepository
import org.havenapp.neruppu.domain.repository.TelegramConfigRepository
import org.havenapp.neruppu.domain.transport.AlertTransport
import org.havenapp.neruppu.domain.util.NtfyConfig
import org.havenapp.neruppu.domain.util.NtfyTopicGenerator
import javax.inject.Inject

data class NtfyUiState(
    val serverUrl: String = NtfyConfig.DEFAULT_SERVER_URL,
    val topic: String = "",
    val accessToken: String = "",
    val attachMedia: Boolean = false,
    override val isSaved: Boolean = false,
    override val isLoading: Boolean = false,
    override val testStatus: TestStatus? = null
) : IntegrationConfigUiState

@HiltViewModel
class NtfySettingsViewModel @Inject constructor(
    private val configRepository: NtfyConfigRepository,
    private val telegramConfigRepository: TelegramConfigRepository,
    private val matrixConfigRepository: MatrixConfigRepository,
    private val alertTargetRepository: AlertTargetRepository,
    @NtfyTransport private val alertTransport: AlertTransport
) : ViewModel(), IntegrationConfigActions {

    private val topicGenerator = NtfyTopicGenerator()

    private val _uiState = MutableStateFlow(
        NtfyUiState(
            serverUrl = configRepository.serverUrl.ifBlank { NtfyConfig.DEFAULT_SERVER_URL },
            topic = configRepository.topic,
            accessToken = configRepository.accessToken,
            attachMedia = configRepository.attachMedia,
            isSaved = configRepository.isComplete
        )
    )
    val uiState: StateFlow<NtfyUiState> = _uiState.asStateFlow()

    fun onServerUrlChange(value: String) {
        _uiState.update { it.copy(serverUrl = value) }
    }

    fun onTopicChange(value: String) {
        _uiState.update { it.copy(topic = value) }
    }

    fun onTokenChange(value: String) {
        _uiState.update { it.copy(accessToken = value) }
    }

    fun onAttachMediaChange(value: Boolean) {
        _uiState.update { it.copy(attachMedia = value) }
    }

    fun generateTopic() {
        _uiState.update { it.copy(topic = topicGenerator.generate()) }
    }

    override fun saveConfig(): Boolean {
        val current = _uiState.value
        val normalizedUrl = NtfyConfig.normalizeServerUrl(current.serverUrl).getOrElse { error ->
            _uiState.update {
                it.copy(
                    isSaved = false,
                    testStatus = TestStatus(false, error.message ?: "Invalid ntfy server URL")
                )
            }
            return false
        }
        val trimmedTopic = current.topic.trim()
        if (!NtfyConfig.isValidTopic(trimmedTopic)) {
            _uiState.update {
                it.copy(
                    isSaved = false,
                    testStatus = TestStatus(false, "Topic must match [-_A-Za-z0-9]{1,64}")
                )
            }
            return false
        }

        val trimmedToken = current.accessToken.trim()
        configRepository.serverUrl = normalizedUrl
        configRepository.topic = trimmedTopic
        configRepository.accessToken = trimmedToken
        configRepository.attachMedia = current.attachMedia

        val complete = configRepository.isComplete
        _uiState.update {
            it.copy(
                serverUrl = normalizedUrl,
                topic = trimmedTopic,
                accessToken = trimmedToken,
                isSaved = complete,
                testStatus = null
            )
        }
        return complete
    }

    fun activate() {
        if (!configRepository.isComplete) return
        telegramConfigRepository.clear()
        matrixConfigRepository.clear()
        alertTargetRepository.setActiveTarget(AlertTarget.NTFY)
    }

    override fun testConnection() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, testStatus = null) }
            val result = alertTransport.testConnection()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    testStatus = TestStatus(
                        success = result.isSuccess,
                        error = result.exceptionOrNull()?.message
                    )
                )
            }
        }
    }

    override fun sendMockMessage() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, testStatus = null) }
            val payload = AlertPayload.TextAlert(
                sensorType = SensorType.POWER,
                message = "This is a test message from Neruppu to verify your connection.",
                timestamp = System.currentTimeMillis()
            )
            val result = alertTransport.send(payload)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    testStatus = TestStatus(
                        success = result.isSuccess,
                        error = if (result.isSuccess) "Mock message sent!" else result.exceptionOrNull()?.message
                    )
                )
            }
        }
    }
}
