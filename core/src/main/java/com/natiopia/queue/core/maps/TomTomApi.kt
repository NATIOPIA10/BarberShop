package com.natiopia.queue.core.maps

import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class Place(val label: String, val lat: Double, val lng: Double)

/** Rough bounding box of Ethiopia, used to ignore positions that are clearly somewhere else. */
fun isInEthiopia(lat: Double, lng: Double): Boolean = lat in 3.3..15.0 && lng in 32.9..48.1

/**
 * Small client for the TomTom Search REST API (address search and reverse geocoding).
 * [countrySet] limits searches to one country (default "ET" = Ethiopia), so results from other countries
 * never appear. Set [worldwideFallback] to true to repeat the search worldwide when nothing is found there,
 * or pass countrySet = null to always search worldwide.
 */
class TomTomApi(
    private val apiKey: String,
    private val countrySet: String? = "ET",
    private val worldwideFallback: Boolean = false,
) {

    /** The address text for a map position, or null when TomTom has none or the request failed. */
    suspend fun reverseGeocode(lat: Double, lng: Double): String? = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.tomtom.com/search/2/reverseGeocode/$lat,$lng.json?key=$apiKey"
            JSONObject(httpGet(url))
                .optJSONArray("addresses")
                ?.optJSONObject(0)
                ?.optJSONObject("address")
                ?.optString("freeformAddress")
                ?.takeIf { it.isNotBlank() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    /** Up to 5 places for [query]. Returns null when the request failed, an empty list when nothing matched. */
    suspend fun search(query: String, nearLat: Double?, nearLng: Double?): List<Place>? {
        if (countrySet != null) {
            val local = request(query, nearLat, nearLng, countrySet) ?: return null
            if (local.isNotEmpty() || !worldwideFallback) return local
        }
        return request(query, nearLat, nearLng, null)
    }

    private suspend fun request(
        query: String,
        nearLat: Double?,
        nearLng: Double?,
        country: String?,
    ): List<Place>? = withContext(Dispatchers.IO) {
        try {
            // Only bias towards the current pin when it is somewhere sensible for this app,
            // otherwise a pin left in another country (for example an emulator's fake GPS) pulls results there.
            val useNear = nearLat != null && nearLng != null &&
                (countrySet == null || isInEthiopia(nearLat, nearLng))
            val near = if (useNear) "&lat=$nearLat&lon=$nearLng" else ""
            val countryPart = if (country != null) "&countrySet=$country" else ""
            val url = "https://api.tomtom.com/search/2/search/${Uri.encode(query)}.json" +
                "?key=$apiKey&limit=5$near$countryPart"

            val results = JSONObject(httpGet(url)).optJSONArray("results") ?: return@withContext emptyList()
            val places = mutableListOf<Place>()
            for (i in 0 until results.length()) {
                val r = results.getJSONObject(i)
                val pos = r.optJSONObject("position") ?: continue
                val address = r.optJSONObject("address")?.optString("freeformAddress").orEmpty()
                val poi = r.optJSONObject("poi")?.optString("name").orEmpty()
                val label = if (poi.isNotBlank() && address.isNotBlank()) "$poi, $address" else poi.ifBlank { address }
                if (label.isNotBlank()) places += Place(label, pos.getDouble("lat"), pos.getDouble("lon"))
            }
            places
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private fun httpGet(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.requestMethod = "GET"
            if (connection.responseCode != 200) throw IOException("HTTP " + connection.responseCode)
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}