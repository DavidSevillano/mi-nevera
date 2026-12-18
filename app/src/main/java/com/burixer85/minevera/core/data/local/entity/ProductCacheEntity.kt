package com.burixer85.minevera.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.burixer85.minevera.core.domain.model.StorageLocation

/** Open Food Facts answers, kept so the same barcode never needs the network twice. */
@Entity(tableName = "product_cache")
data class ProductCacheEntity(
    @PrimaryKey val barcode: String,
    val name: String?,
    val brand: String?,
    val packageSize: String?,
    val imageUrl: String?,
    val emoji: String,
    val suggestedLocation: StorageLocation,
)
