package com.natiopia.queue.barber.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

class NotBarberException : Exception("Signed-in account is not the barber")

@Singleton
class AuthRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
) {
    val isSignedIn: Boolean get() = auth.currentUser != null

    /**
     * Role check without Cloud Functions: config/barber can only be read by the barber
     * (see firestore.rules). A permission-denied answer means "not the barber".
     * Other errors (e.g. offline) are thrown to the caller.
     */
    suspend fun isBarber(): Boolean = try {
        db.collection("config").document("barber").get().await()
        true
    } catch (e: FirebaseFirestoreException) {
        if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) false else throw e
    }

    suspend fun signIn(email: String, password: String): Result<Unit> = runCatching {
        auth.signInWithEmailAndPassword(email.trim(), password).await()
        if (!isBarber()) {
            auth.signOut()
            throw NotBarberException()
        }
    }

    fun signOut() = auth.signOut()
}
