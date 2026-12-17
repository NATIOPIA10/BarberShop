package com.natiopia.queue.customer.ui.components

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.ROOT)

fun LocalDateTime.timeText(): String = format(timeFmt)

fun LocalDate.shortDay(): String = dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())

fun LocalDate.longText(): String =
    dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()) + " " + dayOfMonth + " " +
        month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
