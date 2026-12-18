package com.burixer85.minevera.core.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.FoodItem
import com.burixer85.minevera.core.domain.model.StorageLocation
import java.time.Instant
import java.time.LocalDate

@Entity(tableName = "food_items", indices = [Index("expiryDate"), Index("barcode")])
data class FoodItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val barcode: String?,
    val name: String,
    val brand: String?,
    val imageUrl: String?,
    val packageSize: String?,
    val emoji: String,
    val expiryDate: LocalDate,
    val dateSource: DateSource,
    val location: StorageLocation,
    val quantity: Int,
    val addedAt: Instant,
)

fun FoodItemEntity.toDomain() = FoodItem(
    id = id, barcode = barcode, name = name, brand = brand, imageUrl = imageUrl,
    packageSize = packageSize, emoji = emoji, expiryDate = expiryDate, dateSource = dateSource,
    location = location, quantity = quantity, addedAt = addedAt,
)

fun FoodItem.toEntity() = FoodItemEntity(
    id = id, barcode = barcode, name = name, brand = brand, imageUrl = imageUrl,
    packageSize = packageSize, emoji = emoji, expiryDate = expiryDate, dateSource = dateSource,
    location = location, quantity = quantity, addedAt = addedAt,
)
