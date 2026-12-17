package com.natiopia.queue.customer.ui.queue

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natiopia.queue.core.data.QueueRepository
import com.natiopia.queue.core.logic.QueueEstimator
import com.natiopia.queue.core.model.QueueBoardEntry
import com.natiopia.queue.core.model.QueueEntry
import com.natiopia.queue.core.model.QueueStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class QueueStatusUiState(
    val entry: QueueEntry? = null,
    val position: Int = 0,          // 1 = next in line (only while waiting)
    val waitMin: Int = 0,
    val loading: Boolean = true,
    val leaving: Boolean = false,
    val error: Boolean = false,
)

@HiltViewModel
class QueueStatusViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val queues: QueueRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(QueueStatusUiState())
    val state: StateFlow<QueueStatusUiState> = _state.asStateFlow()

    init {
        val id = savedStateHandle.get<String>("id").orEmpty()
        viewModelScope.launch {
            queues.observeEntry(id)
                .catch { _state.update { it.copy(loading = false, error = true) } }
                .collectLatest { entry ->
                    if (entry == null) {
                        _state.update { it.copy(entry = null, loading = false) }
                    } else {
                        _state.update { it.copy(entry = entry, loading = false) }
                        queues.observeBoard(LocalDate.parse(entry.date))
                            .catch { }
                            .collect { board -> applyBoard(entry, board) }
                    }
                }
        }
    }

    private fun applyBoard(entry: QueueEntry, board: List<QueueBoardEntry>) {
        if (entry.status != QueueStatus.WAITING.name) {
            _state.update { it.copy(position = 0, waitMin = 0) }
            return
        }
        val ahead = board.filter { it.status == QueueStatus.WAITING.name && it.ticketNumber < entry.ticketNumber }
        val serving = board.firstOrNull { it.status == QueueStatus.IN_SERVICE.name }
        val remaining = serving?.let {
            QueueEstimator.remainingMin(it.durationMin, it.startedAt, System.currentTimeMillis())
        } ?: 0
        _state.update {
            it.copy(
                position = QueueEstimator.position(entry.ticketNumber, ahead.map { a -> a.ticketNumber }),
                waitMin = QueueEstimator.waitMinutes(ahead.map { a -> a.durationMin }, remaining),
            )
        }
    }

    fun leave() {
        val s = _state.value
        val entry = s.entry ?: return
        if (s.leaving || entry.status != QueueStatus.WAITING.name) return
        viewModelScope.launch {
            _state.update { it.copy(leaving = true, error = false) }
            runCatching { queues.setStatus(entry, QueueStatus.LEFT) }
                .onFailure { _state.update { it.copy(error = true) } }
            _state.update { it.copy(leaving = false) }
        }
    }
}
