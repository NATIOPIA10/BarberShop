package com.natiopia.queue.core.logic

import com.natiopia.queue.core.model.WorkingDay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class TimeRange(val start: LocalDateTime, val end: LocalDateTime)

/**
 * Pure Kotlin, no Android or Firebase. Unit-testable.
 * A booking occupies one "slot document" per time step; the slot id is slotKey(start).
 */
object SlotGenerator {
    private val keyFormat = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")

    fun slotKey(start: LocalDateTime): String = start.format(keyFormat)

    /** All slot keys a booking would occupy (service duration rounded up to whole steps). */
    fun slotKeysFor(start: LocalDateTime, durationMin: Int, stepMin: Int): List<String> {
        val steps = (durationMin + stepMin - 1) / stepMin
        return (0 until steps).map { slotKey(start.plusMinutes((it * stepMin).toLong())) }
    }

    private fun overlaps(aS: LocalDateTime, aE: LocalDateTime, bS: LocalDateTime, bE: LocalDateTime) =
        aS < bE && bS < aE

    /** Free start times for [date], given what is already occupied or blocked. */
    fun freeStartTimes(
        date: LocalDate,
        day: WorkingDay,
        stepMin: Int,
        durationMin: Int,
        occupiedKeys: Set<String>,
        blocked: List<TimeRange>,
        now: LocalDateTime,
    ): List<LocalDateTime> {
        if (!day.open || stepMin <= 0 || durationMin <= 0) return emptyList()
        val closeDt = LocalDateTime.of(date, LocalTime.parse(day.closeTime))
        val breakRange = if (day.breakStart != null && day.breakEnd != null)
            TimeRange(
                LocalDateTime.of(date, LocalTime.parse(day.breakStart)),
                LocalDateTime.of(date, LocalTime.parse(day.breakEnd)),
            ) else null

        val result = mutableListOf<LocalDateTime>()
        var t = LocalDateTime.of(date, LocalTime.parse(day.openTime))
        while (!t.plusMinutes(durationMin.toLong()).isAfter(closeDt)) {
            val end = t.plusMinutes(durationMin.toLong())
            val inBreak = breakRange != null && overlaps(t, end, breakRange.start, breakRange.end)
            val taken = slotKeysFor(t, durationMin, stepMin).any { it in occupiedKeys }
            val isBlocked = blocked.any { overlaps(t, end, it.start, it.end) }
            if (t.isAfter(now) && !inBreak && !taken && !isBlocked) result += t
            t = t.plusMinutes(stepMin.toLong())
        }
        return result
    }
}
