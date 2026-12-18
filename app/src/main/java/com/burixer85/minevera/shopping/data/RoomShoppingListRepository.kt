package com.burixer85.minevera.shopping.data

import com.burixer85.minevera.core.data.local.dao.ShoppingListDao
import com.burixer85.minevera.core.data.local.entity.ShoppingListEntity
import com.burixer85.minevera.core.data.local.entity.knownProductKey
import com.burixer85.minevera.core.domain.model.NewFoodItem
import com.burixer85.minevera.shopping.domain.ShoppingItem
import com.burixer85.minevera.shopping.domain.ShoppingListRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject

class RoomShoppingListRepository @Inject constructor(
    private val dao: ShoppingListDao,
    private val clock: Clock,
) : ShoppingListRepository {

    override fun observe(): Flow<List<ShoppingItem>> = dao.observeAll().map { rows ->
        rows.map { ShoppingItem(it.key, it.name, it.barcode, it.emoji, it.imageUrl, it.checked) }
    }

    override suspend fun add(name: String, barcode: String?, emoji: String, imageUrl: String?) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        dao.insert(ShoppingListEntity(knownProductKey(barcode, clean), clean, barcode, emoji, imageUrl, false, clock.instant()))
    }

    override suspend fun setChecked(key: String, checked: Boolean) = dao.setChecked(key, checked)

    override suspend fun removeChecked() = dao.deleteChecked()

    override suspend fun removeBought(products: List<NewFoodItem>) {
        if (products.isEmpty()) return
        val names = products.map { it.name.trim().lowercase() }
        dao.deleteMatching(products.map { knownProductKey(it.barcode, it.name) } + names.map { "name:$it" }, names)
    }
}
