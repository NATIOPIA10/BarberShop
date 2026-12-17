package com.natiopia.queue.core.model

import com.google.firebase.firestore.DocumentId

// Firestore needs a no-arg constructor, so every field has a default value.
// Times are stored as epoch millis (Long); enums are stored as their name (String).

enum class FaceShape { OVAL, ROUND, SQUARE, OBLONG, HEART }
enum class BookingStatus { BOOKED, ARRIVED, IN_SERVICE, DONE, CANCELLED, NO_SHOW }
enum class QueueStatus { WAITING, IN_SERVICE, DONE, LEFT, NO_SHOW }

data class WorkingDay(
    val open: Boolean = false,
    val openTime: String = "09:00",   // "HH:mm"
    val closeTime: String = "18:00",
    val breakStart: String? = null,
    val breakEnd: String? = null,
)

/** Document: shop/main (public read, barber write). */
data class Shop(
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val lat: Double = 0.0,           // shop map location (0, 0 = not set yet)
    val lng: Double = 0.0,
    val slotStepMin: Int = 15,
    val bookingWindowDays: Int = 7,
    val cancelCutoffMin: Int = 60,
    val closedDay: Long = 0,        // yyyymmdd of a day the shop is closed (0 = none); set by the barber
    val queuePaused: Boolean = false,
    val hours: Map<String, WorkingDay> = emptyMap(), // keys: MONDAY..SUNDAY
)

/** Collection: styles. Photo is a small compressed JPEG as Base64 (no Firebase Storage). */
data class HairStyle(
    @DocumentId val id: String = "",
    val name: String = "",
    val price: Int = 0,
    val durationMin: Int = 30,
    val photoBase64: String = "",
    val faceShapes: List<String> = emptyList(), // FaceShape names, used by the AI in phase 2
    val active: Boolean = true,
)

/** Collection: appointments. */
data class Appointment(
    @DocumentId val id: String = "",
    val styleId: String = "",
    val styleName: String = "",   // copied at booking time
    val price: Int = 0,           // copied at booking time
    val durationMin: Int = 30,
    val customerUid: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val startTime: Long = 0,
    val endTime: Long = 0,
    val status: String = BookingStatus.BOOKED.name,
    val slotKeys: List<String> = emptyList(), // slot document ids held by this booking
)

/** Collection: queue (private: barber + owner only). */
data class QueueEntry(
    @DocumentId val id: String = "",
    val date: String = "",        // "yyyy-MM-dd"
    val ticketNumber: Long = 0,
    val styleId: String = "",
    val styleName: String = "",
    val price: Int = 0,
    val durationMin: Int = 30,
    val customerUid: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val status: String = QueueStatus.WAITING.name,
    val joinedAt: Long = 0,
)

/** Collection: queueBoard (public to signed-in users, NO personal data). Used to compute position. */
data class QueueBoardEntry(
    @DocumentId val id: String = "",          // same id as the matching QueueEntry
    val date: String = "",
    val ticketNumber: Long = 0,
    val durationMin: Int = 30,
    val ownerUid: String = "",
    val status: String = QueueStatus.WAITING.name,
    val startedAt: Long = 0,      // when service started (epoch millis), for the wait estimate
)

/** Collection: blockedTimes. */
data class BlockedTime(
    @DocumentId val id: String = "",
    val startTime: Long = 0,
    val endTime: Long = 0,
    val reason: String = "",
)
