package com.natiopia.queue.customer.ui.components

import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

fun LocalDate.monthShort(): String = month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
