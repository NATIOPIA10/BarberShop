package com.natiopia.queue.barber.ui.location

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.natiopia.queue.barber.BuildConfig
import com.natiopia.queue.barber.data.LocationHelper
import com.natiopia.queue.barber.R
import com.natiopia.queue.barber.ui.components.SubScreen
import com.natiopia.queue.core.maps.GeoFence
import com.natiopia.queue.core.maps.TomTomMapView

@Composable
fun LocationPickerScreen(onBack: () -> Unit, vm: LocationPickerViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(s.done) { if (s.done) onBack() }

    // true while a permission request was started by tapping the button (not by opening the screen)
    var wantsLocation by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val allowed = result.values.any { it }
        if (allowed && wantsLocation) vm.useMyLocation()
        if (!allowed && wantsLocation) vm.onPermissionDenied()
        wantsLocation = false
    }

    // Ask for the location permission as soon as this screen opens
    LaunchedEffect(Unit) {
        if (!LocationHelper.hasPermission(context)) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    SubScreen(stringResource(R.string.picker_title), onBack) { padding ->
        when {
            BuildConfig.TOMTOM_API_KEY.isBlank() -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.picker_no_key), modifier = Modifier.padding(32.dp), textAlign = TextAlign.Center)
            }
            s.loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            else -> Column(Modifier.fillMaxSize().padding(padding)) {
                // ---- search
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = s.query, onValueChange = vm::onQuery, singleLine = true,
                            label = { Text(stringResource(R.string.picker_search_label)) },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { vm.search() }),
                            modifier = Modifier.weight(1f),
                        )
                        Button(onClick = vm::search, enabled = !s.searching && s.query.isNotBlank()) {
                            if (s.searching) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            else Text(stringResource(R.string.picker_search))
                        }
                    }
                    s.results.forEach { place ->
                        Text(
                            place.label,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.fillMaxWidth().clickable { vm.pickResult(place) }.padding(vertical = 8.dp),
                        )
                    }
                    if (s.searched && s.results.isEmpty() && !s.searching) {
                        Text(stringResource(R.string.picker_no_results), style = MaterialTheme.typography.bodySmall)
                    }
                }

                // ---- map
                Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                    TomTomMapView(
                        apiKey = BuildConfig.TOMTOM_API_KEY,
                        lat = s.centerLat,
                        lng = s.centerLng,
                        zoom = s.zoom,
                        pinLat = s.pinLat,
                        pinLng = s.pinLng,
                        pickable = true,
                        modifier = Modifier.fillMaxSize(),
                        onPick = vm::onMapPick,
                        fenceLat = GeoFence.CENTER_LAT,
                        fenceLng = GeoFence.CENTER_LNG,
                        fenceRadiusM = GeoFence.RADIUS_M,
                        onOutside = vm::onOutsideTap,
                    )
                }

                // ---- actions
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (LocationHelper.hasPermission(context)) {
                                vm.useMyLocation()
                            } else {
                                wantsLocation = true
                                permissionLauncher.launch(
                                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                                )
                            }
                        },
                        enabled = !s.locating,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (s.locating) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text(stringResource(R.string.picker_use_current))
                    }

                    Text(
                        stringResource(R.string.picker_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    OutlinedTextField(
                        value = s.address, onValueChange = vm::onAddress,
                        enabled = s.pinLat != null,
                        label = { Text(stringResource(if (s.resolving) R.string.picker_resolving else R.string.picker_address)) },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    s.error?.let { error ->
                        Text(
                            when (error) {
                                PickerError.NO_PIN -> stringResource(R.string.error_no_pin)
                                PickerError.PERMISSION_DENIED -> stringResource(R.string.error_location_denied)
                                PickerError.LOCATION_OFF -> stringResource(R.string.error_location_off)
                                PickerError.LOCATION_FAILED -> stringResource(R.string.error_location_failed)
                                PickerError.OUTSIDE_AREA -> stringResource(R.string.error_outside_area)
                                PickerError.LOCATION_OUTSIDE -> stringResource(R.string.error_location_outside, s.outsideKm)
                                PickerError.SEARCH_FAILED -> stringResource(R.string.error_search_failed)
                                PickerError.SAVE_FAILED -> stringResource(R.string.error_save_failed)
                            },
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (error == PickerError.PERMISSION_DENIED || error == PickerError.LOCATION_OFF) {
                            TextButton(onClick = {
                                val intent = if (error == PickerError.LOCATION_OFF) {
                                    Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                                } else {
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                                }
                                runCatching { context.startActivity(intent) }
                            }) { Text(stringResource(R.string.picker_open_settings)) }
                        }
                    }

                    Button(
                        onClick = vm::save,
                        enabled = !s.saving && s.pinLat != null && !s.resolving,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (s.saving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Text(stringResource(R.string.picker_save))
                    }
                }
            }
        }
    }
}