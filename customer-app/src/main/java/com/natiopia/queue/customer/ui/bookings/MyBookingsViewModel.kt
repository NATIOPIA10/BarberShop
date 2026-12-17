package com.natiopia.queue.customer.ui.bookings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natiopia.queue.core.data.AppointmentRepository
import com.natiopia.queue.core.model.Appointment
import com.natiopia.queue.customer.data.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MyBookingsUiState(
    val bookings: List<Appointment> = emptyList(),
    val loading: Boolean = true,
    val error: Boolean = false,
)

@HiltViewModel
class MyBookingsViewModel @Inject constructor(
    repo: AppointmentRepository,
    auth: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(MyBookingsUiState())
    val state: StateFlow<MyBookingsUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val uid = auth.ensureSignedIn()
                repo.observeForCustomer(uid)
                    .catch { _state.update { it.copy(loading = false, error = true) } }
                    .collect { list -> _state.update { MyBookingsUiState(bookings = list, loading = false) } }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = true) }
            }
        }
    }
}
