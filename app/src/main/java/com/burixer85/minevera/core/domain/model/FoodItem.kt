package com.burixer85.minevera.core.domain.model

import java.time.Instant
import java.time.LocalDate

enum class StorageLocation { FRIDGE, FREEZER, PANTRY }

/** Where an item's expiry date came from. */
enum class DateSource { SCANNED, MANUAL, ESTIMATED }

data class FoodItem(
    val id: Long,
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
    /** The day the pack was opened, or null while it is still closed. */
    val openedAt: LocalDate? = null,
)

/** An item about to be stored; it gets its id and timestamp when saved. */
data class NewFoodItem(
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
)
