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

package org.havenapp.neruppu.ui.features.logs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.havenapp.neruppu.domain.model.Event
import org.havenapp.neruppu.domain.repository.AuthProtectionRepository
import org.havenapp.neruppu.domain.repository.SensorRepository
import org.havenapp.neruppu.domain.usecase.ClearEventsResult
import org.havenapp.neruppu.domain.usecase.ClearEventsWithPasswordUseCase
import org.havenapp.neruppu.domain.usecase.HasDeletePasswordUseCase
import org.havenapp.neruppu.ui.security.AUTH_INVALID_CODE_MESSAGE
import javax.inject.Inject

@HiltViewModel
class LogsViewModel @Inject constructor(
    private val sensorRepository: SensorRepository,
    private val hasDeletePasswordUseCase: HasDeletePasswordUseCase,
    private val clearEventsWithPasswordUseCase: ClearEventsWithPasswordUseCase,
    private val authProtectionRepository: AuthProtectionRepository
) : ViewModel() {

    private val _filter = MutableStateFlow("All")
    val filter: StateFlow<String> = _filter.asStateFlow()

    private val _deleteState = MutableStateFlow(LogsDeleteUiState())
    val deleteState: StateFlow<LogsDeleteUiState> = _deleteState.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val events: Flow<PagingData<Event>> = _filter.flatMapLatest { filter ->
        sensorRepository.getEvents(filter)
    }.cachedIn(viewModelScope)

    fun setFilter(filter: String) {
        _filter.value = filter
    }

    fun isClearingProtected(): Boolean = clearEventsWithPasswordUseCase.isClearingProtected()

    fun hasDeleteCode(): Boolean = hasDeletePasswordUseCase.execute()

    fun requestDelete() {
        if (clearEventsWithPasswordUseCase.isClearingProtected()) {
            _deleteState.value = if (authProtectionRepository.useBiometric) {
                LogsDeleteUiState(showBiometricPrompt = true, deleteMessage = null)
            } else {
                LogsDeleteUiState(showPasswordDialog = true, deleteMessage = null)
            }
        } else {
            clearLogsAfterAuth()
        }
    }

    fun fallbackToPasswordDialog() {
        _deleteState.value = LogsDeleteUiState(showPasswordDialog = true, deleteMessage = null)
    }

    fun cancelBiometricAuth() {
        _deleteState.value = _deleteState.value.copy(showBiometricPrompt = false)
    }

    fun clearLogsAfterAuth() {
        viewModelScope.launch {
            _deleteState.value = _deleteState.value.copy(
                isDeleting = true,
                showBiometricPrompt = false,
                showPasswordDialog = false,
                deleteMessage = null
            )
            val result = clearEventsWithPasswordUseCase.clearAuthenticated()
            _deleteState.value = _deleteState.value.copy(
                isDeleting = false,
                deleteMessage = when (result) {
                    ClearEventsResult.Success -> LogsDeleteMessage.Success
                    ClearEventsResult.InvalidPassword -> LogsDeleteMessage.Error(AUTH_INVALID_CODE_MESSAGE)
                    is ClearEventsResult.Error -> LogsDeleteMessage.Error(result.message)
                }
            )
        }
    }

    fun showPasswordDialog() {
        _deleteState.value = LogsDeleteUiState(showPasswordDialog = true, deleteMessage = null)
    }

    fun clearLogs(password: String) {
        viewModelScope.launch {
            _deleteState.value = _deleteState.value.copy(
                isDeleting = true,
                showPasswordDialog = false,
                deleteMessage = null
            )

            val result = clearEventsWithPasswordUseCase.execute(password)
            _deleteState.value = _deleteState.value.copy(
                isDeleting = false,
                deleteMessage = when (result) {
                    ClearEventsResult.Success -> LogsDeleteMessage.Success
                    ClearEventsResult.InvalidPassword -> LogsDeleteMessage.Error(
                        AUTH_INVALID_CODE_MESSAGE
                    )
                    is ClearEventsResult.Error -> LogsDeleteMessage.Error(result.message)
                }
            )
        }
    }

    fun hidePasswordDialog() {
        _deleteState.value = _deleteState.value.copy(showPasswordDialog = false)
    }

    fun clearDeleteMessage() {
        _deleteState.value = _deleteState.value.copy(deleteMessage = null)
    }
}

data class LogsDeleteUiState(
    val showPasswordDialog: Boolean = false,
    val showBiometricPrompt: Boolean = false,
    val isDeleting: Boolean = false,
    val deleteMessage: LogsDeleteMessage? = null
)

sealed class LogsDeleteMessage {
    object Success : LogsDeleteMessage()
    data class Error(val text: String) : LogsDeleteMessage()
}
