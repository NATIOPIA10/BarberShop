package com.natiopia.queue.customer.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natiopia.queue.core.data.ShopRepository
import com.natiopia.queue.core.model.Shop
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShopMapUiState(val shop: Shop? = null, val loading: Boolean = true)

@HiltViewModel
class ShopMapViewModel @Inject constructor(repo: ShopRepository) : ViewModel() {
    private val _state = MutableStateFlow(ShopMapUiState())
    val state: StateFlow<ShopMapUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.observeShop()
                .catch { _state.update { it.copy(loading = false) } }
                .collect { shop -> _state.update { ShopMapUiState(shop = shop, loading = false) } }
        }
    }
}
