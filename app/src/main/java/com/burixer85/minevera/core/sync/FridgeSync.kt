package com.burixer85.minevera.core.sync

import androidx.room.withTransaction
import com.burixer85.minevera.core.data.local.AppDatabase
import com.burixer85.minevera.core.data.local.entity.FoodItemEntity
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Keeps this phone's fridge and the household's shared fridge the same. The phone's database stays what the app
 * shows: changes made here are handed over, and changes from the other phones are written into it, except over a
 * change made here that is still on its way (the last change wins).
 */
class FridgeSync @Inject constructor(private val db: AppDatabase, private val remote: RemoteFridge) {

    private val items = db.foodItemDao()
    private val deleted = db.deletedItemDao()

    /** Runs until cancelled. */
    suspend fun run(householdId: String) = coroutineScope {
        launch {
            items.observePending().collect { pending ->
                for (item in pending) {
                    remote.put(householdId, item.toRemote())
                    items.markSynced(item.syncId, item.version)
                }
            }
        }
        launch {
            deleted.observeAll().collect { gone ->
                for (item in gone) {
                    remote.remove(householdId, item.syncId)
                    deleted.delete(item.syncId)
                }
            }
        }
        remote.changes(householdId).collect { apply(it) }
    }

    private suspend fun apply(changes: List<RemoteChange>) = db.withTransaction {
        for (change in changes) {
            when (change) {
                is RemoteChange.Upsert -> {
                    val item = change.item
                    if (deleted.contains(item.syncId)) continue
                    val local = items.getBySyncId(item.syncId)
                    if (local?.pendingSync == true) continue
                    // A picture from this phone's gallery never travels, so the shared copy has none.
                    val picture = item.imageUrl ?: local?.imageUrl?.takeIf { it.startsWith(LOCAL_PICTURE) }
                    val entity = item.toEntity(id = local?.id ?: 0, imageUrl = picture, version = local?.version ?: 0)
                    if (local == null) items.insert(entity) else items.update(entity)
                }
                is RemoteChange.Removed -> {
                    val local = items.getBySyncId(change.syncId)
                    if (local != null && !local.pendingSync) items.deleteBySyncId(change.syncId)
                }
            }
        }
    }

    private fun FoodItemEntity.toRemote() = RemoteItem(
        syncId = syncId, barcode = barcode, name = name, brand = brand,
        imageUrl = imageUrl?.takeUnless { it.startsWith(LOCAL_PICTURE) }, packageSize = packageSize, emoji = emoji,
        expiryDate = expiryDate, dateSource = dateSource, location = location, quantity = quantity, addedAt = addedAt,
        openedAt = openedAt,
    )

    private fun RemoteItem.toEntity(id: Long, imageUrl: String?, version: Long) = FoodItemEntity(
        id = id, barcode = barcode, name = name, brand = brand, imageUrl = imageUrl, packageSize = packageSize,
        emoji = emoji, expiryDate = expiryDate, dateSource = dateSource, location = location, quantity = quantity,
        addedAt = addedAt, openedAt = openedAt, syncId = syncId, pendingSync = false, version = version,
    )

    private companion object {
        const val LOCAL_PICTURE = "file:"
    }
}
