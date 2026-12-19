package com.burixer85.minevera.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.burixer85.minevera.core.domain.model.KnownProduct
import com.burixer85.minevera.core.domain.model.NewFoodItem
import com.burixer85.minevera.core.domain.model.StorageLocation
import java.time.Instant

/** One row per product ever saved, keyed by barcode or, for products typed by hand, by name. */
@Entity(tableName = "known_products")
data class KnownProductEntity(
    @PrimaryKey val key: String,
    val barcode: String?,
    val name: String,
    val brand: String?,
    val imageUrl: String?,
    val packageSize: String?,
    val emoji: String,
    val location: StorageLocation,
    val timesAdded: Int,
    val lastAddedAt: Instant,
    val usualDays: Int? = null,
)

fun knownProductKey(barcode: String?, name: String): String = barcode ?: "name:" + name.trim().lowercase()

fun NewFoodItem.toKnownProduct(timesAdded: Int, at: Instant, usualDays: Int?) = KnownProductEntity(
    key = knownProductKey(barcode, name), barcode = barcode, name = name.trim(), brand = brand,
    imageUrl = imageUrl, packageSize = packageSize, emoji = emoji, location = location,
    timesAdded = timesAdded, lastAddedAt = at, usualDays = usualDays,
)

fun KnownProductEntity.toDomain() = KnownProduct(
    barcode = barcode, name = name, brand = brand, imageUrl = imageUrl, packageSize = packageSize,
    emoji = emoji, location = location, usualDays = usualDays,
)

fun KnownProduct.toEntity(timesAdded: Int, at: Instant) = KnownProductEntity(
    key = knownProductKey(barcode, name), barcode = barcode, name = name.trim(), brand = brand, imageUrl = imageUrl,
    packageSize = packageSize, emoji = emoji, location = location, timesAdded = timesAdded, lastAddedAt = at,
    usualDays = usualDays,
)
