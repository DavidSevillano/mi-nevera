package com.burixer85.minevera.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.burixer85.minevera.core.data.local.entity.ShoppingListEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ShoppingListDao {
    @Query("SELECT * FROM shopping_list ORDER BY checked, addedAt, name")
    fun observeAll(): Flow<List<ShoppingListEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: ShoppingListEntity)

    @Query("UPDATE shopping_list SET checked = :checked WHERE `key` = :key")
    suspend fun setChecked(key: String, checked: Boolean)

    @Query("DELETE FROM shopping_list WHERE checked = 1")
    suspend fun deleteChecked()

    @Query("DELETE FROM shopping_list WHERE `key` IN (:keys) OR lower(trim(name)) IN (:names)")
    suspend fun deleteMatching(keys: List<String>, names: List<String>)
}
