package com.natiopia.queue.barber.ui.styles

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
class StylesViewModel @Inject constructor(
    private val repo: StyleRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(StylesUiState())
    val state: StateFlow<StylesUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.observeStyles()
                .catch { _state.update { it.copy(loading = false, error = true) } }
                .collect { list -> _state.update { it.copy(styles = list, loading = false, error = false) } }
        }
    }

    fun setActive(style: HairStyle, active: Boolean) {
        viewModelScope.launch {
            runCatching { repo.setActive(style.id, active) }
                .onFailure { _state.update { it.copy(error = true) } }
        }
    }
}
