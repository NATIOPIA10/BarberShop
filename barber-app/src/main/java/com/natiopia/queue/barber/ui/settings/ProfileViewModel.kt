package com.natiopia.queue.barber.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natiopia.queue.core.data.ShopRepository
import com.natiopia.queue.core.model.hasLocation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ProfileError { NAME_REQUIRED, SAVE_FAILED }

data class ProfileUiState(
    val name: String = "",
    val phone: String = "",
    val address: String = "",          // read-only here: set on the map screen
    val hasLocation: Boolean = false,
    val loading: Boolean = true,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val error: ProfileError? = null,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repo: ShopRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileUiState())
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            var firstEmission = true
            repo.observeShop()
                .catch { _state.update { it.copy(loading = false) } }
                .collect { shop ->
                    // name and phone are filled once (so typing is never overwritten);
                    // address and location stay live, they change when the map screen saves
                    _state.update {
                        it.copy(
                            name = if (firstEmission) shop?.name.orEmpty() else it.name,
                            phone = if (firstEmission) shop?.phone.orEmpty() else it.phone,
                            address = shop?.address.orEmpty(),
                            hasLocation = shop?.hasLocation() == true,
                            loading = false,
                        )
                    }
                    firstEmission = false
                }
        }
    }

    fun onName(v: String) = _state.update { it.copy(name = v, saved = false, error = null) }
    fun onPhone(v: String) = _state.update { it.copy(phone = v, saved = false, error = null) }

    fun save() {
        val s = _state.value
        if (s.saving) return
        if (s.name.isBlank()) {
            _state.update { it.copy(error = ProfileError.NAME_REQUIRED) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null, saved = false) }
            runCatching { repo.saveProfile(s.name.trim(), s.phone.trim()) }
                .onSuccess { _state.update { it.copy(saving = false, saved = true) } }
                .onFailure { _state.update { it.copy(saving = false, error = ProfileError.SAVE_FAILED) } }
        }
    }
}
