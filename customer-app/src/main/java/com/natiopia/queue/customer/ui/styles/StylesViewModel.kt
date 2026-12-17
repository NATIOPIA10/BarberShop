package com.natiopia.queue.customer.ui.styles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natiopia.queue.core.data.StyleRepository
import com.natiopia.queue.core.model.HairStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StylesUiState(
    val styles: List<HairStyle> = emptyList(),
    val loading: Boolean = true,
    val error: Boolean = false,
)

@HiltViewModel
class StylesViewModel @Inject constructor(repo: StyleRepository) : ViewModel() {
    private val _state = MutableStateFlow(StylesUiState())
    val state: StateFlow<StylesUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.observeStyles()
                .catch { _state.update { it.copy(loading = false, error = true) } }
                .collect { all ->
                    // filtered here, not in the query, so no composite index is needed
                    _state.update { it.copy(styles = all.filter { s -> s.active }, loading = false, error = false) }
                }
        }
    }
}
