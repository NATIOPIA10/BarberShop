package com.natiopia.queue.customer.ui.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.natiopia.queue.core.maps.TomTomMapView
import com.natiopia.queue.core.model.hasLocation
import com.natiopia.queue.customer.BuildConfig
import com.natiopia.queue.customer.R
import com.natiopia.queue.customer.ui.components.SubScreen
import com.natiopia.queue.customer.ui.components.openDirections

@Composable
fun ShopMapScreen(onBack: () -> Unit, vm: ShopMapViewModel = hiltViewModel()) {
    val s by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    SubScreen(stringResource(R.string.shop_map_title), onBack) { padding ->
        val shop = s.shop
        when {
            s.loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            shop == null || !shop.hasLocation() -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.map_no_location), modifier = Modifier.padding(32.dp), textAlign = TextAlign.Center)
            }
            BuildConfig.TOMTOM_API_KEY.isBlank() -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.map_no_key), modifier = Modifier.padding(32.dp), textAlign = TextAlign.Center)
            }
            else -> Column(Modifier.fillMaxSize().padding(padding)) {
                Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                    TomTomMapView(
                        apiKey = BuildConfig.TOMTOM_API_KEY,
                        lat = shop.lat,
                        lng = shop.lng,
                        zoom = 16.0,
                        pinLat = shop.lat,
                        pinLng = shop.lng,
                        pickable = false,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(shop.name, style = MaterialTheme.typography.titleMedium)
                    if (shop.address.isNotBlank()) Text(shop.address, style = MaterialTheme.typography.bodyMedium)
                    Button(
                        onClick = { openDirections(context, shop.name, shop.lat, shop.lng) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.home_directions)) }
                }
            }
        }
    }
}
