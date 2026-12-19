package com.burixer85.minevera.core.di

import android.content.Context
import androidx.room.Room
import com.burixer85.minevera.core.data.local.AppDatabase
import com.burixer85.minevera.core.data.local.ALL_MIGRATIONS
import com.burixer85.minevera.core.data.local.dao.ProductCacheDao
import com.burixer85.minevera.core.data.local.dao.ShoppingListDao
import com.burixer85.minevera.core.data.repository.RoomFoodRepository
import com.burixer85.minevera.core.domain.repository.FoodRepository
import com.burixer85.minevera.shopping.data.RoomShoppingListRepository
import com.burixer85.minevera.shopping.domain.ShoppingListRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
            .addMigrations(*ALL_MIGRATIONS)
            .build()

    @Provides
    fun provideProductCacheDao(db: AppDatabase): ProductCacheDao = db.productCacheDao()

    @Provides
    fun provideShoppingListDao(db: AppDatabase): ShoppingListDao = db.shoppingListDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindFoodRepository(impl: RoomFoodRepository): FoodRepository

    @Binds
    @Singleton
    abstract fun bindShoppingListRepository(impl: RoomShoppingListRepository): ShoppingListRepository
}
