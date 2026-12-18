package com.burixer85.minevera.testing

import com.burixer85.minevera.core.domain.model.NewFoodItem
import com.burixer85.minevera.shopping.domain.ShoppingItem
import com.burixer85.minevera.shopping.domain.ShoppingListRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeShoppingListRepository : ShoppingListRepository {

    val items = MutableStateFlow<List<ShoppingItem>>(emptyList())

    override fun observe(): Flow<List<ShoppingItem>> = items.map { list -> list.sortedBy { it.checked } }

    override suspend fun add(name: String, barcode: String?, emoji: String, imageUrl: String?) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val key = barcode ?: "name:" + clean.lowercase()
        items.update { list -> if (list.any { it.key == key }) list else list + ShoppingItem(key, clean, barcode, emoji, imageUrl, false) }
    }

    override suspend fun setChecked(key: String, checked: Boolean) =
        items.update { list -> list.map { if (it.key == key) it.copy(checked = checked) else it } }

    override suspend fun removeChecked() = items.update { list -> list.filterNot { it.checked } }

    override suspend fun removeBought(products: List<NewFoodItem>) {
        val names = products.map { it.name.trim().lowercase() }.toSet()
        val barcodes = products.mapNotNull { it.barcode }.toSet()
        items.update { list -> list.filterNot { it.barcode in barcodes || it.name.lowercase() in names } }
    }
}
