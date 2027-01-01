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

package org.havenapp.neruppu.data.sms

import kotlinx.coroutines.runBlocking
import org.havenapp.neruppu.domain.model.AlertPayload
import org.havenapp.neruppu.domain.model.SensorType
import org.havenapp.neruppu.domain.repository.SmsConfigRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsAlertTransportTest {
    private val config = object : SmsConfigRepository {
        override var phoneNumber: String = "+33612345678"
        override val isComplete: Boolean = true
        override fun clear() {}
    }

    @Test
    fun `TC-SMS-03 sends formatted SMS to configured number`() = runBlocking {
        var sentTo = ""
        var sentMessage = ""
        val sender = object : SmsSender {
            override suspend fun send(destination: String, message: String): Result<Unit> {
                sentTo = destination
                sentMessage = message
                return Result.success(Unit)
            }
        }
        val transport = SmsAlertTransport(config, sender)

        val result = transport.send(
            AlertPayload.TextAlert(SensorType.CAMERA_MOTION, "Motion", 1_000L)
        )

        assertTrue(result.isSuccess)
        assertEquals("+33612345678", sentTo)
        assertTrue(sentMessage.contains("Neruppu"))
        assertTrue(sentMessage.contains("Motion"))
    }

    @Test
    fun `TC-SMS-04 test connection sends a test SMS`() = runBlocking {
        var sentMessage = ""
        val sender = object : SmsSender {
            override suspend fun send(destination: String, message: String): Result<Unit> {
                sentMessage = message
                return Result.success(Unit)
            }
        }
        val transport = SmsAlertTransport(config, sender)

        assertTrue(transport.testConnection().isSuccess)
        assertEquals("Neruppu test SMS", sentMessage)
    }

    @Test
    fun `TC-SMS-09 failed send is reported by test connection`() = runBlocking {
        val sender = object : SmsSender {
            override suspend fun send(destination: String, message: String): Result<Unit> =
                Result.failure(IllegalStateException("No SIM card available. Insert a SIM card to send SMS."))
        }
        val transport = SmsAlertTransport(config, sender)

        val result = transport.testConnection()

        assertTrue(result.isFailure)
        assertEquals(
            "No SIM card available. Insert a SIM card to send SMS.",
            result.exceptionOrNull()?.message
        )
    }
}
