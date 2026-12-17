package com.natiopia.queue.customer.ui.bookings

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natiopia.queue.core.data.AppointmentRepository
import com.natiopia.queue.core.data.ShopRepository
import com.natiopia.queue.core.model.Appointment
import com.natiopia.queue.core.model.BookingStatus
import com.natiopia.queue.core.model.Shop
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BookingDetailUiState(
    val appointment: Appointment? = null,
    val shop: Shop? = null,
    val loading: Boolean = true,
    val cancelling: Boolean = false,
    val error: Boolean = false,
) {
    /** Cancelling is allowed while still "booked" and before the shop's cutoff (default 60 min). */
    fun canCancel(nowMillis: Long): Boolean {
        val a = appointment ?: return false
        val cutoff = (shop?.cancelCutoffMin ?: 60) * 60_000L
        return a.status == BookingStatus.BOOKED.name && nowMillis <= a.startTime - cutoff
    }
}

@HiltViewModel
class BookingDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: AppointmentRepository,
    private val shops: ShopRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(BookingDetailUiState())
    val state: StateFlow<BookingDetailUiState> = _state.asStateFlow()

    init {
        val id = savedStateHandle.get<String>("id").orEmpty()
        viewModelScope.launch {
            val shop = runCatching { shops.observeShop().first() }.getOrNull()
            _state.update { it.copy(shop = shop) }
        }
        viewModelScope.launch {
            repo.observe(id)
                .catch { _state.update { it.copy(loading = false, error = true) } }
                .collect { a -> _state.update { it.copy(appointment = a, loading = false) } }
        }
    }

    fun cancel() {
        val s = _state.value
        val a = s.appointment ?: return
        if (s.cancelling || !s.canCancel(System.currentTimeMillis())) return
        viewModelScope.launch {
            _state.update { it.copy(cancelling = true, error = false) }
            val step = s.shop?.slotStepMin ?: 15
            runCatching { repo.setStatus(a, BookingStatus.CANCELLED, step) }
                .onFailure { _state.update { it.copy(error = true) } }
            _state.update { it.copy(cancelling = false) }
        }
    }
}
