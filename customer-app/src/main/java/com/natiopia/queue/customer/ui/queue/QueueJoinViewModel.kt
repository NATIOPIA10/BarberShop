package com.natiopia.queue.customer.ui.queue

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import com.natiopia.queue.core.data.QueueRepository
import com.natiopia.queue.core.data.ShopRepository
import com.natiopia.queue.core.data.StyleRepository
import com.natiopia.queue.core.logic.QueueEstimator
import com.natiopia.queue.core.model.HairStyle
import com.natiopia.queue.core.model.QueueBoardEntry
import com.natiopia.queue.core.model.QueueStatus
import com.natiopia.queue.core.model.Shop
import com.natiopia.queue.core.model.isClosedOn
import com.natiopia.queue.core.model.isOpenNow
import com.natiopia.queue.customer.R
import com.natiopia.queue.customer.data.AuthRepository
import com.natiopia.queue.customer.data.CustomerPrefs
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

enum class JoinError { NAME_REQUIRED, PHONE_INVALID, UNAVAILABLE, NO_INTERNET, FAILED, LOAD_FAILED }

data class QueueJoinUiState(
    val style: HairStyle? = null,
    val shop: Shop? = null,
    val waitingCount: Int = 0,
    val waitMin: Int = 0,
    val name: String = "",
    val phone: String = "",
    val loading: Boolean = true,
    val joining: Boolean = false,
    val error: JoinError? = null,
    val joinedId: String? = null,
) {
    /** String resource explaining why the queue cannot be joined right now, or null when it can. */
    fun unavailableReason(now: LocalDateTime): Int? {
        val s = shop ?: return null
        return when {
            s.isClosedOn(now.toLocalDate()) -> R.string.queue_unavailable_closed
            s.queuePaused -> R.string.queue_unavailable_paused
            !s.isOpenNow(now) -> R.string.queue_unavailable_hours
            else -> null
        }
    }
}

@HiltViewModel
class QueueJoinViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val styles: StyleRepository,
    private val shops: ShopRepository,
    private val queues: QueueRepository,
    private val auth: AuthRepository,
    private val prefs: CustomerPrefs,
) : ViewModel() {

    private val styleId = savedStateHandle.get<String>("styleId").orEmpty()

    private val _state = MutableStateFlow(QueueJoinUiState(name = prefs.name, phone = prefs.phone))
    val state: StateFlow<QueueJoinUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching { styles.getStyle(styleId) }
                .onSuccess { style ->
                    _state.update {
                        if (style == null) it.copy(loading = false, error = JoinError.LOAD_FAILED)
                        else it.copy(style = style, loading = false)
                    }
                }
                .onFailure { _state.update { it.copy(loading = false, error = JoinError.LOAD_FAILED) } }
        }
        viewModelScope.launch {
            shops.observeShop().catch { }.collect { shop -> _state.update { it.copy(shop = shop) } }
        }
        viewModelScope.launch {
            try {
                auth.ensureSignedIn()
                queues.observeBoard(LocalDate.now()).catch { }.collect { board -> applyBoard(board) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // the numbers stay at zero until the internet is back
            }
        }
    }

    private fun applyBoard(board: List<QueueBoardEntry>) {
        val waiting = board.filter { it.status == QueueStatus.WAITING.name }
        val serving = board.firstOrNull { it.status == QueueStatus.IN_SERVICE.name }
        val remaining = serving?.let {
            QueueEstimator.remainingMin(it.durationMin, it.startedAt, System.currentTimeMillis())
        } ?: 0
        val wait = QueueEstimator.waitMinutes(waiting.map { it.durationMin }, remaining)
        _state.update { it.copy(waitingCount = waiting.size, waitMin = wait) }
    }

    fun onName(v: String) = _state.update { it.copy(name = v, error = null) }
    fun onPhone(v: String) = _state.update { it.copy(phone = v, error = null) }

    fun join() {
        val s = _state.value
        val style = s.style ?: return
        if (s.joining || s.unavailableReason(LocalDateTime.now()) != null) return
        val phone = s.phone.filter { it.isDigit() || it == '+' }
        val error = when {
            s.name.isBlank() -> JoinError.NAME_REQUIRED
            !Regex("^\\+?\\d{9,13}$").matches(phone) -> JoinError.PHONE_INVALID
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(error = error) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(joining = true, error = null) }
            try {
                val uid = auth.ensureSignedIn()
                val id = queues.join(ownerUid = uid, customerUid = uid, style = style, name = s.name.trim(), phone = phone)
                prefs.name = s.name.trim()
                prefs.phone = phone
                _state.update { it.copy(joining = false, joinedId = id) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val code = (e as? FirebaseFirestoreException)?.code
                val err = when (code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED -> JoinError.UNAVAILABLE
                    FirebaseFirestoreException.Code.UNAVAILABLE -> JoinError.NO_INTERNET
                    else -> JoinError.FAILED
                }
                _state.update { it.copy(joining = false, error = err) }
            }
        }
    }
}
