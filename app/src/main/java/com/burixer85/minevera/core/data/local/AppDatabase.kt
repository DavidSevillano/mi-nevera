package com.burixer85.minevera.core.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.burixer85.minevera.core.data.local.dao.ConsumptionEventDao
import com.burixer85.minevera.core.data.local.dao.FoodItemDao
import com.burixer85.minevera.core.data.local.dao.ProductCacheDao
import com.burixer85.minevera.core.data.local.entity.ConsumptionEventEntity
import com.burixer85.minevera.core.data.local.entity.FoodItemEntity
import com.burixer85.minevera.core.data.local.entity.ProductCacheEntity

@Database(
    entities = [FoodItemEntity::class, ConsumptionEventEntity::class, ProductCacheEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun foodItemDao(): FoodItemDao
    abstract fun consumptionEventDao(): ConsumptionEventDao
    abstract fun productCacheDao(): ProductCacheDao

    companion object {
        const val NAME = "mi_nevera.db"
    }
}
