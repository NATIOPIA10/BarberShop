package com.natiopia.queue.customer.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natiopia.queue.core.data.AppointmentRepository
import com.natiopia.queue.core.data.QueueRepository
import com.natiopia.queue.core.data.ShopRepository
import com.natiopia.queue.core.model.Appointment
import com.natiopia.queue.core.model.QueueEntry
import com.natiopia.queue.core.model.Shop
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

data class HomeUiState(
    val shop: Shop? = null,
    val activeEntry: QueueEntry? = null,
    val myBookings: List<Appointment> = emptyList(),
    val loading: Boolean = true,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    repo: ShopRepository,
    queues: QueueRepository,
    appointments: AppointmentRepository,
    auth: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.observeShop()
                .catch { _state.update { it.copy(loading = false) } }
                .collect { shop -> _state.update { it.copy(shop = shop, loading = false) } }
        }
        viewModelScope.launch {
            try {
                val uid = auth.ensureSignedIn()
                launch {
                    queues.observeMyActive(uid)
                        .catch { }
                        .collect { entry -> _state.update { it.copy(activeEntry = entry) } }
                }
                launch {
                    appointments.observeForCustomer(uid)
                        .catch { }
                        .collect { list -> _state.update { it.copy(myBookings = list) } }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // no internet yet
            }
        }
    }
}
