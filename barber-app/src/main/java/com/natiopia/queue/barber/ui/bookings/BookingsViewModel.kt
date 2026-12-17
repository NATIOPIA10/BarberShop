package com.natiopia.queue.barber.ui.bookings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natiopia.queue.core.data.AppointmentRepository
import com.natiopia.queue.core.model.Appointment
import com.natiopia.queue.core.model.BookingStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BookingsUiState(
    val appointments: List<Appointment> = emptyList(),
    val loading: Boolean = true,
    val error: Boolean = false,
)

@HiltViewModel
class BookingsViewModel @Inject constructor(
    private val repo: AppointmentRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(BookingsUiState())
    val state: StateFlow<BookingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.observeAll()
                .catch { _state.update { it.copy(loading = false, error = true) } }
                .collect { list ->
                    _state.update { it.copy(appointments = list, loading = false) }
                }
        }
    }

    fun setStatus(appointment: Appointment, status: BookingStatus) {
        viewModelScope.launch {
            runCatching {
                repo.setStatus(appointment, status)
            }
        }
    }
}
