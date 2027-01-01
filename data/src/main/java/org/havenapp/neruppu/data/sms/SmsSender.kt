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

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.havenapp.neruppu.domain.repository.SmsAvailabilityProvider
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

interface SmsSender {
    suspend fun send(destination: String, message: String): Result<Unit>
}

@Singleton
class AndroidSmsSender @Inject constructor(
    @ApplicationContext private val context: Context,
    private val availabilityProvider: SmsAvailabilityProvider
) : SmsSender {

    override suspend fun send(destination: String, message: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val availability = availabilityProvider.check()
            if (!availability.available) {
                return@withContext Result.failure(
                    IllegalStateException(availability.reason ?: "SMS is unavailable.")
                )
            }

            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            } ?: return@withContext Result.failure(
                IllegalStateException("SMS service is unavailable on this device.")
            )

            val parts = smsManager.divideMessage(message)
            val action = "${context.packageName}.SMS_SENT.${UUID.randomUUID()}"
            var continuation: CancellableContinuation<Result<Unit>>? = null
            var remainingParts = parts.size
            var completed = false

            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    if (intent?.action != action || completed) return
                    val pending = continuation ?: return
                    if (resultCode == Activity.RESULT_OK) {
                        remainingParts--
                        if (remainingParts <= 0) {
                            completed = true
                            pending.resume(Result.success(Unit))
                        }
                    } else {
                        completed = true
                        pending.resume(
                            Result.failure(
                                IllegalStateException(errorMessageFor(resultCode))
                            )
                        )
                    }
                }
            }

            try {
                ContextCompat.registerReceiver(
                    context,
                    receiver,
                    IntentFilter(action),
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )

                val sentIntents = ArrayList<PendingIntent>(parts.size)
                for (index in parts.indices) {
                    val intent = Intent(action).setPackage(context.packageName)
                    var flags = PendingIntent.FLAG_ONE_SHOT
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        flags = flags or PendingIntent.FLAG_MUTABLE
                    }
                    sentIntents.add(
                        PendingIntent.getBroadcast(context, index, intent, flags)
                    )
                }

                val result = withTimeoutOrNull(30_000L) {
                    suspendCancellableCoroutine<Result<Unit>> { cont ->
                        continuation = cont
                        cont.invokeOnCancellation {
                            completed = true
                        }
                        if (parts.size > 1) {
                            smsManager.sendMultipartTextMessage(
                                destination,
                                null,
                                parts,
                                sentIntents,
                                null
                            )
                        } else {
                            smsManager.sendTextMessage(
                                destination,
                                null,
                                message,
                                sentIntents.first(),
                                null
                            )
                        }
                    }
                }

                result ?: Result.failure(
                    IllegalStateException("SMS could not be sent. The request timed out.")
                )
            } catch (e: Exception) {
                Result.failure(
                    IllegalStateException(
                        e.message ?: "SMS could not be sent. Check the SIM card and mobile network.",
                        e
                    )
                )
            } finally {
                runCatching { context.unregisterReceiver(receiver) }
            }
        }

    private fun errorMessageFor(resultCode: Int): String = when (resultCode) {
        SmsManager.RESULT_ERROR_RADIO_OFF ->
            "Airplane mode is on or the cellular radio is off."
        SmsManager.RESULT_ERROR_NO_SERVICE ->
            "No cellular service is available."
        SmsManager.RESULT_ERROR_LIMIT_EXCEEDED ->
            "SMS sending limit exceeded."
        SmsManager.RESULT_ERROR_FDN_CHECK_FAILURE ->
            "SMS sending is blocked by fixed dialing numbers."
        else ->
            "SMS could not be sent. Check the SIM card and mobile network."
    }
}
