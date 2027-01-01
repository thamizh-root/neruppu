/*
 * Copyright (C) 2026 thamizh-root
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or (at your option) any later version.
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
import org.havenapp.neruppu.domain.di.SmsTransport
import org.havenapp.neruppu.domain.model.AlertTarget
import org.havenapp.neruppu.domain.repository.AlertTargetRepository
import org.havenapp.neruppu.domain.repository.MatrixConfigRepository
import org.havenapp.neruppu.domain.repository.SmsAvailabilityProvider
import org.havenapp.neruppu.domain.repository.SmsConfigRepository
import org.havenapp.neruppu.domain.repository.TelegramConfigRepository
import org.havenapp.neruppu.domain.transport.AlertTransport
import org.havenapp.neruppu.domain.util.SmsPhoneNumber
import javax.inject.Inject

data class SmsUiState(
    val phoneNumber: String = "",
    override val isSaved: Boolean = false,
    override val isLoading: Boolean = false,
    override val testStatus: TestStatus? = null,
    val permissionDenied: Boolean = false
) : IntegrationConfigUiState

@HiltViewModel
class SmsSettingsViewModel @Inject constructor(
    private val configRepository: SmsConfigRepository,
    private val telegramConfigRepository: TelegramConfigRepository,
    private val matrixConfigRepository: MatrixConfigRepository,
    private val alertTargetRepository: AlertTargetRepository,
    private val availabilityProvider: SmsAvailabilityProvider,
    @SmsTransport private val alertTransport: AlertTransport
) : ViewModel(), IntegrationConfigActions {

    private val _uiState = MutableStateFlow(
        SmsUiState(
            phoneNumber = configRepository.phoneNumber,
            isSaved = configRepository.isComplete
        )
    )
    val uiState: StateFlow<SmsUiState> = _uiState.asStateFlow()

    fun onPhoneNumberChange(value: String) {
        _uiState.update { it.copy(phoneNumber = value, testStatus = null, permissionDenied = false) }
    }

    fun isPhoneValid(value: String): Boolean = SmsPhoneNumber.isValid(SmsPhoneNumber.normalize(value))

    fun availabilityError(): String? = availabilityProvider.check().let { availability ->
        if (availability.available) null else availability.reason ?: "SMS is unavailable."
    }

    fun showAvailabilityError(reason: String) {
        _uiState.update {
            it.copy(permissionDenied = false, testStatus = TestStatus(false, reason))
        }
    }

    override fun saveConfig() {
        val normalized = SmsPhoneNumber.normalize(_uiState.value.phoneNumber)
        if (!SmsPhoneNumber.isValid(normalized)) {
            _uiState.update {
                it.copy(testStatus = TestStatus(false, "Enter a valid phone number"))
            }
            return
        }
        availabilityError()?.let { reason ->
            showAvailabilityError(reason)
            return
        }
        configRepository.phoneNumber = normalized
        _uiState.update {
            it.copy(
                phoneNumber = normalized,
                isSaved = configRepository.isComplete,
                testStatus = null,
                permissionDenied = false
            )
        }
        if (configRepository.isComplete) {
            telegramConfigRepository.clear()
            matrixConfigRepository.clear()
            alertTargetRepository.setActiveTarget(AlertTarget.SMS)
        }
    }

    fun onPermissionDenied() {
        _uiState.update {
            it.copy(
                permissionDenied = true,
                testStatus = TestStatus(false, "SMS permission is required to enable SMS alerts")
            )
        }
    }

    override fun testConnection() {
        availabilityError()?.let { reason ->
            showAvailabilityError(reason)
            return
        }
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
        testConnection()
    }
}
