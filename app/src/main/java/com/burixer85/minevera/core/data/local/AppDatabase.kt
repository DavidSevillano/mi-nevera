package com.burixer85.minevera.core.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.burixer85.minevera.core.data.local.dao.ConsumptionEventDao
import com.burixer85.minevera.core.data.local.dao.DeletedItemDao
import com.burixer85.minevera.core.data.local.dao.FoodItemDao
import com.burixer85.minevera.core.data.local.dao.KnownProductDao
import com.burixer85.minevera.core.data.local.dao.OpenDaysDao
import com.burixer85.minevera.core.data.local.dao.ProductCacheDao
import com.burixer85.minevera.core.data.local.dao.ShoppingListDao
import com.burixer85.minevera.core.data.local.entity.ConsumptionEventEntity
import com.burixer85.minevera.core.data.local.entity.DeletedItemEntity
import com.burixer85.minevera.core.data.local.entity.FoodItemEntity
import com.burixer85.minevera.core.data.local.entity.KnownProductEntity
import com.burixer85.minevera.core.data.local.entity.OpenDaysEntity
import com.burixer85.minevera.core.data.local.entity.ProductCacheEntity
import com.burixer85.minevera.core.data.local.entity.ShoppingListEntity

@Database(
    entities = [
        FoodItemEntity::class, ConsumptionEventEntity::class, ProductCacheEntity::class, KnownProductEntity::class,
        ShoppingListEntity::class, DeletedItemEntity::class, OpenDaysEntity::class,
    ],
    version = 7,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun foodItemDao(): FoodItemDao
    abstract fun consumptionEventDao(): ConsumptionEventDao
    abstract fun productCacheDao(): ProductCacheDao
    abstract fun knownProductDao(): KnownProductDao
    abstract fun shoppingListDao(): ShoppingListDao
    abstract fun deletedItemDao(): DeletedItemDao
    abstract fun openDaysDao(): OpenDaysDao

    companion object {
        const val NAME = "mi_nevera.db"
    }
}
