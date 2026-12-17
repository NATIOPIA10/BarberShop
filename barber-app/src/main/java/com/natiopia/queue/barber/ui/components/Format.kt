package com.natiopia.queue.barber.ui.components

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.ROOT)

fun LocalDateTime.timeText(): String = format(timeFmt)

fun LocalTime.timeText(): String = format(timeFmt)

fun LocalDate.longText(): String =
    dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()) + ", " + dayOfMonth + " " +
        month.getDisplayName(TextStyle.SHORT, Locale.getDefault()) + " " + year

/** "Wed 25 Nov" */
fun LocalDate.shortText(): String =
    dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()) + " " + dayOfMonth + " " +
        month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
