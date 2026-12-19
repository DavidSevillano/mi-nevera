package com.burixer85.minevera.testing

import com.burixer85.minevera.core.domain.model.ConsumptionEvent
import com.burixer85.minevera.core.domain.model.ConsumptionOutcome
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.FoodItem
import com.burixer85.minevera.core.domain.model.KnownProduct
import com.burixer85.minevera.core.domain.model.MonthlyStats
import com.burixer85.minevera.core.domain.model.NewFoodItem
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.domain.monthlyStats
import com.burixer85.minevera.core.domain.repository.FoodRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth

/** In-memory repository; merging rules are covered by the Room repository's own tests. */
class FakeFoodRepository(private val clock: Clock) : FoodRepository {

    val items = MutableStateFlow<List<FoodItem>>(emptyList())
    val events = MutableStateFlow<List<ConsumptionEvent>>(emptyList())
    val savedShoppings = mutableListOf<List<NewFoodItem>>()
    private var nextId = 1L

    fun add(
        name: String,
        expiry: LocalDate,
        location: StorageLocation = StorageLocation.FRIDGE,
        quantity: Int = 1,
        dateSource: DateSource = DateSource.SCANNED,
        emoji: String = "🛒",
    ): FoodItem {
        val item = FoodItem(
            id = nextId++, barcode = null, name = name, brand = null, imageUrl = null,
            packageSize = null, emoji = emoji, expiryDate = expiry, dateSource = dateSource,
            location = location, quantity = quantity, addedAt = clock.instant(),
        )
        items.update { it + item }
        return item
    }

    override fun observeItems(): Flow<List<FoodItem>> = items

    override fun observeItem(id: Long): Flow<FoodItem?> = items.map { list -> list.find { it.id == id } }

    override suspend fun saveShopping(items: List<NewFoodItem>) {
        savedShoppings += items
        items.forEach {
            add(it.name, it.expiryDate, it.location, it.quantity, it.dateSource, it.emoji)
        }
    }

    override suspend fun update(item: FoodItem) {
        items.update { list -> list.map { if (it.id == item.id) item else it } }
    }

    override suspend fun consume(id: Long, quantity: Int, outcome: ConsumptionOutcome) {
        val item = items.value.find { it.id == id } ?: return
        val taken = quantity.coerceIn(0, item.quantity)
        events.update { it + ConsumptionEvent(item.name, taken, outcome, item.expiryDate, clock.instant()) }
        items.update { list ->
            if (taken == item.quantity) list.filterNot { it.id == id }
            else list.map { if (it.id == id) it.copy(quantity = it.quantity - taken) else it }
        }
    }

    override suspend fun split(id: Long, quantity: Int, expiryDate: LocalDate) {
        val item = items.value.find { it.id == id } ?: return
        val moved = quantity.coerceAtMost(item.quantity - 1)
        if (moved < 1) return
        items.update { list -> list.map { if (it.id == id) it.copy(quantity = it.quantity - moved) else it } }
        add(item.name, expiryDate, item.location, moved, DateSource.MANUAL, item.emoji)
    }

    /** Each call to [open], as (id, days). */
    val opened = mutableListOf<Pair<Long, Int>>()

    /** What [openDays] answers, by item id. */
    val rememberedOpenDays = mutableMapOf<Long, Int>()

    override suspend fun open(id: Long, days: Int) {
        opened += id to days
    }

    override suspend fun openDays(id: Long): Int? = rememberedOpenDays[id]

    override suspend fun delete(id: Long) {
        items.update { list -> list.filterNot { it.id == id } }
    }

    override fun observeMonthlyStats(month: YearMonth): Flow<MonthlyStats> =
        events.map { monthlyStats(it, month, clock.zone) }

    val knownProducts = MutableStateFlow<List<KnownProduct>>(emptyList())

    override fun observeKnownProducts(): Flow<List<KnownProduct>> = knownProducts

    override suspend fun saveProduct(product: KnownProduct) {
        knownProducts.update { list -> list.filterNot { it.barcode == product.barcode && it.name == product.name } + product }
    }
}
