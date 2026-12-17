package com.natiopia.queue.customer.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri

/** Opens the phone's maps/navigation app at the shop. Falls back to a browser link if no app handles geo:. */
fun openDirections(context: Context, shopName: String, lat: Double, lng: Double) {
    val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(shopName)})"))
    try {
        context.startActivity(geo)
    } catch (e: Exception) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng"))
            )
        }
    }
}
