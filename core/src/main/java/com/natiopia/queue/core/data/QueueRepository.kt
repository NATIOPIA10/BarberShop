package com.natiopia.queue.core.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.natiopia.queue.core.model.HairStyle
import com.natiopia.queue.core.model.QueueBoardEntry
import com.natiopia.queue.core.model.QueueEntry
import com.natiopia.queue.core.model.QueueStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Two collections:
 *  - queue:      private entry (name, phone, style). Barber and the owner can read it.
 *  - queueBoard: public entry with NO personal data (ticket, status, duration). Everyone signed in can read it,
 *                so a customer can compute their own position without seeing other people's details.
 * Both documents share the same id and are always written together.
 */
class QueueRepository(private val db: FirebaseFirestore) {
    private val queue get() = db.collection("queue")
    private val board get() = db.collection("queueBoard")

    private fun <T> Query.listen(map: (QuerySnapshot) -> T): Flow<T> = callbackFlow {
        val reg = addSnapshotListener { snap, err ->
            if (err != null) close(err) else if (snap != null) trySend(map(snap))
        }
        awaitClose { reg.remove() }
    }

    /** Public board for [date] (customers). */
    fun observeBoard(date: LocalDate): Flow<List<QueueBoardEntry>> =
        board.whereEqualTo("date", date.toString()).listen { it.toObjects(QueueBoardEntry::class.java) }

    /** Full entries for [date] (barber only). */
    fun observeEntries(date: LocalDate): Flow<List<QueueEntry>> =
        queue.whereEqualTo("date", date.toString()).listen { it.toObjects(QueueEntry::class.java) }

    /** Live list of all queue entries. */
    fun observeAll(): Flow<List<QueueEntry>> =
        queue.listen { it.toObjects(QueueEntry::class.java) }

    /** The customer's current waiting or in-service entry today, or null. */
    fun observeMyActive(uid: String): Flow<QueueEntry?> =
        queue.whereEqualTo("customerUid", uid)
            .whereEqualTo("date", LocalDate.now().toString())
            .listen { snap ->
                snap.toObjects(QueueEntry::class.java)
                    .filter { it.status == QueueStatus.WAITING.name || it.status == QueueStatus.IN_SERVICE.name }
                    .maxByOrNull { it.ticketNumber }
            }

    fun observeEntry(id: String): Flow<QueueEntry?> = callbackFlow {
        val reg = queue.document(id).addSnapshotListener { snap, err ->
            if (err != null) close(err) else trySend(snap?.toObject(QueueEntry::class.java))
        }
        awaitClose { reg.remove() }
    }

    /**
     * Takes the next ticket number of the day and creates the queue and queueBoard documents,
     * all in one transaction. Customers pass ownerUid = customerUid = their uid.
     * The barber adds a walk-in with ownerUid = his uid and customerUid = "walk-in".
     */
    suspend fun join(
        ownerUid: String,
        customerUid: String,
        style: HairStyle,
        name: String,
        phone: String,
    ): String {
        val today = LocalDate.now()
        val counterRef = db.collection("counters").document(today.format(DateTimeFormatter.BASIC_ISO_DATE))
        val entryRef = queue.document()
        val boardRef = board.document(entryRef.id)
        val now = System.currentTimeMillis()

        db.runTransaction { tx ->
            val snap = tx.get(counterRef)
            val next = if (snap.exists()) (snap.getLong("last") ?: 0L) + 1L else 1L
            if (snap.exists()) tx.update(counterRef, "last", next) else tx.set(counterRef, mapOf("last" to 1L))
            tx.set(
                entryRef,
                QueueEntry(
                    date = today.toString(),
                    ticketNumber = next,
                    styleId = style.id,
                    styleName = style.name,
                    price = style.price,
                    durationMin = style.durationMin,
                    customerUid = customerUid,
                    customerName = name,
                    customerPhone = phone,
                    status = QueueStatus.WAITING.name,
                    joinedAt = now,
                ),
            )
            tx.set(
                boardRef,
                QueueBoardEntry(
                    date = today.toString(),
                    ticketNumber = next,
                    durationMin = style.durationMin,
                    ownerUid = ownerUid,
                    status = QueueStatus.WAITING.name,
                ),
            )
            null
        }.await()
        return entryRef.id
    }

    /** Updates both documents together. Customers may only set LEFT; the barber may set any status. */
    suspend fun setStatus(entry: QueueEntry, status: QueueStatus) {
        val batch = db.batch()
        batch.update(queue.document(entry.id), "status", status.name)
        val boardFields: Map<String, Any> =
            if (status == QueueStatus.IN_SERVICE)
                mapOf("status" to status.name, "startedAt" to System.currentTimeMillis())
            else mapOf("status" to status.name)
        batch.update(board.document(entry.id), boardFields)
        batch.commit().await()
    }
}
