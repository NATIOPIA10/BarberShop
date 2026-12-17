package com.natiopia.queue.barber.ui.today

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natiopia.queue.core.data.AppointmentRepository
import com.natiopia.queue.core.data.ShopRepository
import com.natiopia.queue.core.model.Appointment
import com.natiopia.queue.core.model.BookingStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppointmentUiState(
    val appointment: Appointment? = null,
    val loading: Boolean = true,
    val busy: Boolean = false,
    val error: Boolean = false,
    val noShows: Int = 0,           // earlier no-shows of this phone number
)

@HiltViewModel
class AppointmentViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: AppointmentRepository,
    private val shops: ShopRepository,
) : ViewModel() {

    private var countedNoShows = false
    private val _state = MutableStateFlow(AppointmentUiState())
    val state: StateFlow<AppointmentUiState> = _state.asStateFlow()

    init {
        val id = savedStateHandle.get<String>("id").orEmpty()
        viewModelScope.launch {
            repo.observe(id)
                .catch { _state.update { it.copy(loading = false, error = true) } }
                .collect { a ->
                    _state.update { it.copy(appointment = a, loading = false) }
                    if (a != null && !countedNoShows) {
                        countedNoShows = true
                        launch {
                            val n = runCatching { repo.noShowCount(a.customerPhone) }.getOrDefault(0)
                            _state.update { it.copy(noShows = n) }
                        }
                    }
                }
        }
    }

    fun setStatus(status: BookingStatus) {
        val a = _state.value.appointment ?: return
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = false) }
            val step = runCatching { shops.observeShop().first()?.slotStepMin }.getOrNull() ?: 15
            runCatching { repo.setStatus(a, status, step) }
                .onFailure { _state.update { it.copy(error = true) } }
            _state.update { it.copy(busy = false) }
        }
    }
}
