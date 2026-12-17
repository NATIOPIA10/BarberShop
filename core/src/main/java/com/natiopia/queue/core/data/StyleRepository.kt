package com.natiopia.queue.core.data

import com.google.firebase.firestore.FirebaseFirestore
import com.natiopia.queue.core.model.HairStyle
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/** Collection: styles. Customers filter on `active` in memory (avoids a composite index). */
class StyleRepository(private val db: FirebaseFirestore) {
    private val col get() = db.collection("styles")

    fun observeStyles(): Flow<List<HairStyle>> = callbackFlow {
        val reg = col.orderBy("name").addSnapshotListener { snap, err ->
            if (err != null) close(err) else trySend(snap?.toObjects(HairStyle::class.java).orEmpty())
        }
        awaitClose { reg.remove() }
    }

    suspend fun getStyle(id: String): HairStyle? =
        col.document(id).get().await().toObject(HairStyle::class.java)

    /** Creates a new style when [style].id is blank, otherwise replaces that document. */
    suspend fun saveStyle(style: HairStyle) {
        val ref = if (style.id.isBlank()) col.document() else col.document(style.id)
        ref.set(style).await()
    }

    suspend fun setActive(id: String, active: Boolean) {
        col.document(id).update("active", active).await()
    }

    /** Existing bookings keep their own copy of the style name, price and duration. */
    suspend fun deleteStyle(id: String) {
        col.document(id).delete().await()
    }
}
