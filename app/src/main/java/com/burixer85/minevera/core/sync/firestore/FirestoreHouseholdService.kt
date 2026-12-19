package com.burixer85.minevera.core.sync.firestore

import com.burixer85.minevera.core.sync.Household
import com.burixer85.minevera.core.sync.HouseholdService
import com.burixer85.minevera.core.sync.firestore.FirestoreRemoteFridge.Companion.CODES
import com.burixer85.minevera.core.sync.firestore.FirestoreRemoteFridge.Companion.HOUSEHOLDS
import com.burixer85.minevera.core.sync.newShareCode
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import dagger.Lazy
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
            val created = db.runTransaction { transaction ->
                if (transaction.get(codeRef).exists()) return@runTransaction false
                transaction.set(
                    household,
                    mapOf("code" to code, "members" to listOf(uid), "createdAt" to FieldValue.serverTimestamp()),
                )
                transaction.set(codeRef, mapOf("household" to household.id))
                true
            }.awaitOnline()
            if (created) return Household(household.id, code)
        }
        throw IOException("No free code")
    }

    override suspend fun join(code: String): Household? {
        val uid = signIn()
        val codeDoc = db.collection(CODES).document(code).get(Source.SERVER).awaitOnline()
        val householdId = codeDoc.getString("household") ?: return null
        db.collection(HOUSEHOLDS).document(householdId).update("members", FieldValue.arrayUnion(uid)).awaitOnline()
        return Household(householdId, code)
    }

    override suspend fun leave(householdId: String) {
        val uid = signIn()
        db.collection(HOUSEHOLDS).document(householdId).update("members", FieldValue.arrayRemove(uid)).awaitOnline()
    }

    private suspend fun signIn(): String {
        auth.get().currentUser?.let { return it.uid }
        return auth.get().signInAnonymously().awaitOnline().user?.uid ?: throw IOException("Not signed in")
    }

    private companion object {
        const val CODE_ATTEMPTS = 5
    }
}
