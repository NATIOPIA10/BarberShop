package com.natiopia.queue.barber.ui.location

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.natiopia.queue.barber.data.LocationHelper
import com.natiopia.queue.core.data.ShopRepository
import com.natiopia.queue.core.maps.GeoFence
import com.natiopia.queue.core.maps.Place
import com.natiopia.queue.core.maps.TomTomApi
import com.natiopia.queue.core.model.hasLocation
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject
import kotlin.math.roundToInt

enum class PickerError {
    NO_PIN,
    PERMISSION_DENIED,
    LOCATION_OFF,
    LOCATION_FAILED,
    OUTSIDE_AREA,        // a tapped / searched / typed place is outside Dilla
    LOCATION_OUTSIDE,    // the device's own position is outside Dilla
    SEARCH_FAILED,
    SAVE_FAILED,
}

data class PickerUiState(
    val loading: Boolean = true,
    val centerLat: Double = GeoFence.CENTER_LAT,
    val centerLng: Double = GeoFence.CENTER_LNG,
    val zoom: Double = 13.0,
    val pinLat: Double? = null,
    val pinLng: Double? = null,
    val address: String = "",
    val query: String = "",
    val results: List<Place> = emptyList(),
    val searched: Boolean = false,
    val searching: Boolean = false,
    val locating: Boolean = false,
    val resolving: Boolean = false,
    val saving: Boolean = false,
    val error: PickerError? = null,
    val outsideKm: Int = 0,          // how far outside Dilla the rejected position was
    val done: Boolean = false,
)

@HiltViewModel
class LocationPickerViewModel @Inject constructor(
    private val shops: ShopRepository,
    private val api: TomTomApi,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(PickerUiState())
    val state: StateFlow<PickerUiState> = _state.asStateFlow()
    private var resolveJob: Job? = null

    init {
        viewModelScope.launch {
            val shop = runCatching { shops.observeShop().first() }.getOrNull()
            _state.update {
                if (shop != null && shop.hasLocation() && GeoFence.contains(shop.lat, shop.lng)) {
                    it.copy(
                        loading = false, centerLat = shop.lat, centerLng = shop.lng, zoom = 16.0,
                        pinLat = shop.lat, pinLng = shop.lng, address = shop.address,
                    )
                } else {
                    // no location yet, or an old one outside Dilla: start from the map of Dilla with an empty address
                    it.copy(loading = false, address = if (shop != null && shop.hasLocation()) "" else shop?.address.orEmpty())
                }
            }
        }
    }

    private fun rejectOutside(lat: Double, lng: Double, error: PickerError) {
        val km = (GeoFence.distanceFromCenterM(lat, lng) / 1000.0).roundToInt()
        _state.update { it.copy(error = error, outsideKm = km, locating = false, resolving = false) }
    }

    /** Moves the pin if (and only if) the position is inside Dilla. Looks up the address text for it. */
    private fun setPin(lat: Double, lng: Double, outsideError: PickerError = PickerError.OUTSIDE_AREA) {
        if (!GeoFence.contains(lat, lng)) {
            rejectOutside(lat, lng, outsideError)
            return
        }
        _state.update { it.copy(pinLat = lat, pinLng = lng, error = null, resolving = true, results = emptyList(), searched = false) }
        resolveJob?.cancel()
        resolveJob = viewModelScope.launch {
            val text = api.reverseGeocode(lat, lng) ?: String.format(Locale.ROOT, "%.5f, %.5f", lat, lng)
            _state.update { it.copy(address = text, resolving = false) }
        }
    }

    fun onMapPick(lat: Double, lng: Double) = setPin(lat, lng)

    /** The map refused a tap because it was outside the allowed area. */
    fun onOutsideTap() = _state.update { it.copy(error = PickerError.OUTSIDE_AREA, outsideKm = 0) }

    fun onAddress(v: String) = _state.update { it.copy(address = v, error = null) }
    fun onQuery(v: String) = _state.update { it.copy(query = v) }

    fun search() {
        val s = _state.value
        if (s.query.isBlank() || s.searching) return
        // "6.41, 38.31" (for example copied from a map app) is used directly as a position
        val coordinates = parseCoordinates(s.query)
        if (coordinates != null) {
            setPin(coordinates.first, coordinates.second)
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(searching = true, error = null) }
            val found = api.search(s.query.trim(), GeoFence.CENTER_LAT, GeoFence.CENTER_LNG)
                ?.filter { GeoFence.contains(it.lat, it.lng) }      // only places inside Dilla
            _state.update {
                if (found == null) it.copy(searching = false, error = PickerError.SEARCH_FAILED)
                else it.copy(searching = false, results = found, searched = true)
            }
        }
    }

    /** A search result has its own address text, so no reverse lookup is needed. */
    fun pickResult(place: Place) {
        if (!GeoFence.contains(place.lat, place.lng)) {
            rejectOutside(place.lat, place.lng, PickerError.OUTSIDE_AREA)
            return
        }
        resolveJob?.cancel()
        _state.update {
            it.copy(
                pinLat = place.lat, pinLng = place.lng, address = place.label,
                results = emptyList(), searched = false, resolving = false, error = null,
            )
        }
    }

    fun onPermissionDenied() = _state.update { it.copy(error = PickerError.PERMISSION_DENIED) }

    /** Call after the location permission is granted. Uses the device's fresh position, if it is inside Dilla. */
    fun useMyLocation() {
        if (_state.value.locating) return
        if (!LocationHelper.isLocationEnabled(appContext)) {
            _state.update { it.copy(error = PickerError.LOCATION_OFF) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(locating = true, error = null) }
            val here = LocationHelper.currentLocation(appContext)
            _state.update { it.copy(locating = false) }
            if (here == null) _state.update { it.copy(error = PickerError.LOCATION_FAILED) }
            else setPin(here.first, here.second, PickerError.LOCATION_OUTSIDE)
        }
    }

    fun save() {
        val s = _state.value
        val lat = s.pinLat
        val lng = s.pinLng
        if (s.saving) return
        if (lat == null || lng == null) {
            _state.update { it.copy(error = PickerError.NO_PIN) }
            return
        }
        if (!GeoFence.contains(lat, lng)) {
            rejectOutside(lat, lng, PickerError.OUTSIDE_AREA)
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null) }
            runCatching { shops.saveLocation(s.address.trim(), lat, lng) }
                .onSuccess { _state.update { it.copy(saving = false, done = true) } }
                .onFailure { _state.update { it.copy(saving = false, error = PickerError.SAVE_FAILED) } }
        }
    }
}

private val COORDINATES = Regex("""\s*(-?\d{1,3}(?:\.\d+)?)\s*[,;\s]\s*(-?\d{1,3}(?:\.\d+)?)\s*""")

/** "6.4127, 38.3100" -> (6.4127, 38.31). Null when the text is not two numbers in range. */
private fun parseCoordinates(text: String): Pair<Double, Double>? {
    val match = COORDINATES.matchEntire(text) ?: return null
    val lat = match.groupValues[1].toDouble()
    val lng = match.groupValues[2].toDouble()
    return if (lat in -90.0..90.0 && lng in -180.0..180.0) lat to lng else null
}