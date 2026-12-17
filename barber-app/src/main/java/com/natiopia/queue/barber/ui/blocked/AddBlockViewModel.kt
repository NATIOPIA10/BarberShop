package com.natiopia.queue.barber.ui.blocked

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natiopia.queue.core.data.AppointmentRepository
import com.natiopia.queue.core.data.BlockedTimeRepository
import com.natiopia.queue.core.logic.toEpochMillis
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

enum class AddBlockError { INVALID_RANGE, IN_PAST, SAVE_FAILED }

data class AddBlockState(
    val startDate: LocalDate = LocalDate.now(),
    val endDate: LocalDate = LocalDate.now(),
    val allDay: Boolean = false,
    val from: String = "13:00",
    val to: String = "14:00",
    val reason: String = "",
    val busy: Boolean = false,
    val conflictCount: Int? = null,   // not null: ask the barber to confirm
    val error: AddBlockError? = null,
    val done: Boolean = false,
)

@HiltViewModel
class AddBlockViewModel @Inject constructor(
    private val blocks: BlockedTimeRepository,
    private val appointments: AppointmentRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AddBlockState())
    val state: StateFlow<AddBlockState> = _state.asStateFlow()

    private fun edit(f: (AddBlockState) -> AddBlockState) = _state.update { f(it).copy(error = null) }

    fun onStartDate(d: LocalDate) = edit { it.copy(startDate = d, endDate = if (it.endDate.isBefore(d)) d else it.endDate) }
    fun onEndDate(d: LocalDate) = edit { it.copy(endDate = if (d.isBefore(it.startDate)) it.startDate else d) }
    fun onAllDay(v: Boolean) = edit { it.copy(allDay = v) }
    fun onFrom(v: String) = edit { it.copy(from = v) }
    fun onTo(v: String) = edit { it.copy(to = v) }
    fun onReason(v: String) = edit { it.copy(reason = v.take(60)) }
    fun dismissConflict() = _state.update { it.copy(conflictCount = null) }

    private fun range(s: AddBlockState): Pair<LocalDateTime, LocalDateTime> =
        if (s.allDay) s.startDate.atStartOfDay() to s.endDate.plusDays(1).atStartOfDay()
        else LocalDateTime.of(s.startDate, LocalTime.parse(s.from)) to LocalDateTime.of(s.endDate, LocalTime.parse(s.to))

    /** [confirmed] = true after the barber accepted the "bookings in this period" warning. */
    fun save(confirmed: Boolean = false) {
        val s = _state.value
        if (s.busy) return
        val (start, end) = range(s)
        val error = when {
            !end.isAfter(start) -> AddBlockError.INVALID_RANGE
            !end.isAfter(LocalDateTime.now()) -> AddBlockError.IN_PAST
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(error = error, conflictCount = null) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null, conflictCount = null) }
            try {
                if (!confirmed) {
                    val conflicts = appointments.activeOverlapping(start.toEpochMillis(), end.toEpochMillis()).size
                    if (conflicts > 0) {
                        _state.update { it.copy(busy = false, conflictCount = conflicts) }
                        return@launch
                    }
                }
                blocks.add(start.toEpochMillis(), end.toEpochMillis(), s.reason.trim())
                _state.update { it.copy(busy = false, done = true) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(busy = false, error = AddBlockError.SAVE_FAILED) }
            }
        }
    }
}
