package com.burixer85.minevera.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.burixer85.minevera.core.data.local.entity.KnownProductEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface KnownProductDao {
    @Query("SELECT * FROM known_products ORDER BY timesAdded DESC, lastAddedAt DESC, name")
    fun observeAll(): Flow<List<KnownProductEntity>>

    @Query("SELECT * FROM known_products WHERE `key` = :key")
    suspend fun get(key: String): KnownProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(product: KnownProductEntity)

    @Query("DELETE FROM known_products WHERE `key` = :key")
    suspend fun delete(key: String)
}
