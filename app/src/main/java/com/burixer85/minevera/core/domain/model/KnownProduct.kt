package com.burixer85.minevera.core.domain.model

/** A product the user has saved before, offered in the scanner so only its date needs reading next time. */
data class KnownProduct(
    val barcode: String?,
    val name: String,
    val brand: String?,
    val imageUrl: String?,
    val packageSize: String?,
    val emoji: String,
    val location: StorageLocation,
    /** For a product with no date on it (a tapper, meat from the butcher): the days it usually lasts. Null when the date is on the pack. */
    val usualDays: Int? = null,
)
