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

package org.havenapp.neruppu.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.havenapp.neruppu.domain.repository.AuthProtectionRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthProtectionStore @Inject constructor(
    @ApplicationContext private val context: Context
) : AuthProtectionRepository {
    private val prefs by lazy {
        context.getSharedPreferences("neruppu_prefs", Context.MODE_PRIVATE)
    }

    override var protectClearing: Boolean
        get() = prefs.getBoolean(KEY_CLEAR, true)
        set(value) = prefs.edit().putBoolean(KEY_CLEAR, value).apply()

    override var protectStopping: Boolean
        get() = prefs.getBoolean(KEY_STOP, false)
        set(value) = prefs.edit().putBoolean(KEY_STOP, value).apply()

    override var protectEvents: Boolean
        get() = prefs.getBoolean(KEY_EVENTS, false)
        set(value) = prefs.edit().putBoolean(KEY_EVENTS, value).apply()

    override var useBiometric: Boolean
        get() = prefs.getBoolean(KEY_BIOMETRIC, true)
        set(value) = prefs.edit().putBoolean(KEY_BIOMETRIC, value).apply()

    override fun resetProtection() {
        prefs.edit()
            .putBoolean(KEY_CLEAR, false)
            .putBoolean(KEY_STOP, false)
            .putBoolean(KEY_EVENTS, false)
            .apply()
    }

    companion object {
        const val KEY_CLEAR = "auth_protect_clear"
        const val KEY_STOP = "auth_protect_stop"
        const val KEY_EVENTS = "auth_protect_events"
        const val KEY_BIOMETRIC = "auth_use_biometric"
    }
}
