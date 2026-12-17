package com.natiopia.queue.barber.ui.blocked

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natiopia.queue.core.data.BlockedTimeRepository
import com.natiopia.queue.core.model.BlockedTime
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BlockedUiState(
    val items: List<BlockedTime> = emptyList(),
    val loading: Boolean = true,
    val error: Boolean = false,
)

@HiltViewModel
class BlockedTimesViewModel @Inject constructor(
    private val repo: BlockedTimeRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(BlockedUiState())
    val state: StateFlow<BlockedUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.observeUpcoming()
                .catch { _state.update { it.copy(loading = false, error = true) } }
                .collect { list -> _state.update { BlockedUiState(items = list, loading = false) } }
        }
    }

    fun delete(item: BlockedTime) {
        viewModelScope.launch {
            runCatching { repo.delete(item.id) }.onFailure { _state.update { it.copy(error = true) } }
        }
    }
}
