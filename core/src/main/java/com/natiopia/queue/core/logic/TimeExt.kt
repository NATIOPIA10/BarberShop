package com.natiopia.queue.core.logic

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Bookings are stored as epoch millis; the shop and its customers share the device time zone. */
fun LocalDateTime.toEpochMillis(zone: ZoneId = ZoneId.systemDefault()): Long =
    atZone(zone).toInstant().toEpochMilli()

fun Long.toLocalDateTime(zone: ZoneId = ZoneId.systemDefault()): LocalDateTime =
    Instant.ofEpochMilli(this).atZone(zone).toLocalDateTime()
