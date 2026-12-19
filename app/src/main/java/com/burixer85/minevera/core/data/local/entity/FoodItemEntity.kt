package com.burixer85.minevera.core.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.FoodItem
import com.burixer85.minevera.core.domain.model.StorageLocation
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity(
    tableName = "food_items",
    indices = [Index("expiryDate"), Index("barcode"), Index(value = ["syncId"], unique = true)],
)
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
    // The same item on every phone of a shared fridge, whatever its local id.
    @ColumnInfo(defaultValue = "") val syncId: String = UUID.randomUUID().toString(),
    // Changed here and not yet handed to the shared fridge; [version] tells a later change from the one handed over.
    @ColumnInfo(defaultValue = "1") val pendingSync: Boolean = true,
    @ColumnInfo(defaultValue = "0") val version: Long = 0,
    val openedAt: LocalDate? = null,
)

fun FoodItemEntity.toDomain() = FoodItem(
    id = id, barcode = barcode, name = name, brand = brand, imageUrl = imageUrl,
    packageSize = packageSize, emoji = emoji, expiryDate = expiryDate, dateSource = dateSource,
    location = location, quantity = quantity, addedAt = addedAt, openedAt = openedAt,
)

fun FoodItem.toEntity() = FoodItemEntity(
    id = id, barcode = barcode, name = name, brand = brand, imageUrl = imageUrl,
    packageSize = packageSize, emoji = emoji, expiryDate = expiryDate, dateSource = dateSource,
    location = location, quantity = quantity, addedAt = addedAt, openedAt = openedAt,
)
