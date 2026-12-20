package com.burixer85.minevera.core.sync.firestore

import android.util.Log
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.sync.RemoteChange
import com.burixer85.minevera.core.sync.RemoteFridge
import com.burixer85.minevera.core.sync.RemoteItem
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import dagger.Lazy
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

/** `households/{id}/items/{syncId}` in Firestore, which keeps its own copy on the phone for when it is offline. */
class FirestoreRemoteFridge @Inject constructor(private val firestore: Lazy<FirebaseFirestore>) : RemoteFridge {

    private fun items(householdId: String) =
        firestore.get().collection(HOUSEHOLDS).document(householdId).collection(ITEMS)

    override fun changes(householdId: String): Flow<List<RemoteChange>> = callbackFlow {
        val registration = items(householdId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val changes = snapshot?.documentChanges.orEmpty().mapNotNull { change ->
                when (change.type) {
                    DocumentChange.Type.REMOVED -> RemoteChange.Removed(change.document.id)
                    else -> change.document.toRemoteItem()?.let(RemoteChange::Upsert)
                }
            }
            if (changes.isNotEmpty()) trySend(changes)
        }
        awaitClose { registration.remove() }
    }

    // Not awaited: Firestore keeps the write on the phone and sends it when there is a connection.
    override suspend fun put(householdId: String, item: RemoteItem) {
        items(householdId).document(item.syncId).set(item.toMap())
            .addOnFailureListener { Log.w(TAG, "Could not share ${item.syncId}", it) }
    }

    override suspend fun remove(householdId: String, syncId: String) {
        items(householdId).document(syncId).delete()
            .addOnFailureListener { Log.w(TAG, "Could not remove $syncId", it) }
    }

    private fun RemoteItem.toMap() = mapOf(
        "barcode" to barcode, "name" to name, "brand" to brand, "imageUrl" to imageUrl,
        "packageSize" to packageSize, "emoji" to emoji, "expiryDate" to expiryDate.toString(),
        "dateSource" to dateSource.name, "location" to location.name, "quantity" to quantity,
        "addedAt" to addedAt.toEpochMilli(), "openedAt" to openedAt?.toString(), "photo" to photo, "photoId" to photoId,
    )

    /** Null for a document this version of the app cannot read, rather than a crash. */
    private fun DocumentSnapshot.toRemoteItem(): RemoteItem? = runCatching {
        RemoteItem(
            syncId = id,
            barcode = getString("barcode"),
            name = getString("name")!!,
            brand = getString("brand"),
            imageUrl = getString("imageUrl"),
            packageSize = getString("packageSize"),
            emoji = getString("emoji")!!,
            expiryDate = LocalDate.parse(getString("expiryDate")),
            dateSource = DateSource.valueOf(getString("dateSource")!!),
            location = StorageLocation.valueOf(getString("location")!!),
            quantity = getLong("quantity")!!.toInt(),
            addedAt = Instant.ofEpochMilli(getLong("addedAt")!!),
            openedAt = getString("openedAt")?.let(LocalDate::parse),
            photo = getString("photo"),
            photoId = getString("photoId"),
        )
    }.getOrNull()

    internal companion object {
        const val HOUSEHOLDS = "households"
        const val ITEMS = "items"
        const val CODES = "codes"
        const val TAG = "SharedFridge"
    }
}
