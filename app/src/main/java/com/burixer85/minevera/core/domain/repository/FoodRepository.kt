package com.burixer85.minevera.core.domain.repository

import com.burixer85.minevera.core.domain.model.ConsumptionOutcome
import com.burixer85.minevera.core.domain.model.FoodItem
import com.burixer85.minevera.core.domain.model.KnownProduct
import com.burixer85.minevera.core.domain.model.MonthlyStats
import com.burixer85.minevera.core.domain.model.NewFoodItem
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth

interface FoodRepository {
    fun observeItems(): Flow<List<FoodItem>>
    fun observeItem(id: Long): Flow<FoodItem?>

    /** Stores a whole shopping trip; items matching an existing product and date add to its quantity. */
    suspend fun saveShopping(items: List<NewFoodItem>)
    suspend fun update(item: FoodItem)

    /** Takes [quantity] units out of the fridge (never more than there are) and records why. */
    suspend fun consume(id: Long, quantity: Int, outcome: ConsumptionOutcome)

    /** Moves [quantity] units of the item to [expiryDate], always leaving at least one with its old date. */
    suspend fun split(id: Long, quantity: Int, expiryDate: LocalDate)

    /** One unit is opened today: it lasts [days] more at most and, if there were more, it gets a row of its own. */
    suspend fun open(id: Long, days: Int)

    /** The days the product of item [id] lasted opened last time, or null if it was never opened. */
    suspend fun openDays(id: Long): Int?

    /** Removes an item added by mistake; it does not count in the stats. */
    suspend fun delete(id: Long)
    fun observeMonthlyStats(month: YearMonth): Flow<MonthlyStats>

    /** Every product saved before (except estimated fresh produce), the most often added first. */
    fun observeKnownProducts(): Flow<List<KnownProduct>>

    /** Keeps a product made by hand in "my products", without putting anything in the fridge. */
    suspend fun saveProduct(product: KnownProduct)
}
