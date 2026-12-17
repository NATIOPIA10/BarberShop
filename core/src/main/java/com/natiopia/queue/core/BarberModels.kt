package com.natiopia.queue.core.model

import com.google.firebase.firestore.DocumentId

/**
 * One person who cuts hair. Document: barbers/{id}.
 * Anyone can read it: the customer app shows the name and photo when a customer chooses a barber.
 */
data class Barber(
    @DocumentId val id: String = "",
    val name: String = "",
    val phone: String = "",
    val photoBase64: String = "",                     // small compressed photo, like hairstyle photos
    val active: Boolean = true,
    val sortOrder: Int = 0,
    val hours: Map<String, WorkingDay> = emptyMap(),  // empty = same hours as the shop
)

object StaffRole {
    const val OWNER = "owner"
    const val BARBER = "barber"
}

/**
 * Who a signed-in account is. Document: staff/{uid}.
 * Customers have no staff record. The owner creates a barber's record when he creates the barber's login.
 */
data class StaffMember(
    val role: String = StaffRole.BARBER,
    val barberId: String = "",        // which barbers/{id} record this login belongs to
    val name: String = "",
    val email: String = "",
)
