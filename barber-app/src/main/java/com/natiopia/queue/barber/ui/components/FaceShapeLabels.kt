package com.natiopia.queue.barber.ui.components

import com.natiopia.queue.barber.R
import com.natiopia.queue.core.model.FaceShape

fun FaceShape.labelRes(): Int = when (this) {
    FaceShape.OVAL -> R.string.face_oval
    FaceShape.ROUND -> R.string.face_round
    FaceShape.SQUARE -> R.string.face_square
    FaceShape.OBLONG -> R.string.face_oblong
    FaceShape.HEART -> R.string.face_heart
}
