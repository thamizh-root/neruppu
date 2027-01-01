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

package org.havenapp.neruppu.data.ntfy

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NtfyActiveSensors @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun recordingDetails(): List<String> {
        val prefs = context.getSharedPreferences("neruppu_prefs", Context.MODE_PRIVATE)
        val photosEnabled = prefs.getBoolean("save_photos", true)
        val photosScope = if (prefs.getString("save_photos_scope", "motion_only") == "all_events") {
            "All sensor events"
        } else {
            "Motion detection only"
        }
        val videosEnabled = prefs.getBoolean("save_videos", true)
        val videoDuration = prefs.getInt("video_duration_seconds", 10)
        val videosScope = if (prefs.getString("save_videos_scope", "motion_only") == "all_sensor_events") {
            "All sensor events"
        } else {
            "Motion detection only"
        }
        val audioEnabled = prefs.getBoolean("save_audio_enabled", true)
        val audioDuration = prefs.getInt("audio_clip_duration_seconds", 5)
        val audioScope = if (prefs.getString("save_audio_scope", "sound_only") == "all_events") {
            "All sensor events"
        } else {
            "Sound events only"
        }
        return listOf(
            if (photosEnabled) "Photos: $photosScope" else "Photos: Off",
            if (videosEnabled) "Videos: $videoDuration s, $videosScope" else "Videos: Off",
            if (audioEnabled) "Audio: $audioDuration s, $audioScope" else "Audio: Off"
        )
    }

    fun cooldownSeconds(): Int =
        context.getSharedPreferences("neruppu_prefs", Context.MODE_PRIVATE)
            .getInt("alert_cooldown_seconds", 30)
            .coerceAtLeast(0)

    fun enabledLabels(): List<String> {
        val prefs = context.getSharedPreferences("neruppu_prefs", Context.MODE_PRIVATE)
        return buildList {
            if (prefs.getBoolean("motion_enabled", true)) add("Camera motion")
            if (prefs.getBoolean("sound_enabled", true)) add("Microphone")
            if (prefs.getBoolean("light_enabled", false)) add("Light")
            if (prefs.getBoolean("accelerometer_enabled", true)) add("Accelerometer")
            if (prefs.getBoolean("wifi_enabled", true)) add("Wi-Fi")
            if (prefs.getBoolean("charger_enabled", true)) add("Charger")
            if (prefs.getBoolean("low_battery_enabled", true)) add("Battery")
            if (prefs.getBoolean("heartbeat_enabled", false)) add("Heartbeat")
        }
    }
}
