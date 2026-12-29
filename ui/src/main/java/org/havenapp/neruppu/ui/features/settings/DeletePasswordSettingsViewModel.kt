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
import org.havenapp.neruppu.domain.repository.AuthProtectionRepository
import org.havenapp.neruppu.domain.repository.DeletePasswordRepository
import javax.inject.Inject

data class DeletePasswordUiState(
    val hasPassword: Boolean = false,
    val protectClearing: Boolean = false,
    val protectStopping: Boolean = false,
    val protectEvents: Boolean = false,
    val useBiometric: Boolean = true,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class DeletePasswordSettingsViewModel @Inject constructor(
    private val deletePasswordRepository: DeletePasswordRepository,
    private val authProtectionRepository: AuthProtectionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        DeletePasswordUiState(
            hasPassword = deletePasswordRepository.hasPassword().also { hasCode ->
                if (!hasCode) authProtectionRepository.resetProtection()
            },
            protectClearing = authProtectionRepository.protectClearing,
            protectStopping = authProtectionRepository.protectStopping,
            protectEvents = authProtectionRepository.protectEvents,
            useBiometric = authProtectionRepository.useBiometric
        )
    )
    val uiState: StateFlow<DeletePasswordUiState> = _uiState.asStateFlow()

    fun setPassword(newPassword: String, confirmPassword: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            val validationError = validateNewPassword(newPassword, confirmPassword, "Passwords do not match")
            if (validationError != null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = validationError) }
                onComplete(false)
                return@launch
            }
            deletePasswordRepository.setPassword(newPassword)
            authProtectionRepository.protectClearing = true
            authProtectionRepository.protectStopping = false
            authProtectionRepository.protectEvents = false
            _uiState.update {
                it.copy(
                    isLoading = false,
                    hasPassword = true,
                    protectClearing = true,
                    protectStopping = false,
                    protectEvents = false,
                    successMessage = "Authentication code set"
                )
            }
            onComplete(true)
        }
    }

    fun changePassword(oldPassword: String, newPassword: String, confirmPassword: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            if (!_uiState.value.hasPassword || !deletePasswordRepository.verifyPassword(oldPassword)) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Invalid old password") }
                onComplete(false)
                return@launch
            }
            val validationError = validateNewPassword(newPassword, confirmPassword, "New passwords do not match")
            if (validationError != null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = validationError) }
                onComplete(false)
                return@launch
            }
            deletePasswordRepository.setPassword(newPassword)
            _uiState.update { it.copy(isLoading = false, successMessage = "Password changed") }
            onComplete(true)
        }
    }

    fun removePassword(oldPassword: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            val success = deletePasswordRepository.removePassword(oldPassword)
            if (success) {
                authProtectionRepository.resetProtection()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        hasPassword = false,
                        protectClearing = false,
                        protectStopping = false,
                        protectEvents = false,
                        successMessage = "Authentication code removed"
                    )
                }
            } else {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Invalid password") }
            }
            onComplete(success)
        }
    }

    fun changePasswordAuthenticated(
        newPassword: String,
        confirmPassword: String,
        onComplete: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            val validationError = validateNewPassword(newPassword, confirmPassword, "New passwords do not match")
            if (validationError != null) {
                _uiState.update { it.copy(isLoading = false, errorMessage = validationError) }
                onComplete(false)
                return@launch
            }
            runCatching { deletePasswordRepository.setPassword(newPassword) }
                .onFailure {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "Failed to save code") }
                    onComplete(false)
                    return@launch
                }
            _uiState.update { it.copy(isLoading = false, successMessage = "Code changed") }
            onComplete(true)
        }
    }

    fun removePasswordAuthenticated(onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, successMessage = null) }
            val result = runCatching { deletePasswordRepository.clearPassword() }
            if (result.isFailure) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Failed to remove code") }
                onComplete(false)
                return@launch
            }
            authProtectionRepository.resetProtection()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    hasPassword = false,
                    protectClearing = false,
                    protectStopping = false,
                    protectEvents = false,
                    successMessage = "Authentication code removed"
                )
            }
            onComplete(true)
        }
    }

    fun setProtectClearing(enabled: Boolean) {
        if (!_uiState.value.hasPassword) return
        authProtectionRepository.protectClearing = enabled
        _uiState.update { it.copy(protectClearing = enabled) }
    }

    fun setProtectStopping(enabled: Boolean) {
        if (!_uiState.value.hasPassword) return
        authProtectionRepository.protectStopping = enabled
        _uiState.update { it.copy(protectStopping = enabled) }
    }

    fun setProtectEvents(enabled: Boolean) {
        if (!_uiState.value.hasPassword) return
        authProtectionRepository.protectEvents = enabled
        _uiState.update { it.copy(protectEvents = enabled) }
    }

    fun setUseBiometric(enabled: Boolean) {
        if (!_uiState.value.hasPassword) return
        authProtectionRepository.useBiometric = enabled
        _uiState.update { it.copy(useBiometric = enabled) }
    }

    fun verifyCode(code: String): Boolean = runCatching {
        deletePasswordRepository.verifyPassword(code)
    }.getOrDefault(false)

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    private fun validateNewPassword(
        newPassword: String,
        confirmPassword: String,
        mismatchMessage: String
    ): String? {
        if (newPassword.isBlank()) return "Password cannot be empty"
        if (!newPassword.all { it.isDigit() }) return "Password must contain digits only"
        if (newPassword != confirmPassword) return mismatchMessage
        return null
    }
}