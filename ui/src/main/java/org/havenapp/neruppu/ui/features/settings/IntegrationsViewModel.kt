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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import org.havenapp.neruppu.domain.model.AlertTarget
import org.havenapp.neruppu.domain.repository.AlertTargetRepository
import javax.inject.Inject

@HiltViewModel
class IntegrationsViewModel @Inject constructor(
    private val alertTargetRepository: AlertTargetRepository
) : ViewModel() {
    val activeTarget: StateFlow<AlertTarget> = alertTargetRepository.activeTargetFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = alertTargetRepository.activeTarget
        )

    fun setIntegrationActive(target: AlertTarget, active: Boolean) {
        if (active) {
            alertTargetRepository.setActiveTarget(target)
        } else if (alertTargetRepository.activeTarget == target) {
            alertTargetRepository.clearActiveTarget()
        }
    }
}
