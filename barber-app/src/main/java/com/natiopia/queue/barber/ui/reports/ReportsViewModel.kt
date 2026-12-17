package com.natiopia.queue.barber.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natiopia.queue.core.data.AppointmentRepository
import com.natiopia.queue.core.data.QueueRepository
import com.natiopia.queue.core.model.Appointment
import com.natiopia.queue.core.model.BookingStatus
import com.natiopia.queue.core.model.QueueEntry
import com.natiopia.queue.core.model.QueueStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReportsUiState(
    val appointments: List<Appointment> = emptyList(),
    val queueEntries: List<QueueEntry> = emptyList(),
    val loading: Boolean = true,
    val error: Boolean = false,
) {
    val totalAppointments get() = appointments.size
    val completedAppointments get() = appointments.count { it.status == BookingStatus.DONE.name }
    val cancelledAppointments get() = appointments.count { it.status == BookingStatus.CANCELLED.name }
    val noShowAppointments get() = appointments.count { it.status == BookingStatus.NO_SHOW.name }
    val activeAppointments get() = appointments.count {
        it.status == BookingStatus.BOOKED.name || it.status == BookingStatus.ARRIVED.name || it.status == BookingStatus.IN_SERVICE.name
    }
    val appointmentRevenue get() = appointments.filter { it.status == BookingStatus.DONE.name }.sumOf { it.price }

    val totalQueueEntries get() = queueEntries.size
    val completedQueue get() = queueEntries.count { it.status == QueueStatus.DONE.name }
    val leftQueue get() = queueEntries.count { it.status == QueueStatus.LEFT.name }
    val noShowQueue get() = queueEntries.count { it.status == QueueStatus.NO_SHOW.name }
    val waitingQueue get() = queueEntries.count {
        it.status == QueueStatus.WAITING.name || it.status == QueueStatus.IN_SERVICE.name
    }
    val queueRevenue get() = queueEntries.filter { it.status == QueueStatus.DONE.name }.sumOf { it.price }

    val totalRevenue get() = appointmentRevenue + queueRevenue
    val totalClientsServed get() = completedAppointments + completedQueue
}

@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val appointmentRepo: AppointmentRepository,
    private val queueRepo: QueueRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ReportsUiState())
    val state: StateFlow<ReportsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            coroutineScope {
                launch {
                    appointmentRepo.observeAll()
                        .catch { _state.update { it.copy(loading = false, error = true) } }
                        .collect { list -> _state.update { it.copy(appointments = list, loading = false) } }
                }
                launch {
                    queueRepo.observeAll()
                        .catch { _state.update { it.copy(loading = false, error = true) } }
                        .collect { list -> _state.update { it.copy(queueEntries = list, loading = false) } }
                }
            }
        }
    }
}
