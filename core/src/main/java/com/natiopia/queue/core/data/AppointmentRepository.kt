package com.natiopia.queue.core.data

import com.google.firebase.firestore.FirebaseFirestore
import com.natiopia.queue.core.logic.SlotGenerator
import com.natiopia.queue.core.logic.toLocalDateTime
import com.natiopia.queue.core.model.Appointment
import com.natiopia.queue.core.model.BookingStatus
import com.natiopia.queue.core.model.QueueStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.ZoneId

class AppointmentRepository(private val db: FirebaseFirestore) {
    private val col get() = db.collection("appointments")

    /** Live list of all appointments ordered by startTime. */
    fun observeAll(): Flow<List<Appointment>> = callbackFlow {
        val reg = col.orderBy("startTime").addSnapshotListener { snap, err ->
            if (err != null) close(err)
            else trySend(snap?.toObjects(Appointment::class.java).orEmpty())
        }
        awaitClose { reg.remove() }
    }

    /** Live list of appointments starting on [date], ordered by time (single-field range: no composite index). */
    fun observeDay(date: LocalDate): Flow<List<Appointment>> = callbackFlow {
        val zone = ZoneId.systemDefault()
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val reg = col
            .whereGreaterThanOrEqualTo("startTime", start)
            .whereLessThan("startTime", end)
            .orderBy("startTime")
            .addSnapshotListener { snap, err ->
                if (err != null) close(err)
                else trySend(snap?.toObjects(Appointment::class.java).orEmpty())
            }
        awaitClose { reg.remove() }
    }

    /** A customer's own bookings. Filtered by uid only, sorted by the app (no composite index). */
    fun observeForCustomer(uid: String): Flow<List<Appointment>> = callbackFlow {
        val reg = col.whereEqualTo("customerUid", uid).addSnapshotListener { snap, err ->
            if (err != null) close(err) else trySend(snap?.toObjects(Appointment::class.java).orEmpty())
        }
        awaitClose { reg.remove() }
    }

    fun observe(id: String): Flow<Appointment?> = callbackFlow {
        val reg = col.document(id).addSnapshotListener { snap, err ->
            if (err != null) close(err) else trySend(snap?.toObject(Appointment::class.java))
        }
        awaitClose { reg.remove() }
    }

    /**
     * Changes the status. Finishing, cancelling or no-show releases the slot documents in the same
     * batch, so the time becomes bookable again. [stepMin] is only a fallback for old bookings
     * that did not store their slot keys.
     */
    suspend fun setStatus(appointment: Appointment, status: BookingStatus, stepMin: Int = 15) {
        val batch = db.batch()
        batch.update(col.document(appointment.id), "status", status.name)
        if (status == BookingStatus.DONE || status == BookingStatus.CANCELLED || status == BookingStatus.NO_SHOW) {
            val keys = appointment.slotKeys.ifEmpty {
                SlotGenerator.slotKeysFor(appointment.startTime.toLocalDateTime(), appointment.durationMin, stepMin)
            }
            keys.forEach { batch.delete(db.collection("slots").document(it)) }
        }
        batch.commit().await()
    }

    /**
     * Bookings that are still active and overlap [startMillis, endMillis). Used to warn the barber
     * before he blocks a period that already has bookings. Services are at most 8 hours, so the
     * query looks 8 hours back for bookings that started earlier but run into the period.
     */
    suspend fun activeOverlapping(startMillis: Long, endMillis: Long): List<Appointment> {
        val margin = 8 * 60 * 60 * 1000L
        val active = setOf(BookingStatus.BOOKED.name, BookingStatus.ARRIVED.name, BookingStatus.IN_SERVICE.name)
        return col
            .whereGreaterThanOrEqualTo("startTime", startMillis - margin)
            .whereLessThan("startTime", endMillis)
            .get().await()
            .toObjects(Appointment::class.java)
            .filter { it.status in active && it.endTime > startMillis && it.startTime < endMillis }
    }

    /** How many times this phone number was marked no-show, in bookings and in the queue (barber use). */
    suspend fun noShowCount(phone: String): Int {
        if (phone.isBlank()) return 0
        val bookings = col
            .whereEqualTo("customerPhone", phone)
            .whereEqualTo("status", BookingStatus.NO_SHOW.name)
            .get().await().size()
        val queue = db.collection("queue")
            .whereEqualTo("customerPhone", phone)
            .whereEqualTo("status", QueueStatus.NO_SHOW.name)
            .get().await().size()
        return bookings + queue
    }
}
