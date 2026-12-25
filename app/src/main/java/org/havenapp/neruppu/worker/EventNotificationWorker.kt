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

package org.havenapp.neruppu.worker

import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import org.havenapp.neruppu.R
import org.havenapp.neruppu.service.MonitoringService

class EventNotificationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val eventType = inputData.getString("event_type") ?: "Unknown"
        val description = inputData.getString("description") ?: ""

        val title = when (eventType) {
            "MONITORING_START" -> "Monitoring started"
            "MONITORING_STOP" -> "Monitoring stopped"
            else -> "Security Event: $eventType"
        }

        val contentText = if (eventType == "MONITORING_START") {
            description.lineSequence().drop(1).joinToString(" · ")
        } else {
            description
        }

        val notification = NotificationCompat.Builder(applicationContext, MonitoringService.CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(description))
            .setSmallIcon(R.drawable.ic_stat_security)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        try {
            NotificationManagerCompat.from(applicationContext).notify(
                System.currentTimeMillis().toInt(),
                notification
            )
        } catch (e: SecurityException) {
            // Handle notification permission missing on Android 13+
            return Result.failure()
        }

        return Result.success()
    }
}
