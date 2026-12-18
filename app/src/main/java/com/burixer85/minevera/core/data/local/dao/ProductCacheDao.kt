package com.burixer85.minevera.core.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.burixer85.minevera.core.data.local.entity.ProductCacheEntity

@Dao
interface ProductCacheDao {
    @Query("SELECT * FROM product_cache WHERE barcode = :barcode")
    suspend fun get(barcode: String): ProductCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entity: ProductCacheEntity)
}
