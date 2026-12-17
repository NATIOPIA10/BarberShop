package com.natiopia.queue.barber.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.natiopia.queue.core.data.AppointmentRepository
import com.natiopia.queue.core.data.QueueRepository
import com.natiopia.queue.core.data.ShopRepository
import com.natiopia.queue.core.data.StyleRepository
import com.natiopia.queue.core.model.Appointment
import com.natiopia.queue.core.model.BookingStatus
import com.natiopia.queue.core.model.HairStyle
import com.natiopia.queue.core.model.QueueEntry
import com.natiopia.queue.core.model.QueueStatus
import com.natiopia.queue.core.model.Shop
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class TodayUiState(
    val date: LocalDate = LocalDate.now(),
    val shop: Shop? = null,
    val appointments: List<Appointment> = emptyList(),
    val queue: List<QueueEntry> = emptyList(),
    val styles: List<HairStyle> = emptyList(),
    val loading: Boolean = true,
    val error: Boolean = false,
) {
    val waitingCount get() = queue.count { it.status == QueueStatus.WAITING.name }
    val hasInService get() = queue.any { it.status == QueueStatus.IN_SERVICE.name }
    val activeBookings get() = appointments.count {
        it.status != BookingStatus.CANCELLED.name && it.status != BookingStatus.NO_SHOW.name
    }
    val doneCount get() = appointments.count { it.status == BookingStatus.DONE.name } +
        queue.count { it.status == QueueStatus.DONE.name }
    val earned get() = appointments.filter { it.status == BookingStatus.DONE.name }.sumOf { it.price } +
        queue.filter { it.status == QueueStatus.DONE.name }.sumOf { it.price }
}

@HiltViewModel
class TodayViewModel @Inject constructor(
    private val appointments: AppointmentRepository,
    private val queues: QueueRepository,
    private val shops: ShopRepository,
    private val styleRepo: StyleRepository,
    private val auth: FirebaseAuth,
) : ViewModel() {

    private val date = MutableStateFlow(LocalDate.now())
    private val _state = MutableStateFlow(TodayUiState())
    val state: StateFlow<TodayUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            shops.observeShop().catch { }.collect { shop -> _state.update { it.copy(shop = shop) } }
        }
        viewModelScope.launch {
            styleRepo.observeStyles().catch { }
                .collect { all -> _state.update { it.copy(styles = all.filter { s -> s.active }) } }
        }
        viewModelScope.launch {
            // collectLatest cancels both listeners of the previous day when the day changes
            date.collectLatest { d ->
                _state.update {
                    it.copy(date = d, loading = true, error = false, appointments = emptyList(), queue = emptyList())
                }
                coroutineScope {
                    launch {
                        appointments.observeDay(d)
                            .catch { _state.update { s -> s.copy(loading = false, error = true) } }
                            .collect { list -> _state.update { it.copy(appointments = list, loading = false) } }
                    }
                    launch {
                        queues.observeEntries(d)
                            .catch { _state.update { s -> s.copy(loading = false, error = true) } }
                            .collect { list ->
                                _state.update { it.copy(queue = list.sortedBy { e -> e.ticketNumber }, loading = false) }
                            }
                    }
                }
            }
        }
    }

    fun prevDay() { date.value = date.value.minusDays(1) }
    fun nextDay() { date.value = date.value.plusDays(1) }

    private fun run(block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }.onFailure { _state.update { it.copy(error = true) } }
        }
    }

    /** open = false closes the shop for today: customers can no longer book or join the queue today. */
    fun setOpenToday(open: Boolean) = run { shops.setClosedToday(!open) }

    /** open = false pauses the queue (booking ahead still works). */
    fun setQueueOpen(open: Boolean) = run { shops.setQueuePaused(!open) }

    fun setQueueStatus(entry: QueueEntry, status: QueueStatus) = run { queues.setStatus(entry, status) }

    /** Marks a booking (for example no-show). Finished statuses also free the booked time. */
    fun setAppointmentStatus(appointment: Appointment, status: BookingStatus) = run {
        appointments.setStatus(appointment, status, _state.value.shop?.slotStepMin ?: 15)
    }

    fun addWalkIn(style: HairStyle, name: String, phone: String) = run {
        queues.join(
            ownerUid = auth.currentUser?.uid.orEmpty(),
            customerUid = "walk-in",
            style = style,
            name = name.trim(),
            phone = phone.filter { it.isDigit() || it == '+' },
        )
    }
}
