package com.burixer85.minevera.core.sync

import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.StorageLocation
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

/** A fridge item as the shared fridge keeps it: the same on every phone, found by [syncId]. */
data class RemoteItem(
    val syncId: String,
    val barcode: String?,
    val name: String,
    val brand: String?,
    val imageUrl: String?,
    val packageSize: String?,
    val emoji: String,
    val expiryDate: LocalDate,
    val dateSource: DateSource,
    val location: StorageLocation,
    val quantity: Int,
    val addedAt: Instant,
    val openedAt: LocalDate? = null,
    /** A small copy of a picture taken on a phone, see [SharedPhotos], and the name that picture has there. */
    val photo: String? = null,
    val photoId: String? = null,
)

sealed interface RemoteChange {
    data class Upsert(val item: RemoteItem) : RemoteChange
    data class Removed(val syncId: String) : RemoteChange
}

/** The fridge shared by a household, wherever it is kept. */
interface RemoteFridge {
    /** Everything in the shared fridge first, then each change as it happens, from any phone. */
    fun changes(householdId: String): Flow<List<RemoteChange>>

    /** Returns once the change is safe on this phone; it reaches the other phones when there is a connection. */
    suspend fun put(householdId: String, item: RemoteItem)
    suspend fun remove(householdId: String, syncId: String)
}
