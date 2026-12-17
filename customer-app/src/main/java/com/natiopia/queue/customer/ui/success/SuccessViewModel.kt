package com.natiopia.queue.customer.ui.success

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natiopia.queue.core.model.Appointment
import com.natiopia.queue.customer.data.BookingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SuccessUiState(val appointment: Appointment? = null, val loading: Boolean = true)

@HiltViewModel
class SuccessViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    bookings: BookingRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(SuccessUiState())
    val state: StateFlow<SuccessUiState> = _state.asStateFlow()

    init {
        val id = savedStateHandle.get<String>("appointmentId").orEmpty()
        viewModelScope.launch {
            val appt = runCatching { bookings.getAppointment(id) }.getOrNull()
            _state.update { SuccessUiState(appointment = appt, loading = false) }
        }
    }
}
