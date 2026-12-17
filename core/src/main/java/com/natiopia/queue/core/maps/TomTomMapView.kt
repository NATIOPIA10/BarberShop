package com.natiopia.queue.core.maps

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

private const val TILE = 256.0
private const val MIN_ZOOM = 2.0
private const val MAX_ZOOM = 18.0

// ---------------------------------------------------------------- Web Mercator helpers
// u and v are "normalized world" coordinates: 0..1 across the whole map.

private fun lngToU(lng: Double): Double = (lng + 180.0) / 360.0

private fun uToLng(u: Double): Double {
    val wrapped = ((u % 1.0) + 1.0) % 1.0
    return wrapped * 360.0 - 180.0
}

private fun latToV(lat: Double): Double {
    val clamped = lat.coerceIn(-85.0511, 85.0511)
    val rad = Math.toRadians(clamped)
    return 0.5 - ln(tan(PI / 4.0 + rad / 2.0)) / (2.0 * PI)
}

private fun vToLat(v: Double): Double = Math.toDegrees(atan(sinh(PI * (1.0 - 2.0 * v))))

// ---------------------------------------------------------------- tile download

private data class TileKey(val z: Int, val x: Int, val y: Int)
private data class PlacedTile(val tx: Int, val ty: Int, val key: TileKey)

private sealed interface TileResult {
    class Ok(val image: ImageBitmap) : TileResult
    class Failed(val message: String) : TileResult
}

/** Downloads TomTom raster map tiles and keeps the most recent ones in memory. Used on the main thread only. */
private class TileLoader(
    private val apiKey: String,
    private val scope: CoroutineScope,
    private val onLoaded: () -> Unit,
    private val onStatus: (String?) -> Unit,
) {
    private val cache = object : LinkedHashMap<TileKey, ImageBitmap>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<TileKey, ImageBitmap>?): Boolean = size > 120
    }
    private val inFlight = HashSet<TileKey>()
    private val attempts = HashMap<TileKey, Int>()
    private val gate = Semaphore(6)

    fun get(key: TileKey): ImageBitmap? = cache[key]

    /** A failed download is retried up to 3 more times (1.5 s, 3 s, 4.5 s later) before an error is shown. */
    fun request(key: TileKey, isRetry: Boolean = false) {
        if (cache.containsKey(key) || inFlight.contains(key)) return
        if (!isRetry) attempts.remove(key)
        inFlight.add(key)
        scope.launch {
            val result = withContext(Dispatchers.IO) { gate.withPermit { download(key) } }
            inFlight.remove(key)
            when (result) {
                is TileResult.Ok -> {
                    attempts.remove(key)
                    cache[key] = result.image
                    onStatus(null)
                    onLoaded()
                }
                is TileResult.Failed -> {
                    val tries = (attempts[key] ?: 0) + 1
                    attempts[key] = tries
                    if (tries < 4) {
                        delay(1_500L * tries)
                        request(key, isRetry = true)
                    } else {
                        onStatus(result.message)
                    }
                }
            }
        }
    }

    private fun download(key: TileKey): TileResult {
        val url = URL("https://api.tomtom.com/map/1/tile/basic/main/${key.z}/${key.x}/${key.y}.png?key=$apiKey")
        val connection = url.openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            val code = connection.responseCode
            if (code != 200) {
                TileResult.Failed("Map tiles: HTTP $code. Check your TomTom key (it must allow Map Display).")
            } else {
                val bitmap = BitmapFactory.decodeStream(connection.inputStream)
                if (bitmap == null) TileResult.Failed("Map tiles: could not read the image.")
                else TileResult.Ok(bitmap.asImageBitmap())
            }
        } catch (e: Exception) {
            TileResult.Failed("Map tiles: no internet connection.")
        } finally {
            connection.disconnect()
        }
    }
}

// ---------------------------------------------------------------- the map

/**
 * TomTom map drawn directly with Compose: TomTom raster tiles, finger pan and pinch zoom, + / - buttons.
 * No WebView, no JavaScript. If tiles cannot load, a red message on the map says why.
 *  - [pinLat]/[pinLng]: where the pin is. Changing them from outside (search result, current location)
 *    moves the pin and centres the map there.
 *  - [pickable]: tap the map to place the pin; [onPick] receives the tapped position.
 * [lat], [lng] and [zoom] only set the first camera position.
 *  - [fenceLat]/[fenceLng]/[fenceRadiusM]: optional allowed area. It is drawn as a blue circle, and a tap
 *    outside it does not place the pin; [onOutside] is called instead.
 */
@Composable
fun TomTomMapView(
    apiKey: String,
    lat: Double,
    lng: Double,
    zoom: Double,
    pinLat: Double?,
    pinLng: Double?,
    pickable: Boolean,
    modifier: Modifier = Modifier,
    onPick: (Double, Double) -> Unit = { _, _ -> },
    fenceLat: Double? = null,
    fenceLng: Double? = null,
    fenceRadiusM: Double? = null,
    onOutside: () -> Unit = {},
) {
    val dens = LocalDensity.current.density.toDouble()
    val currentOnPick by rememberUpdatedState(onPick)
    val currentOnOutside by rememberUpdatedState(onOutside)
    val currentPickable by rememberUpdatedState(pickable)

    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    var zoomLevel by remember { mutableDoubleStateOf(zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)) }
    var cu by remember { mutableDoubleStateOf(lngToU(lng)) }
    var cv by remember { mutableDoubleStateOf(latToV(lat)) }
    var pin by remember {
        mutableStateOf<Pair<Double, Double>?>(if (pinLat != null && pinLng != null) pinLat to pinLng else null)
    }
    var loadedCount by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val loader = remember(apiKey) {
        TileLoader(apiKey, scope, onLoaded = { loadedCount++ }, onStatus = { status = it })
    }

    // Which tiles are on screen right now
    val worldCss = TILE * 2.0.pow(zoomLevel)              // size of the whole world in dp at this zoom
    val wCss = viewSize.width / dens
    val hCss = viewSize.height / dens
    val leftCss = cu * worldCss - wCss / 2.0
    val topCss = cv * worldCss - hCss / 2.0
    val tz = floor(zoomLevel).toInt().coerceIn(0, 18)
    val tileCss = TILE * 2.0.pow(zoomLevel - tz)
    val n = 1 shl tz
    val placed: List<PlacedTile> =
        if (viewSize.width == 0 || viewSize.height == 0) emptyList()
        else {
            val x0 = floor(leftCss / tileCss).toInt()
            val x1 = floor((leftCss + wCss) / tileCss).toInt()
            val y0 = max(0, floor(topCss / tileCss).toInt())
            val y1 = min(n - 1, floor((topCss + hCss) / tileCss).toInt())
            buildList {
                for (ty in y0..y1) {
                    for (tx in x0..x1) add(PlacedTile(tx, ty, TileKey(tz, Math.floorMod(tx, n), ty)))
                }
            }
        }

    val keys = placed.map { it.key }
    LaunchedEffect(keys, loader) { keys.forEach { loader.request(it) } }

    // A pin position that did not come from a tap on this map (search result, current location): go there.
    LaunchedEffect(pinLat, pinLng) {
        if (pinLat != null && pinLng != null) {
            val target = pinLat to pinLng
            if (target != pin) {
                pin = target
                cu = lngToU(pinLng)
                cv = latToV(pinLat)
                zoomLevel = max(zoomLevel, 16.0)
            }
        }
    }

    Box(modifier.onSizeChanged { viewSize = it }.clipToBounds()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoomChange, _ ->
                        val w0 = TILE * 2.0.pow(zoomLevel)
                        cu -= (pan.x / dens) / w0
                        cv -= (pan.y / dens) / w0
                        if (zoomChange != 1f) {
                            val newZoom = (zoomLevel + log2(zoomChange.toDouble())).coerceIn(MIN_ZOOM, MAX_ZOOM)
                            // keep the point under the fingers where it is
                            val dx = (centroid.x - viewSize.width / 2.0) / dens
                            val dy = (centroid.y - viewSize.height / 2.0) / dens
                            val pu = cu + dx / w0
                            val pv = cv + dy / w0
                            val w1 = TILE * 2.0.pow(newZoom)
                            cu = pu - dx / w1
                            cv = pv - dy / w1
                            zoomLevel = newZoom
                        }
                        cv = cv.coerceIn(0.0, 1.0)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { offset ->
                        if (currentPickable) {
                            val w = TILE * 2.0.pow(zoomLevel)
                            val u = cu + ((offset.x - viewSize.width / 2.0) / dens) / w
                            val v = cv + ((offset.y - viewSize.height / 2.0) / dens) / w
                            val tapLat = vToLat(v.coerceIn(0.0, 1.0))
                            val tapLng = uToLng(u)
                            if (fenceLat != null && fenceLng != null && fenceRadiusM != null &&
                                GeoFence.distanceMeters(tapLat, tapLng, fenceLat, fenceLng) > fenceRadiusM
                            ) {
                                currentOnOutside()
                            } else {
                                pin = tapLat to tapLng
                                currentOnPick(tapLat, tapLng)
                            }
                        }
                    })
                },
        ) {
            val redraw = loadedCount   // reading it redraws the map whenever a tile arrives
            drawRect(Color(0xFFE5E3DF))

            for (p in placed) {
                val image = loader.get(p.key) ?: continue
                val dx = ((p.tx * tileCss - leftCss) * dens).roundToInt()
                val dy = ((p.ty * tileCss - topCss) * dens).roundToInt()
                val side = ceil(tileCss * dens).toInt()
                drawImage(image = image, dstOffset = IntOffset(dx, dy), dstSize = IntSize(side, side))
            }

            if (fenceLat != null && fenceLng != null && fenceRadiusM != null) {
                val fx = ((lngToU(fenceLng) * worldCss - leftCss) * dens).toFloat()
                val fy = ((latToV(fenceLat) * worldCss - topCss) * dens).toFloat()
                val metersPerCssPixel = 40_075_016.686 * cos(Math.toRadians(fenceLat)) / worldCss
                val radiusPx = (fenceRadiusM / metersPerCssPixel * dens).toFloat()
                drawCircle(Color(0x22FF7D13), radiusPx, Offset(fx, fy))
                drawCircle(Color(0xFFFF7D13), radiusPx, Offset(fx, fy), style = Stroke(width = 2.dp.toPx()))
            }

            val current = pin
            if (current != null) {
                val px = ((lngToU(current.second) * worldCss - leftCss) * dens).toFloat()
                val py = ((latToV(current.first) * worldCss - topCss) * dens).toFloat()
                val r = 11.dp.toPx()
                val cx = px
                val cy = py - 2.4f * r
                val red = Color(0xFFB3261E)
                val tip = Path().apply {
                    moveTo(px, py)
                    lineTo(cx - r * 0.85f, cy + r * 0.5f)
                    lineTo(cx + r * 0.85f, cy + r * 0.5f)
                    close()
                }
                drawPath(tip, red)
                drawCircle(red, r, Offset(cx, cy))
                drawCircle(Color.White, r * 0.4f, Offset(cx, cy))
            }
        }

        Text(
            "© TomTom",
            fontSize = 10.sp,
            color = Color.DarkGray,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(4.dp)
                .background(Color(0xB3FFFFFF))
                .padding(horizontal = 4.dp),
        )

        Column(
            Modifier.align(Alignment.BottomEnd).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ZoomButton("+") { zoomLevel = (zoomLevel + 1.0).coerceIn(MIN_ZOOM, MAX_ZOOM) }
            ZoomButton("-") { zoomLevel = (zoomLevel - 1.0).coerceIn(MIN_ZOOM, MAX_ZOOM) }
        }

        val message = status
        if (message != null) {
            Text(
                message,
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(8.dp)
                    .background(Color.White, RoundedCornerShape(8.dp))
                    .padding(8.dp),
            )
        }
    }
}

@Composable
private fun ZoomButton(label: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.size(44.dp), contentPadding = PaddingValues(0.dp)) {
        Text(label, fontSize = 22.sp)
    }
}