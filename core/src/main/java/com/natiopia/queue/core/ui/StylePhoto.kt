package com.natiopia.queue.core.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.natiopia.queue.core.ImageCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Shows a Base64 photo; a grey box while loading or when there is no photo. */
@Composable
fun StylePhoto(base64: String, modifier: Modifier = Modifier, contentDescription: String? = null) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, base64) {
        value = if (base64.isBlank()) null
        else withContext(Dispatchers.Default) { ImageCodec.base64ToBitmap(base64)?.asImageBitmap() }
    }
    val image = bitmap
    if (image != null) {
        Image(image, contentDescription, modifier, contentScale = ContentScale.Crop)
    } else {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant))
    }
}
