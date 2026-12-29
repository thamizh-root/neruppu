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
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import org.havenapp.neruppu.domain.model.AlertTarget
import org.havenapp.neruppu.domain.repository.AlertTargetRepository
import org.havenapp.neruppu.domain.repository.NtfyConfigRepository
import org.havenapp.neruppu.domain.util.NtfyConfig
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NtfyConfigStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val alertTargetRepository: AlertTargetRepository
) : NtfyConfigRepository {
    private val prefs by lazy {
        runCatching {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                "neruppu_ntfy_config",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }.getOrElse {
            Log.e("NtfyConfigStore", "Encrypted prefs failed, falling back to plain prefs", it)
            context.getSharedPreferences("neruppu_ntfy_fallback", Context.MODE_PRIVATE)
        }
    }

    override var serverUrl: String
        get() = prefs.getString(KEY_SERVER_URL, NtfyConfig.DEFAULT_SERVER_URL)
            ?.takeIf { it.isNotBlank() } ?: NtfyConfig.DEFAULT_SERVER_URL
        set(value) = prefs.edit().putString(KEY_SERVER_URL, value.trim()).apply()

    override var topic: String
        get() = prefs.getString(KEY_TOPIC, "") ?: ""
        set(value) = prefs.edit().putString(KEY_TOPIC, value.trim()).apply()

    override var accessToken: String
        get() = prefs.getString(KEY_ACCESS_TOKEN, "") ?: ""
        set(value) = prefs.edit().putString(KEY_ACCESS_TOKEN, value.trim()).apply()

    override var attachMedia: Boolean
        get() = prefs.getBoolean(KEY_ATTACH_MEDIA, false)
        set(value) = prefs.edit().putBoolean(KEY_ATTACH_MEDIA, value).apply()

    override val isComplete: Boolean
        get() = NtfyConfig.normalizeServerUrl(serverUrl).isSuccess &&
            NtfyConfig.isValidTopic(topic)

    override fun clear() {
        prefs.edit().clear().apply()
        alertTargetRepository.clearActiveTarget()
        Log.d("NtfyConfigStore", "ntfy config cleared, target reset to NONE")
    }

    fun setAsActiveTarget() {
        alertTargetRepository.setActiveTarget(AlertTarget.NTFY)
    }

    companion object {
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_TOPIC = "topic"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_ATTACH_MEDIA = "attach_media"
    }
}
