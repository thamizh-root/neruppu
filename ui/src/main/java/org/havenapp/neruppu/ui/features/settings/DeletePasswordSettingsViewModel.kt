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
import org.havenapp.neruppu.domain.usecase.DeletePasswordResult
import org.havenapp.neruppu.domain.usecase.DeletePasswordUseCase
import javax.inject.Inject

data class DeletePasswordUiState(
    val hasPassword: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class DeletePasswordSettingsViewModel @Inject constructor(
    private val deletePasswordUseCase: DeletePasswordUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        DeletePasswordUiState(
            hasPassword = deletePasswordUseCase.hasPassword()
        )
    )
    val uiState: StateFlow<DeletePasswordUiState> = _uiState.asStateFlow()

    fun setPassword(newPassword: String, confirmPassword: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            when (val result = deletePasswordUseCase.setPassword(newPassword, confirmPassword)) {
                DeletePasswordResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, hasPassword = true, successMessage = "Delete password set") }
                    onComplete(true)
                }
                is DeletePasswordResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                    onComplete(false)
                }
            }
        }
    }

    fun changePassword(oldPassword: String, newPassword: String, confirmPassword: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            when (val result = deletePasswordUseCase.changePassword(oldPassword, newPassword, confirmPassword)) {
                DeletePasswordResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, successMessage = "Password changed") }
                    onComplete(true)
                }
                is DeletePasswordResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                    onComplete(false)
                }
            }
        }
    }

    fun removePassword(oldPassword: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            when (val result = deletePasswordUseCase.removePassword(oldPassword)) {
                DeletePasswordResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, hasPassword = false, successMessage = "Delete password removed") }
                    onComplete(true)
                }
                is DeletePasswordResult.Error -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                    onComplete(false)
                }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}
