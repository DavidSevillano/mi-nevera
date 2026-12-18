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

    @Query("SELECT * FROM food_items WHERE barcode = :barcode AND expiryDate = :expiryDate LIMIT 1")
    suspend fun findByBarcode(barcode: String, expiryDate: LocalDate): FoodItemEntity?

    @Query(
        "SELECT * FROM food_items WHERE barcode IS NULL AND name = :name COLLATE NOCASE " +
            "AND expiryDate = :expiryDate LIMIT 1"
    )
    suspend fun findByName(name: String, expiryDate: LocalDate): FoodItemEntity?

    @Insert
    suspend fun insert(item: FoodItemEntity): Long

    @Update
    suspend fun update(item: FoodItemEntity)

    @Query("DELETE FROM food_items WHERE id = :id")
    suspend fun delete(id: Long)
}
