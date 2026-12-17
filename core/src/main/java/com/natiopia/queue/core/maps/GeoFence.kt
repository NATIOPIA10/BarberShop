package com.natiopia.queue.core.maps

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The area where a shop location is allowed: a circle around the centre of Dilla city.
 * The numbers are approximate. To change the area, edit CENTER_LAT, CENTER_LNG and RADIUS_M below.
 */
object GeoFence {
    const val CENTER_LAT = 6.4100
    const val CENTER_LNG = 38.3100
    const val RADIUS_M = 7_000.0

    /** Straight-line distance between two positions, in metres. */
    fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        return 2 * r * asin(sqrt(a))
    }

    fun distanceFromCenterM(lat: Double, lng: Double): Double =
        distanceMeters(CENTER_LAT, CENTER_LNG, lat, lng)

    fun contains(lat: Double, lng: Double): Boolean = distanceFromCenterM(lat, lng) <= RADIUS_M
}
