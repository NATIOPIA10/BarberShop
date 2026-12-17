package com.natiopia.queue.core.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** 2026-11-24 -> 20261124. The same number is computed in the Firestore rules. */
fun LocalDate.toDayNumber(): Long = year * 10000L + monthValue * 100L + dayOfMonth

fun Shop.isClosedOn(date: LocalDate): Boolean = closedDay != 0L && closedDay == date.toDayNumber()

/** True when the shop is inside today's opening hours right now (not closed today, not on break). */
fun Shop.isOpenNow(now: LocalDateTime): Boolean {
    if (isClosedOn(now.toLocalDate())) return false
    val day = hours[now.dayOfWeek.name] ?: return false
    if (!day.open) return false
    val t = now.toLocalTime()
    if (t < LocalTime.parse(day.openTime) || !t.isBefore(LocalTime.parse(day.closeTime))) return false
    val bs = day.breakStart
    val be = day.breakEnd
    if (bs != null && be != null && !t.isBefore(LocalTime.parse(bs)) && t.isBefore(LocalTime.parse(be))) return false
    return true
}

/** True once the barber has chosen the shop's position on the map. */
fun Shop.hasLocation(): Boolean = lat != 0.0 || lng != 0.0
