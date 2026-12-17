package com.natiopia.queue.customer.data

import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.natiopia.queue.core.logic.SlotGenerator
import com.natiopia.queue.core.logic.TimeRange
import com.natiopia.queue.core.logic.toEpochMillis
import com.natiopia.queue.core.logic.toLocalDateTime
import com.natiopia.queue.core.model.Appointment
import com.natiopia.queue.core.model.BlockedTime
import com.natiopia.queue.core.model.BookingStatus
import com.natiopia.queue.core.model.HairStyle
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

class SlotTakenException : Exception("Time slot already taken")

@Singleton
class BookingRepository @Inject constructor(private val db: FirebaseFirestore) {

    /** Slot document ids already taken on [date] (ids look like yyyyMMdd_HHmm). */
    suspend fun occupiedKeys(date: LocalDate): Set<String> {
        val from = SlotGenerator.slotKey(date.atStartOfDay())
        val to = SlotGenerator.slotKey(date.plusDays(1).atStartOfDay())
        val snap = db.collection("slots")
            .whereGreaterThanOrEqualTo(FieldPath.documentId(), from)
            .whereLessThan(FieldPath.documentId(), to)
            .get().await()
        return snap.documents.map { it.id }.toSet()
    }

    /** Blocked periods touching [date]. Range-filters on one field only (no composite index needed). */
    suspend fun blockedTimes(date: LocalDate): List<TimeRange> {
        val zone = ZoneId.systemDefault()
        val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return db.collection("blockedTimes")
            .whereGreaterThan("endTime", dayStart)
            .get().await()
            .toObjects(BlockedTime::class.java)
            .filter { it.startTime < dayEnd }
            .map { TimeRange(it.startTime.toLocalDateTime(), it.endTime.toLocalDateTime()) }
    }

    /**
     * Books [start] atomically: in one transaction, fail if any needed slot document exists,
     * otherwise create the appointment plus one slot document per time step.
     * Slot document ids are unique, so two customers can never get the same time.
     */
    suspend fun book(
        uid: String,
        style: HairStyle,
        start: LocalDateTime,
        stepMin: Int,
        customerName: String,
        customerPhone: String,
    ): String {
        val end = start.plusMinutes(style.durationMin.toLong())
        val keys = SlotGenerator.slotKeysFor(start, style.durationMin, stepMin)
        val apptRef = db.collection("appointments").document()
        val appointment = Appointment(
            styleId = style.id,
            styleName = style.name,
            price = style.price,
            durationMin = style.durationMin,
            customerUid = uid,
            customerName = customerName,
            customerPhone = customerPhone,
            startTime = start.toEpochMillis(),
            endTime = end.toEpochMillis(),
            status = BookingStatus.BOOKED.name,
            slotKeys = keys,
        )
        try {
            db.runTransaction { tx ->
                val refs = keys.map { db.collection("slots").document(it) }
                val snaps = refs.map { tx.get(it) }            // all reads first
                if (snaps.any { it.exists() }) {
                    throw FirebaseFirestoreException("Slot taken", FirebaseFirestoreException.Code.ALREADY_EXISTS)
                }
                tx.set(apptRef, appointment)
                refs.forEach { tx.set(it, mapOf("appointmentId" to apptRef.id, "ownerUid" to uid)) }
                null
            }.await()
        } catch (e: Exception) {
            val code = (e as? FirebaseFirestoreException)?.code
                ?: (e.cause as? FirebaseFirestoreException)?.code
            if (code == FirebaseFirestoreException.Code.ALREADY_EXISTS) throw SlotTakenException()
            throw e
        }
        return apptRef.id
    }

    suspend fun getAppointment(id: String): Appointment? =
        db.collection("appointments").document(id).get().await().toObject(Appointment::class.java)
}
