package com.natiopia.queue.barber.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natiopia.queue.core.data.ShopRepository
import com.natiopia.queue.core.model.WorkingDay
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalTime
import javax.inject.Inject

enum class HoursError { INVALID_TIMES, SAVE_FAILED }

data class HoursUiState(
    val days: Map<DayOfWeek, WorkingDay> = defaultDays(),
    val stepMin: Int = 15,
    val loading: Boolean = true,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val error: HoursError? = null,
)

/** Monday to Saturday open 09:00-18:00, Sunday closed. */
private fun defaultDays(): Map<DayOfWeek, WorkingDay> =
    DayOfWeek.values().associateWith { WorkingDay(open = it != DayOfWeek.SUNDAY) }

@HiltViewModel
class HoursViewModel @Inject constructor(
    private val repo: ShopRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HoursUiState())
    val state: StateFlow<HoursUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val shop = runCatching { repo.observeShop().first() }.getOrNull()
            _state.update {
                val saved = shop?.hours.orEmpty()
                it.copy(
                    days = if (saved.isEmpty()) defaultDays()
                    else DayOfWeek.values().associateWith { d -> saved[d.name] ?: WorkingDay(open = false) },
                    stepMin = shop?.slotStepMin ?: 15,
                    loading = false,
                )
            }
        }
    }

    private fun updateDay(day: DayOfWeek, f: (WorkingDay) -> WorkingDay) = _state.update { s ->
        s.copy(
            days = s.days.toMutableMap().also { it[day] = f(it.getValue(day)) },
            saved = false,
            error = null,
        )
    }

    fun setOpen(day: DayOfWeek, open: Boolean) = updateDay(day) { it.copy(open = open) }
    fun setOpenTime(day: DayOfWeek, v: String) = updateDay(day) { it.copy(openTime = v) }
    fun setCloseTime(day: DayOfWeek, v: String) = updateDay(day) { it.copy(closeTime = v) }
    fun setBreak(day: DayOfWeek, enabled: Boolean) = updateDay(day) {
        if (enabled) it.copy(breakStart = "13:00", breakEnd = "14:00")
        else it.copy(breakStart = null, breakEnd = null)
    }
    fun setBreakStart(day: DayOfWeek, v: String) = updateDay(day) { it.copy(breakStart = v) }
    fun setBreakEnd(day: DayOfWeek, v: String) = updateDay(day) { it.copy(breakEnd = v) }
    fun setStep(step: Int) = _state.update { it.copy(stepMin = step, saved = false, error = null) }

    private fun WorkingDay.isValid(): Boolean {
        if (!open) return true
        val o = LocalTime.parse(openTime)
        val c = LocalTime.parse(closeTime)
        if (!o.isBefore(c)) return false
        if (breakStart != null && breakEnd != null) {
            val bs = LocalTime.parse(breakStart)
            val be = LocalTime.parse(breakEnd)
            if (!bs.isBefore(be) || bs.isBefore(o) || be.isAfter(c)) return false
        }
        return true
    }

    fun save() {
        val s = _state.value
        if (s.saving) return
        if (!s.days.values.all { it.isValid() }) {
            _state.update { it.copy(error = HoursError.INVALID_TIMES) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null, saved = false) }
            runCatching { repo.saveHours(s.days.mapKeys { it.key.name }, s.stepMin) }
                .onSuccess { _state.update { it.copy(saving = false, saved = true) } }
                .onFailure { _state.update { it.copy(saving = false, error = HoursError.SAVE_FAILED) } }
        }
    }
}
