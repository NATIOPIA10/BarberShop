package com.natiopia.queue.customer.ui.time

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natiopia.queue.core.data.ShopRepository
import com.natiopia.queue.core.data.StyleRepository
import com.natiopia.queue.core.logic.SlotGenerator
import com.natiopia.queue.core.model.HairStyle
import com.natiopia.queue.core.model.Shop
import com.natiopia.queue.core.model.isClosedOn
import com.natiopia.queue.core.model.WorkingDay
import com.natiopia.queue.customer.data.AuthRepository
import com.natiopia.queue.customer.data.BookingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

enum class TimeError { LOAD_FAILED, NO_HOURS }

data class TimeUiState(
    val style: HairStyle? = null,
    val dates: List<LocalDate> = emptyList(),
    val openDates: Set<LocalDate> = emptySet(),
    val closedToday: Boolean = false,
    val selected: LocalDate? = null,
    val times: List<LocalDateTime> = emptyList(),
    val loading: Boolean = true,
    val timesLoading: Boolean = false,
    val error: TimeError? = null,
)

@HiltViewModel
class TimeViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val styles: StyleRepository,
    private val shops: ShopRepository,
    private val bookings: BookingRepository,
    private val auth: AuthRepository,
) : ViewModel() {

    private val styleId = savedStateHandle.get<String>("styleId").orEmpty()
    private var shop: Shop? = null
    private var timesJob: Job? = null

    private val _state = MutableStateFlow(TimeUiState())
    val state: StateFlow<TimeUiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                auth.ensureSignedIn()
                val style = styles.getStyle(styleId) ?: error("style not found")
                val s = shops.observeShop().first() ?: error("shop not found")
                shop = s
                if (s.hours.values.none { it.open }) {
                    _state.update { it.copy(style = style, loading = false, error = TimeError.NO_HOURS) }
                    return@launch
                }
                val today = LocalDate.now()
                val dates = (0 until s.bookingWindowDays.coerceAtLeast(1)).map { today.plusDays(it.toLong()) }
                val open = dates.filter { s.hours[it.dayOfWeek.name]?.open == true && !s.isClosedOn(it) }.toSet()
                _state.update {
                    it.copy(style = style, dates = dates, openDates = open, closedToday = s.isClosedOn(today), loading = false)
                }
                dates.firstOrNull { it in open }?.let { selectDate(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = TimeError.LOAD_FAILED) }
            }
        }
    }

    fun selectDate(date: LocalDate) {
        val s = shop ?: return
        val style = _state.value.style ?: return
        timesJob?.cancel()
        timesJob = viewModelScope.launch {
            _state.update { it.copy(selected = date, times = emptyList(), timesLoading = true, error = null) }
            try {
                val day = s.hours[date.dayOfWeek.name] ?: WorkingDay()
                val times = if (!day.open || s.isClosedOn(date)) emptyList() else SlotGenerator.freeStartTimes(
                    date = date,
                    day = day,
                    stepMin = s.slotStepMin,
                    durationMin = style.durationMin,
                    occupiedKeys = bookings.occupiedKeys(date),
                    blocked = bookings.blockedTimes(date),
                    now = LocalDateTime.now(),
                )
                _state.update { it.copy(times = times, timesLoading = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(timesLoading = false, error = TimeError.LOAD_FAILED) }
            }
        }
    }

    /** Re-checks the selected day (used when the user comes back after a taken slot). */
    fun refresh() { _state.value.selected?.let { selectDate(it) } }
}
