package com.natiopia.queue.core.data

import com.google.firebase.firestore.FirebaseFirestore
import com.natiopia.queue.core.model.Barber
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Collection: barbers. The customer app reads it; only the owner writes it. */
class BarberRepository(private val db: FirebaseFirestore) {
    private val col get() = db.collection("barbers")

    /** All barbers in display order. Customers filter on `active` in memory (no composite index needed). */
    fun observeBarbers(): Flow<List<Barber>> = callbackFlow {
        val reg = col.orderBy("sortOrder").addSnapshotListener { snap, err ->
            if (err != null) close(err) else trySend(snap?.toObjects(Barber::class.java).orEmpty())
        }
        awaitClose { reg.remove() }
    }

    suspend fun getBarber(id: String): Barber? =
        col.document(id).get().await().toObject(Barber::class.java)

    /** Creates a new barber when [barber].id is blank, otherwise replaces that document. Returns the id. */
    suspend fun saveBarber(barber: Barber): String {
        val ref = if (barber.id.isBlank()) col.document() else col.document(barber.id)
        ref.set(barber).await()
        return ref.id
    }

    suspend fun setActive(id: String, active: Boolean) {
        col.document(id).update("active", active).await()
    }
}
