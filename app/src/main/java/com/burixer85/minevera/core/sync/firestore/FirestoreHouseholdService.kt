package com.burixer85.minevera.core.sync.firestore

import com.burixer85.minevera.core.sync.Household
import com.burixer85.minevera.core.sync.HouseholdService
import com.burixer85.minevera.core.sync.firestore.FirestoreRemoteFridge.Companion.CODES
import com.burixer85.minevera.core.sync.firestore.FirestoreRemoteFridge.Companion.HOUSEHOLDS
import com.burixer85.minevera.core.sync.newShareCode
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import dagger.Lazy
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import javax.inject.Inject

/**
 * Households in Firestore: `households/{id}` lists its members, `codes/{code}` points to it. Each phone signs in
 * anonymously, so nobody needs an account; the code is what lets someone in.
 */
class FirestoreHouseholdService @Inject constructor(
    private val firestore: Lazy<FirebaseFirestore>,
    private val auth: Lazy<FirebaseAuth>,
) : HouseholdService {

    private val db get() = firestore.get()

    override suspend fun create(): Household {
        val uid = signIn()
        repeat(CODE_ATTEMPTS) {
            val code = newShareCode()
            val household = db.collection(HOUSEHOLDS).document()
            val codeRef = db.collection(CODES).document(code)
            val created = online(
                db.runTransaction { transaction ->
                    if (transaction.get(codeRef).exists()) return@runTransaction false
                    transaction.set(
                        household,
                        mapOf("code" to code, "members" to listOf(uid), "createdAt" to FieldValue.serverTimestamp()),
                    )
                    transaction.set(codeRef, mapOf("household" to household.id))
                    true
                },
            )
            if (created) return Household(household.id, code)
        }
        throw IOException("No free code")
    }

    override suspend fun join(code: String): Household? {
        val uid = signIn()
        val codeDoc = online(db.collection(CODES).document(code).get(Source.SERVER))
        val householdId = codeDoc.getString("household") ?: return null
        online(db.collection(HOUSEHOLDS).document(householdId).update("members", FieldValue.arrayUnion(uid)))
        return Household(householdId, code)
    }

    override suspend fun leave(householdId: String) {
        val uid = signIn()
        online(db.collection(HOUSEHOLDS).document(householdId).update("members", FieldValue.arrayRemove(uid)))
    }

    private suspend fun signIn(): String {
        auth.get().currentUser?.let { return it.uid }
        return online(auth.get().signInAnonymously()).user?.uid ?: throw IOException("Not signed in")
    }

    /** These need the server: without a connection they fail instead of waiting forever. */
    private suspend fun <T> online(task: Task<T>): T =
        withTimeoutOrNull(TIMEOUT_MS) { task.await() } ?: throw IOException("No connection")

    private companion object {
        const val CODE_ATTEMPTS = 5
        const val TIMEOUT_MS = 15_000L
    }
}
