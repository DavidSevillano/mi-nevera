package com.burixer85.minevera.scan.domain

import com.burixer85.minevera.core.domain.model.StorageLocation

data class ProductInfo(
    val barcode: String,
    val name: String?,
    val brand: String?,
    val packageSize: String?,
    val imageUrl: String?,
    val emoji: String,
    val suggestedLocation: StorageLocation,
)

interface ProductLookup {
    /** Null when the product is unknown or the network is unavailable; scanning carries on either way. */
    suspend fun lookup(barcode: String): ProductInfo?
}
