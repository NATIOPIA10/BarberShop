package com.natiopia.queue.core.logic

object QueueEstimator {
    /** Position of [myTicket] among tickets still waiting (1 = next). */
    fun position(myTicket: Long, waitingTickets: List<Long>): Int =
        waitingTickets.count { it < myTicket } + 1

    /** Estimated wait = time left on the current customer + durations of everyone ahead. */
    fun waitMinutes(durationsAhead: List<Int>, currentRemainingMin: Int = 0): Int =
        currentRemainingMin + durationsAhead.sum()

    /** Minutes left for the customer being served now (never negative). */
    fun remainingMin(durationMin: Int, startedAtMillis: Long, nowMillis: Long): Int {
        if (startedAtMillis <= 0L) return durationMin
        val elapsed = ((nowMillis - startedAtMillis) / 60_000L).toInt()
        return (durationMin - elapsed).coerceAtLeast(0)
    }
}
