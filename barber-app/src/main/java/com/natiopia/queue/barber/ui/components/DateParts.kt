package com.natiopia.queue.barber.ui.components

import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

fun LocalDate.weekdayShort(): String = dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())

fun LocalDate.monthShort(): String = month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
