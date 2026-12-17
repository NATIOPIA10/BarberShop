package com.natiopia.queue.barber.ui.styles

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natiopia.queue.core.ImageCodec
import com.natiopia.queue.core.data.StyleRepository
import com.natiopia.queue.core.model.HairStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

const val NEW_STYLE_ID = "new"

enum class StyleError { NAME_REQUIRED, PRICE_INVALID, DURATION_INVALID, PHOTO_FAILED, SAVE_FAILED }

data class StyleEditState(
    val isNew: Boolean = true,
    val name: String = "",
    val price: String = "",
    val duration: String = "30",
    val photo: String = "",
    val faceShapes: Set<String> = emptySet(),
    val active: Boolean = true,
    val loading: Boolean = true,
    val photoBusy: Boolean = false,
    val saving: Boolean = false,
    val error: StyleError? = null,
    val done: Boolean = false,
)

@HiltViewModel
class StyleEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: StyleRepository,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val styleId: String = savedStateHandle.get<String>("id") ?: NEW_STYLE_ID

    private val _state = MutableStateFlow(StyleEditState(isNew = styleId == NEW_STYLE_ID))
    val state: StateFlow<StyleEditState> = _state.asStateFlow()

    init {
        if (styleId == NEW_STYLE_ID) {
            _state.update { it.copy(loading = false) }
        } else {
            viewModelScope.launch {
                val style = runCatching { repo.getStyle(styleId) }.getOrNull()
                if (style == null) {
                    _state.update { it.copy(loading = false, done = true) }
                } else {
                    _state.update {
                        it.copy(
                            name = style.name,
                            price = style.price.toString(),
                            duration = style.durationMin.toString(),
                            photo = style.photoBase64,
                            faceShapes = style.faceShapes.toSet(),
                            active = style.active,
                            loading = false,
                        )
                    }
                }
            }
        }
    }

    private fun edit(f: (StyleEditState) -> StyleEditState) =
        _state.update { f(it).copy(error = null) }

    fun onName(v: String) = edit { it.copy(name = v) }
    fun onPrice(v: String) = edit { it.copy(price = v.filter(Char::isDigit).take(7)) }
    fun onDuration(v: String) = edit { it.copy(duration = v.filter(Char::isDigit).take(3)) }
    fun onActive(v: Boolean) = edit { it.copy(active = v) }
    fun toggleShape(shape: String) = edit {
        it.copy(faceShapes = if (shape in it.faceShapes) it.faceShapes - shape else it.faceShapes + shape)
    }

    fun onPhoto(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(photoBusy = true, error = null) }
            val b64 = withContext(Dispatchers.Default) { ImageCodec.uriToBase64(appContext, uri) }
            _state.update {
                if (b64 == null) it.copy(photoBusy = false, error = StyleError.PHOTO_FAILED)
                else it.copy(photoBusy = false, photo = b64)
            }
        }
    }

    fun save() {
        val s = _state.value
        if (s.saving) return
        val price = s.price.toIntOrNull()
        val duration = s.duration.toIntOrNull()
        val error = when {
            s.name.isBlank() -> StyleError.NAME_REQUIRED
            price == null -> StyleError.PRICE_INVALID
            duration == null || duration !in 5..480 -> StyleError.DURATION_INVALID
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(error = error) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            val style = HairStyle(
                id = if (s.isNew) "" else styleId,
                name = s.name.trim(),
                price = price!!,
                durationMin = duration!!,
                photoBase64 = s.photo,
                faceShapes = s.faceShapes.sorted(),
                active = s.active,
            )
            runCatching { repo.saveStyle(style) }
                .onSuccess { _state.update { it.copy(saving = false, done = true) } }
                .onFailure { _state.update { it.copy(saving = false, error = StyleError.SAVE_FAILED) } }
        }
    }

    fun delete() {
        if (_state.value.isNew) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            runCatching { repo.deleteStyle(styleId) }
                .onSuccess { _state.update { it.copy(saving = false, done = true) } }
                .onFailure { _state.update { it.copy(saving = false, error = StyleError.SAVE_FAILED) } }
        }
    }
}
