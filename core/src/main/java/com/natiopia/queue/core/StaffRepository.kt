package com.natiopia.queue.core.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.natiopia.queue.core.model.StaffMember
import kotlinx.coroutines.tasks.await

/** Collection: staff. Each signed-in account can read only its own record; only the owner can write. */
class StaffRepository(private val db: FirebaseFirestore) {
    private val col get() = db.collection("staff")

    /** The role of the signed-in account, or null when it has no staff record (a customer). */
    suspend fun staffOf(uid: String): StaffMember? = try {
        col.document(uid).get().await().toObject(StaffMember::class.java)
    } catch (e: FirebaseFirestoreException) {
        if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) null else throw e
    }

    suspend fun saveStaff(uid: String, member: StaffMember) {
        col.document(uid).set(member).await()
    }
}
