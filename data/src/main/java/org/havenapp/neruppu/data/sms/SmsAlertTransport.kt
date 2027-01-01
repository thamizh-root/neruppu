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

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.havenapp.neruppu.domain.model.AlertPayload
import org.havenapp.neruppu.domain.repository.SmsConfigRepository
import org.havenapp.neruppu.domain.transport.AlertTransport
import org.havenapp.neruppu.domain.util.AlertMessageFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SmsAlertTransport @Inject constructor(
    private val configStore: SmsConfigRepository,
    private val smsSender: SmsSender
) : AlertTransport {
    override val isConfigured: Boolean
        get() = configStore.isComplete

    override suspend fun send(payload: AlertPayload): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("SMS alert number is not configured"))
        smsSender.send(configStore.phoneNumber, AlertMessageFormatter.format(payload))
    }

    override suspend fun testConnection(): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(IllegalStateException("SMS alert number is not configured"))
        smsSender.send(configStore.phoneNumber, "Neruppu test SMS")
    }
}
