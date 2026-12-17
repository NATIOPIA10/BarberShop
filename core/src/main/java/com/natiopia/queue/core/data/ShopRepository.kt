package com.natiopia.queue.core.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.natiopia.queue.core.model.Shop
import com.natiopia.queue.core.model.toDayNumber
import com.natiopia.queue.core.model.WorkingDay
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.LocalDate

/** Reads and writes the single document shop/main. */
class ShopRepository(private val db: FirebaseFirestore) {
    private val doc get() = db.collection("shop").document("main")

    fun observeShop(): Flow<Shop?> = callbackFlow {
        val reg = doc.addSnapshotListener { snap, err ->
            if (err != null) close(err) else trySend(snap?.toObject(Shop::class.java))
        }
        awaitClose { reg.remove() }
    }

    /** Name and phone only. The address is set together with the map location (saveLocation). */
    suspend fun saveProfile(name: String, phone: String) {
        doc.set(mapOf("name" to name, "phone" to phone), SetOptions.merge()).await()
    }

    /** The shop address text and its map position are always saved together. */
    suspend fun saveLocation(address: String, lat: Double, lng: Double) {
        doc.set(mapOf("address" to address, "lat" to lat, "lng" to lng), SetOptions.merge()).await()
    }

    /** [hours] keys are DayOfWeek names: MONDAY..SUNDAY. */
    suspend fun saveHours(hours: Map<String, WorkingDay>, slotStepMin: Int) {
        doc.set(
            mapOf("hours" to hours, "slotStepMin" to slotStepMin),
            SetOptions.merge(),
        ).await()
    }

    /** "Closed today": customers cannot book today. It reopens by itself tomorrow (the date no longer matches). */
    suspend fun setClosedToday(closed: Boolean) {
        val day = if (closed) LocalDate.now().toDayNumber() else 0L
        doc.set(mapOf("closedDay" to day), SetOptions.merge()).await()
    }

    /** paused = true: customers cannot join the queue (booking ahead still works). */
    suspend fun setQueuePaused(paused: Boolean) {
        doc.set(mapOf("queuePaused" to paused), SetOptions.merge()).await()
    }
}
