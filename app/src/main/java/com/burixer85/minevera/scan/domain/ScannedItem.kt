package com.burixer85.minevera.scan.domain

import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.NewFoodItem
import com.burixer85.minevera.core.domain.model.StorageLocation
import java.time.LocalDate

/** A product scanned during the current shopping session, not yet saved. */
data class ScannedItem(
    val tempId: Long,
    val barcode: String?,
    val name: String,
    val brand: String?,
    val imageUrl: String?,
    val packageSize: String?,
    val emoji: String,
    val expiryDate: LocalDate,
    val dateSource: DateSource,
    val confidence: Confidence,
    val location: StorageLocation,
    val quantity: Int,
)

fun ScannedItem.toNewFoodItem(): NewFoodItem = NewFoodItem(
    barcode = barcode,
    name = name,
    brand = brand,
    imageUrl = imageUrl,
    packageSize = packageSize,
    emoji = emoji,
    expiryDate = expiryDate,
    dateSource = dateSource,
    location = location,
    quantity = quantity,
)
