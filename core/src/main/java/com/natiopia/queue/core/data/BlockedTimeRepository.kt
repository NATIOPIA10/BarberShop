package com.natiopia.queue.core.data

import com.google.firebase.firestore.FirebaseFirestore
import com.natiopia.queue.core.model.BlockedTime
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Periods the barber is not available (lunch, prayer, days off). Customers cannot book inside them. */
class BlockedTimeRepository(private val db: FirebaseFirestore) {
    private val col get() = db.collection("blockedTimes")

    /** Blocks that have not ended yet, soonest first (one range filter on one field: no composite index). */
    fun observeUpcoming(): Flow<List<BlockedTime>> = callbackFlow {
        val now = System.currentTimeMillis()
        val reg = col.whereGreaterThan("endTime", now).addSnapshotListener { snap, err ->
            if (err != null) close(err)
            else trySend(snap?.toObjects(BlockedTime::class.java).orEmpty().sortedBy { it.startTime })
        }
        awaitClose { reg.remove() }
    }

    suspend fun add(startMillis: Long, endMillis: Long, reason: String) {
        col.add(BlockedTime(startTime = startMillis, endTime = endMillis, reason = reason)).await()
    }

    suspend fun delete(id: String) {
        col.document(id).delete().await()
    }
}
