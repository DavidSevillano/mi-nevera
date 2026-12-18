package com.burixer85.minevera.scan.domain

import androidx.annotation.StringRes
import com.burixer85.minevera.R
import com.burixer85.minevera.core.domain.model.StorageLocation

/** A fresh product with no printed date; it gets an estimated expiry [days] after purchase. */
data class FreshProduce(
    @StringRes val nameRes: Int,
    val emoji: String,
    val days: Int,
    val location: StorageLocation,
)

object FreshProduceCatalog {
    val items: List<FreshProduce> = listOf(
        FreshProduce(R.string.fresh_lettuce, "🥬", 7, StorageLocation.FRIDGE),
        FreshProduce(R.string.fresh_chicken, "🍗", 2, StorageLocation.FRIDGE),
        FreshProduce(R.string.fresh_fish, "🐟", 1, StorageLocation.FRIDGE),
        FreshProduce(R.string.fresh_bread, "🥖", 3, StorageLocation.PANTRY),
        FreshProduce(R.string.fresh_fruit, "🍎", 7, StorageLocation.FRIDGE),
        FreshProduce(R.string.fresh_tomatoes, "🍅", 7, StorageLocation.FRIDGE),
        FreshProduce(R.string.fresh_bananas, "🍌", 5, StorageLocation.PANTRY),
        FreshProduce(R.string.fresh_minced_meat, "🥩", 1, StorageLocation.FRIDGE),
        FreshProduce(R.string.fresh_vegetables, "🥦", 5, StorageLocation.FRIDGE),
        FreshProduce(R.string.fresh_eggs, "🥚", 21, StorageLocation.FRIDGE),
    )
}
