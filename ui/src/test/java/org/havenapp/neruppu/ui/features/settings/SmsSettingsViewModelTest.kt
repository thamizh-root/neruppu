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

import org.havenapp.neruppu.domain.model.AlertPayload
import org.havenapp.neruppu.domain.model.AlertTarget
import org.havenapp.neruppu.domain.repository.AlertTargetRepository
import org.havenapp.neruppu.domain.repository.MatrixConfigRepository
import org.havenapp.neruppu.domain.repository.SmsAvailabilityProvider
import org.havenapp.neruppu.domain.repository.SmsConfigRepository
import org.havenapp.neruppu.domain.repository.TelegramConfigRepository
import org.havenapp.neruppu.domain.transport.AlertTransport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsSettingsViewModelTest {

    @Test
    fun `TC-SMS-05 saving valid phone activates SMS and clears other configs`() {
        val smsConfig = SmsTestFakeConfigRepository()
        val telegramConfig = SmsTestFakeTelegramConfigRepository()
        val matrixConfig = SmsTestFakeMatrixConfigRepository()
        val target = SmsTestFakeAlertTargetRepository()
        val viewModel = SmsSettingsViewModel(
            configRepository = smsConfig,
            telegramConfigRepository = telegramConfig,
            matrixConfigRepository = matrixConfig,
            alertTargetRepository = target,
            availabilityProvider = SmsTestAvailableProvider(),
            alertTransport = SmsTestFakeAlertTransport()
        )

        viewModel.onPhoneNumberChange("06 12 34 56 78")
        viewModel.saveConfig()

        assertEquals("0612345678", smsConfig.phoneNumber)
        assertTrue(viewModel.uiState.value.isSaved)
        assertTrue(telegramConfig.cleared)
        assertTrue(matrixConfig.cleared)
        assertEquals(AlertTarget.SMS, target.activeTarget)
    }

    @Test
    fun `TC-SMS-06 invalid phone shows error and leaves integration inactive`() {
        val smsConfig = SmsTestFakeConfigRepository()
        val target = SmsTestFakeAlertTargetRepository()
        val viewModel = SmsSettingsViewModel(
            configRepository = smsConfig,
            telegramConfigRepository = SmsTestFakeTelegramConfigRepository(),
            matrixConfigRepository = SmsTestFakeMatrixConfigRepository(),
            alertTargetRepository = target,
            availabilityProvider = SmsTestAvailableProvider(),
            alertTransport = SmsTestFakeAlertTransport()
        )

        viewModel.onPhoneNumberChange("abc")
        viewModel.saveConfig()

        assertEquals("", smsConfig.phoneNumber)
        assertFalse(viewModel.uiState.value.isSaved)
        assertEquals("Enter a valid phone number", viewModel.uiState.value.testStatus?.error)
        assertEquals(AlertTarget.NONE, target.activeTarget)
    }

    @Test
    fun `TC-SMS-07 permission denial shows error and leaves integration inactive`() {
        val smsConfig = SmsTestFakeConfigRepository()
        val target = SmsTestFakeAlertTargetRepository()
        val viewModel = SmsSettingsViewModel(
            configRepository = smsConfig,
            telegramConfigRepository = SmsTestFakeTelegramConfigRepository(),
            matrixConfigRepository = SmsTestFakeMatrixConfigRepository(),
            alertTargetRepository = target,
            availabilityProvider = SmsTestAvailableProvider(),
            alertTransport = SmsTestFakeAlertTransport()
        )

        viewModel.onPhoneNumberChange("0612345678")
        viewModel.onPermissionDenied()

        assertTrue(viewModel.uiState.value.permissionDenied)
        assertEquals("SMS permission is required to enable SMS alerts", viewModel.uiState.value.testStatus?.error)
        assertEquals("", smsConfig.phoneNumber)
        assertEquals(AlertTarget.NONE, target.activeTarget)
    }
    @Test
    fun `TC-SMS-08 unavailable device blocks activation with reason`() {
        val smsConfig = SmsTestFakeConfigRepository()
        val telegramConfig = SmsTestFakeTelegramConfigRepository()
        val matrixConfig = SmsTestFakeMatrixConfigRepository()
        val target = SmsTestFakeAlertTargetRepository()
        val viewModel = SmsSettingsViewModel(
            configRepository = smsConfig,
            telegramConfigRepository = telegramConfig,
            matrixConfigRepository = matrixConfig,
            alertTargetRepository = target,
            availabilityProvider = SmsTestUnavailableProvider(),
            alertTransport = SmsTestFakeAlertTransport()
        )

        viewModel.onPhoneNumberChange("0612345678")
        viewModel.saveConfig()

        assertEquals("No SIM card available. Insert a SIM card to send SMS.", viewModel.uiState.value.testStatus?.error)
        assertEquals("", smsConfig.phoneNumber)
        assertFalse(viewModel.uiState.value.isSaved)
        assertFalse(telegramConfig.cleared)
        assertFalse(matrixConfig.cleared)
        assertEquals(AlertTarget.NONE, target.activeTarget)
    }

}

private class SmsTestFakeConfigRepository : SmsConfigRepository {
    override var phoneNumber: String = ""
    override val isComplete: Boolean get() = phoneNumber.isNotBlank()
    override fun clear() { phoneNumber = "" }
}

private class SmsTestFakeTelegramConfigRepository : TelegramConfigRepository {
    var cleared = false
    override var botToken: String = ""
    override var chatId: String = ""
    override val isComplete: Boolean = false
    override fun clear() { cleared = true }
}

private class SmsTestFakeMatrixConfigRepository : MatrixConfigRepository {
    var cleared = false
    override var homeserverUrl: String = ""
    override var roomId: String = ""
    override var accessToken: String = ""
    override val isComplete: Boolean = false
    override fun clear() { cleared = true }
}

private class SmsTestFakeAlertTargetRepository : AlertTargetRepository {
    private var current: AlertTarget = AlertTarget.NONE
    override val activeTarget: AlertTarget get() = current
    override fun setActiveTarget(target: AlertTarget) { current = target }
    override fun clearActiveTarget() { current = AlertTarget.NONE }
}

private class SmsTestUnavailableProvider : SmsAvailabilityProvider {
    override fun check() = org.havenapp.neruppu.domain.model.SmsAvailability(
        false,
        "No SIM card available. Insert a SIM card to send SMS."
    )
}

private class SmsTestFakeAlertTransport : AlertTransport {
    override val isConfigured: Boolean = true
    override suspend fun send(payload: AlertPayload): Result<Unit> = Result.success(Unit)
    override suspend fun testConnection(): Result<Unit> = Result.success(Unit)
}

private class SmsTestAvailableProvider : SmsAvailabilityProvider {
    override fun check() = org.havenapp.neruppu.domain.model.SmsAvailability(true)
}
