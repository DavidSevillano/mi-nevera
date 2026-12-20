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
class FridgeSync @Inject constructor(
    private val db: AppDatabase,
    private val remote: RemoteFridge,
    private val photos: SharedPhotos,
) {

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
                    val picture = pictureFor(item, local?.imageUrl?.takeIf { it.startsWith(LOCAL_PICTURE) })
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

    /**
     * A picture from the internet is shared as it is. One taken on a phone travels as a small copy, which the other
     * phones keep as a file of their own; the phone that took it keeps its whole picture. Items shared by an older
     * version come with no picture at all, so the one this phone has stays.
     */
    private suspend fun pictureFor(item: RemoteItem, localFile: String?): String? = when {
        item.imageUrl != null -> item.imageUrl
        item.photo != null && item.photoId != null ->
            localFile?.takeIf { photoId(it) == item.photoId } ?: photos.keep(item.photoId, item.photo) ?: localFile
        else -> localFile
    }

    private suspend fun FoodItemEntity.toRemote(): RemoteItem {
        val localFile = imageUrl?.takeIf { it.startsWith(LOCAL_PICTURE) }
        return RemoteItem(
            syncId = syncId, barcode = barcode, name = name, brand = brand,
            imageUrl = imageUrl.takeIf { localFile == null }, packageSize = packageSize, emoji = emoji,
            expiryDate = expiryDate, dateSource = dateSource, location = location, quantity = quantity, addedAt = addedAt,
            openedAt = openedAt, photo = localFile?.let { photos.shrink(it) }, photoId = localFile?.let(::photoId),
        )
    }

    /** The same picture has the same id on every phone: its file name where it was taken. */
    private fun photoId(address: String) = address.substringAfterLast('/').removeSuffix(".jpg").removePrefix(SHARED_PREFIX)

    private fun RemoteItem.toEntity(id: Long, imageUrl: String?, version: Long) = FoodItemEntity(
        id = id, barcode = barcode, name = name, brand = brand, imageUrl = imageUrl, packageSize = packageSize,
        emoji = emoji, expiryDate = expiryDate, dateSource = dateSource, location = location, quantity = quantity,
        addedAt = addedAt, openedAt = openedAt, syncId = syncId, pendingSync = false, version = version,
    )

    private companion object {
        const val LOCAL_PICTURE = "file:"
        const val SHARED_PREFIX = "shared-"
    }
}
