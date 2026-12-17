package com.natiopia.queue.customer.ui.confirm

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import com.natiopia.queue.core.data.ShopRepository
import com.natiopia.queue.core.data.StyleRepository
import com.natiopia.queue.core.logic.toLocalDateTime
import com.natiopia.queue.core.model.HairStyle
import com.natiopia.queue.customer.data.AuthRepository
import com.natiopia.queue.customer.data.BookingRepository
import com.natiopia.queue.customer.data.CustomerPrefs
import com.natiopia.queue.customer.data.SlotTakenException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import javax.inject.Inject

enum class ConfirmError { NAME_REQUIRED, PHONE_INVALID, SLOT_TAKEN, NO_INTERNET, FAILED, LOAD_FAILED }

data class ConfirmUiState(
    val style: HairStyle? = null,
    val start: LocalDateTime? = null,
    val name: String = "",
    val phone: String = "",
    val loading: Boolean = true,
    val saving: Boolean = false,
    val error: ConfirmError? = null,
    val appointmentId: String? = null,
)

@HiltViewModel
class ConfirmViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val styles: StyleRepository,
    private val shops: ShopRepository,
    private val bookings: BookingRepository,
    private val auth: AuthRepository,
    private val prefs: CustomerPrefs,
) : ViewModel() {

    private val styleId = savedStateHandle.get<String>("styleId").orEmpty()
    private val startMillis = savedStateHandle.get<Long>("start") ?: 0L

    private val _state = MutableStateFlow(
        ConfirmUiState(start = startMillis.toLocalDateTime(), name = prefs.name, phone = prefs.phone)
    )
    val state: StateFlow<ConfirmUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { styles.getStyle(styleId) }
                .onSuccess { style ->
                    _state.update {
                        if (style == null) it.copy(loading = false, error = ConfirmError.LOAD_FAILED)
                        else it.copy(style = style, loading = false)
                    }
                }
                .onFailure { _state.update { it.copy(loading = false, error = ConfirmError.LOAD_FAILED) } }
        }
    }

    fun onName(v: String) = _state.update { it.copy(name = v, error = null) }
    fun onPhone(v: String) = _state.update { it.copy(phone = v, error = null) }

    private fun normalizedPhone(raw: String) = raw.filter { it.isDigit() || it == '+' }

    fun confirm() {
        val s = _state.value
        val style = s.style ?: return
        val start = s.start ?: return
        if (s.saving) return
        val phone = normalizedPhone(s.phone)
        val error = when {
            s.name.isBlank() -> ConfirmError.NAME_REQUIRED
            !Regex("^\\+?\\d{9,13}$").matches(phone) -> ConfirmError.PHONE_INVALID
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(error = error) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            try {
                val uid = auth.ensureSignedIn()
                val step = shops.observeShop().first()?.slotStepMin ?: 15
                val id = bookings.book(uid, style, start, step, s.name.trim(), phone)
                prefs.name = s.name.trim()
                prefs.phone = phone
                _state.update { it.copy(saving = false, appointmentId = id) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: SlotTakenException) {
                _state.update { it.copy(saving = false, error = ConfirmError.SLOT_TAKEN) }
            } catch (e: Exception) {
                val code = (e as? FirebaseFirestoreException)?.code
                val err = if (code == FirebaseFirestoreException.Code.UNAVAILABLE) ConfirmError.NO_INTERNET
                else ConfirmError.FAILED
                _state.update { it.copy(saving = false, error = err) }
            }
        }
    }
}
