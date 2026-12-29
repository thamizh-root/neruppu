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

package org.havenapp.neruppu.ui.features.logs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.havenapp.neruppu.domain.model.Event
import org.havenapp.neruppu.domain.model.EvidenceItem
import org.havenapp.neruppu.domain.model.EvidenceKind
import org.havenapp.neruppu.domain.repository.MediaExportRepository
import org.havenapp.neruppu.domain.repository.SensorRepository
import org.havenapp.neruppu.domain.usecase.ClearEventsResult
import org.havenapp.neruppu.domain.usecase.ClearEventsWithPasswordUseCase
import org.havenapp.neruppu.domain.usecase.HasDeletePasswordUseCase
import javax.inject.Inject

@HiltViewModel
class LogsViewModel @Inject constructor(
    private val sensorRepository: SensorRepository,
    private val hasDeletePasswordUseCase: HasDeletePasswordUseCase,
    private val clearEventsWithPasswordUseCase: ClearEventsWithPasswordUseCase,
    private val mediaExportRepository: MediaExportRepository
) : ViewModel() {

    private val _filter = MutableStateFlow("All")
    val filter: StateFlow<String> = _filter.asStateFlow()

    private val _evidenceFilter = MutableStateFlow("All")
    val evidenceFilter: StateFlow<String> = _evidenceFilter.asStateFlow()

    private val _deleteState = MutableStateFlow(LogsDeleteUiState())
    val deleteState: StateFlow<LogsDeleteUiState> = _deleteState.asStateFlow()

    private val _exportMessage = MutableStateFlow<String?>(null)
    val exportMessage: StateFlow<String?> = _exportMessage.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val events: Flow<PagingData<Event>> = _filter.flatMapLatest { filter ->
        sensorRepository.getEvents(filter)
    }.cachedIn(viewModelScope)

    @OptIn(ExperimentalCoroutinesApi::class)
    val eventCount: Flow<Int> = _filter.flatMapLatest { filter ->
        sensorRepository.observeEventCount(filter)
    }

    val eventCounts: Flow<EventCounts> = combine(
        sensorRepository.observeEventCount("All"),
        sensorRepository.observeEventCount("Motion"),
        sensorRepository.observeEventCount("Sound"),
        sensorRepository.observeEventCount("Light")
    ) { all, motion, sound, light ->
        EventCounts(all, motion, sound, light)
    }

    val allEvidence: Flow<List<EvidenceItem>> = sensorRepository.getEvidence("All")

    @OptIn(ExperimentalCoroutinesApi::class)
    val evidence: Flow<List<EvidenceItem>> = combine(allEvidence, _evidenceFilter) { all, filter ->
        when (filter) {
            "Photos" -> all.filter { it.kind == EvidenceKind.PHOTO }
            "Videos" -> all.filter { it.kind == EvidenceKind.VIDEO }
            "Audio" -> all.filter { it.kind == EvidenceKind.AUDIO }
            else -> all
        }
    }

    fun setFilter(filter: String) {
        _filter.value = filter
    }

    fun setEvidenceFilter(filter: String) {
        _evidenceFilter.value = filter
    }

    fun exportToGallery(uri: String, kind: EvidenceKind) {
        exportToGallery(listOf(uri to kind))
    }

    fun exportToGallery(items: List<Pair<String, EvidenceKind>>) {
        viewModelScope.launch {
            var failures = 0
            items.forEach { (uri, kind) ->
                if (mediaExportRepository.exportToGallery(uri, kind).isFailure) failures++
            }
            _exportMessage.value = when {
                failures == 0 && items.size > 1 -> "Saved ${items.size} items to gallery"
                failures == 0 -> "Saved to gallery"
                failures == items.size -> "Export failed"
                else -> "${items.size - failures} saved, $failures failed"
            }
        }
    }

    private var pendingEvidenceDelete: List<EvidenceItem>? = null

    fun deleteEvidenceItems(items: List<EvidenceItem>) {
        if (items.isEmpty()) return
        pendingEvidenceDelete = items
        viewModelScope.launch {
            if (hasDeletePasswordUseCase.execute()) {
                _deleteState.value = LogsDeleteUiState(showPasswordDialog = true, deleteMessage = null)
            } else {
                performEvidenceDelete(items)
            }
        }
    }

    private fun performEvidenceDelete(items: List<EvidenceItem>) {
        pendingEvidenceDelete = null
        _deleteState.value = _deleteState.value.copy(
            showPasswordDialog = false,
            deleteMessage = null
        )
        viewModelScope.launch {
            val result = runCatching {
                sensorRepository.deleteEvidenceItems(items.map { it.eventId to it.kind })
            }
            _exportMessage.value = if (result.isSuccess) {
                if (items.size == 1) "Deleted media" else "Deleted ${items.size} media"
            } else {
                "Delete failed"
            }
        }
    }

    fun submitCode(password: String) {
        val evidence = pendingEvidenceDelete
        if (evidence != null) {
            if (clearEventsWithPasswordUseCase.verifyCode(password)) {
                performEvidenceDelete(evidence)
            } else {
                _deleteState.value = _deleteState.value.copy(
                    showPasswordDialog = false,
                    deleteMessage = LogsDeleteMessage.Error("Password is incorrect.")
                )
            }
        } else {
            clearLogs(password)
        }
    }

    fun reportExportPermissionDenied() {
        _exportMessage.value = "Storage permission denied"
    }

    fun reportShareFailure() {
        _exportMessage.value = "Unable to share media file"
    }

    fun clearExportMessage() {
        _exportMessage.value = null
    }

    fun requestDelete() {
        viewModelScope.launch {
            val hasPassword = hasDeletePasswordUseCase.execute()
            _deleteState.value = if (hasPassword) {
                LogsDeleteUiState(showPasswordDialog = true, deleteMessage = null)
            } else {
                LogsDeleteUiState(
                    showPasswordDialog = false,
                    deleteMessage = LogsDeleteMessage.Error(
                        "Set a delete password in Settings before clearing events."
                    )
                )
            }
        }
    }

    fun showPasswordDialog() {
        _deleteState.value = LogsDeleteUiState(showPasswordDialog = true, deleteMessage = null)
    }

    fun clearLogs(password: String) {
        viewModelScope.launch {
            _deleteState.value = _deleteState.value.copy(
                isDeleting = true,
                showPasswordDialog = false,
                deleteMessage = null
            )

            val result = clearEventsWithPasswordUseCase.execute(password)
            _deleteState.value = _deleteState.value.copy(
                isDeleting = false,
                deleteMessage = when (result) {
                    ClearEventsResult.Success -> LogsDeleteMessage.Success
                    ClearEventsResult.MissingPassword -> LogsDeleteMessage.Error(
                        "Set a delete password in Settings before clearing events."
                    )
                    ClearEventsResult.InvalidPassword -> LogsDeleteMessage.Error(
                        "Password is incorrect."
                    )
                    is ClearEventsResult.Error -> LogsDeleteMessage.Error(result.message)
                }
            )
        }
    }

    fun hidePasswordDialog() {
        pendingEvidenceDelete = null
        _deleteState.value = _deleteState.value.copy(showPasswordDialog = false)
    }

    fun clearDeleteMessage() {
        _deleteState.value = _deleteState.value.copy(deleteMessage = null)
    }
}

data class LogsDeleteUiState(
    val showPasswordDialog: Boolean = false,
    val isDeleting: Boolean = false,
    val deleteMessage: LogsDeleteMessage? = null
)

sealed class LogsDeleteMessage {
    object Success : LogsDeleteMessage()
    data class Error(val text: String) : LogsDeleteMessage()
}

data class EventCounts(
    val all: Int = 0,
    val motion: Int = 0,
    val sound: Int = 0,
    val light: Int = 0
)
