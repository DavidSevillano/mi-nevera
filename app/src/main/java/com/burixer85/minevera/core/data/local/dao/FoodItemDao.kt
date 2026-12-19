package com.burixer85.minevera.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.burixer85.minevera.core.data.local.entity.FoodItemEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface FoodItemDao {
    @Query("SELECT * FROM food_items ORDER BY expiryDate, name")
    fun observeAll(): Flow<List<FoodItemEntity>>

    @Query("SELECT * FROM food_items WHERE id = :id")
    fun observe(id: Long): Flow<FoodItemEntity?>

    @Query("SELECT * FROM food_items WHERE id = :id")
    suspend fun get(id: Long): FoodItemEntity?

    @Query("SELECT * FROM food_items WHERE barcode = :barcode AND expiryDate = :expiryDate AND openedAt IS NULL LIMIT 1")
    suspend fun findByBarcode(barcode: String, expiryDate: LocalDate): FoodItemEntity?

    @Query(
        "SELECT * FROM food_items WHERE barcode IS NULL AND name = :name COLLATE NOCASE " +
            "AND expiryDate = :expiryDate AND openedAt IS NULL LIMIT 1"
    )
    suspend fun findByName(name: String, expiryDate: LocalDate): FoodItemEntity?

    @Insert
    suspend fun insert(item: FoodItemEntity): Long

    @Update
    suspend fun update(item: FoodItemEntity)

    @Query("DELETE FROM food_items WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM food_items WHERE pendingSync = 1")
    fun observePending(): Flow<List<FoodItemEntity>>

    @Query("SELECT * FROM food_items WHERE syncId = :syncId")
    suspend fun getBySyncId(syncId: String): FoodItemEntity?

    /** Only if nothing changed the item since [version] was handed to the shared fridge. */
    @Query("UPDATE food_items SET pendingSync = 0 WHERE syncId = :syncId AND version = :version")
    suspend fun markSynced(syncId: String, version: Long)

    @Query("UPDATE food_items SET pendingSync = 1")
    suspend fun markAllPending()

    @Query("DELETE FROM food_items WHERE syncId = :syncId")
    suspend fun deleteBySyncId(syncId: String)
}
