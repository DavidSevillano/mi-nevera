package com.burixer85.minevera.shopping.domain

import com.burixer85.minevera.core.domain.model.NewFoodItem
import kotlinx.coroutines.flow.Flow

/** Something to buy. [key] is its barcode, or its name when it has none, so nothing is listed twice. */
data class ShoppingItem(
    val key: String,
    val name: String,
    val barcode: String?,
    val emoji: String,
    val imageUrl: String?,
    val checked: Boolean,
)

interface ShoppingListRepository {
    /** What is left to buy first, in the order it was added; ticked things at the end. */
    fun observe(): Flow<List<ShoppingItem>>

    /** Does nothing for a blank name or for something already on the list. */
    suspend fun add(name: String, barcode: String? = null, emoji: String = DEFAULT_EMOJI, imageUrl: String? = null)

    suspend fun setChecked(key: String, checked: Boolean)

    suspend fun removeChecked()

    /** Takes off the list what has just been saved in the fridge, by barcode or by name. */
    suspend fun removeBought(products: List<NewFoodItem>)

    companion object {
        const val DEFAULT_EMOJI = "🛒"
    }
}
