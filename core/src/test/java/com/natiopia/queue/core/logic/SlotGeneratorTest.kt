package com.natiopia.queue.core.logic

import com.natiopia.queue.core.model.WorkingDay
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class SlotGeneratorTest {
    private val date = LocalDate.of(2030, 1, 7)
    private val day = WorkingDay(open = true, openTime = "09:00", closeTime = "11:00")
    private val before = LocalDateTime.of(2030, 1, 1, 0, 0)

    @Test fun allSlotsFreeWhenNothingTaken() {
        val r = SlotGenerator.freeStartTimes(date, day, 30, 30, emptySet(), emptyList(), before)
        assertEquals(4, r.size)
    }

    @Test fun longServiceBlockedByOccupiedStep() {
        val occupied = setOf(SlotGenerator.slotKey(LocalDateTime.of(date, LocalTime.of(9, 30))))
        val r = SlotGenerator.freeStartTimes(date, day, 30, 60, occupied, emptyList(), before)
        assertEquals(listOf(LocalTime.of(10, 0)), r.map { it.toLocalTime() })
    }

    @Test fun closedDayHasNoSlots() {
        val r = SlotGenerator.freeStartTimes(date, WorkingDay(open = false), 30, 30, emptySet(), emptyList(), before)
        assertEquals(0, r.size)
    }
}
