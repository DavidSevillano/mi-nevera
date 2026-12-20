package com.burixer85.minevera.core.data.repository

import androidx.room.withTransaction
import com.burixer85.minevera.core.data.local.AppDatabase
import com.burixer85.minevera.core.data.local.entity.ConsumptionEventEntity
import com.burixer85.minevera.core.data.local.entity.DeletedItemEntity
import com.burixer85.minevera.core.data.local.entity.FoodItemEntity
import com.burixer85.minevera.core.data.local.entity.OpenDaysEntity
import com.burixer85.minevera.core.data.local.entity.knownProductKey
import com.burixer85.minevera.core.data.local.entity.toEntity as toKnownEntity
import com.burixer85.minevera.core.data.local.entity.toKnownProduct
import com.burixer85.minevera.core.data.local.entity.toDomain
import com.burixer85.minevera.core.data.local.entity.toEntity
import com.burixer85.minevera.core.domain.model.ConsumptionOutcome
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.FoodItem
import com.burixer85.minevera.core.domain.model.KnownProduct
import com.burixer85.minevera.core.domain.model.MonthlyStats
import com.burixer85.minevera.core.domain.model.NewFoodItem
import com.burixer85.minevera.core.domain.monthlyStats
import com.burixer85.minevera.core.domain.repository.FoodRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject

class RoomFoodRepository @Inject constructor(
    private val db: AppDatabase,
    private val clock: Clock,
) : FoodRepository {

    private val items = db.foodItemDao()
    private val events = db.consumptionEventDao()
    private val known = db.knownProductDao()
    private val deleted = db.deletedItemDao()
    private val openDays = db.openDaysDao()

    override fun observeItems(): Flow<List<FoodItem>> =
        items.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeItem(id: Long): Flow<FoodItem?> = items.observe(id).map { it?.toDomain() }

    override suspend fun saveShopping(items: List<NewFoodItem>) {
        val now = clock.instant()
        db.withTransaction {
            for (item in items) {
                val existing = item.barcode
                    ?.let { this.items.findByBarcode(it, item.expiryDate) }
                    ?: if (item.barcode == null) this.items.findByName(item.name, item.expiryDate) else null
                if (existing != null) {
                    changeLocally(existing.copy(quantity = existing.quantity + item.quantity))
                } else {
                    this.items.insert(item.toEntity(addedAt = now))
                }
                remember(item, now)
            }
        }
    }

    override suspend fun update(item: FoodItem) {
        db.withTransaction {
            val stored = items.get(item.id) ?: return@withTransaction
            changeLocally(item.toEntity().copy(syncId = stored.syncId, version = stored.version))
            // The name, picture and place chosen for the product are the ones it gets the next time it is scanned or
            // picked. A product typed by hand is known by its name, so a new name moves it, with its opened days.
            val oldKey = knownProductKey(stored.barcode, stored.name)
            val newKey = knownProductKey(item.barcode, item.name)
            known.get(oldKey)?.let {
                if (newKey != oldKey) known.delete(oldKey)
                known.upsert(
                    it.copy(key = newKey, name = item.name.trim(), imageUrl = item.imageUrl, emoji = item.emoji, location = item.location),
                )
            }
            if (newKey != oldKey) openDays.get(oldKey)?.let { days ->
                openDays.delete(oldKey)
                openDays.upsert(OpenDaysEntity(newKey, days))
            }
        }
    }

    override suspend fun consume(id: Long, quantity: Int, outcome: ConsumptionOutcome) {
        db.withTransaction {
            val item = items.get(id) ?: return@withTransaction
            val taken = quantity.coerceIn(0, item.quantity)
            if (taken == 0) return@withTransaction
            events.insert(
                ConsumptionEventEntity(
                    itemName = item.name, quantity = taken, outcome = outcome,
                    expiryDate = item.expiryDate, at = clock.instant(),
                )
            )
            if (taken == item.quantity) deleteLocally(item) else changeLocally(item.copy(quantity = item.quantity - taken))
        }
    }

    override suspend fun split(id: Long, quantity: Int, expiryDate: LocalDate) {
        db.withTransaction {
            val item = items.get(id) ?: return@withTransaction
            val moved = quantity.coerceAtMost(item.quantity - 1)
            if (moved < 1 || expiryDate == item.expiryDate) return@withTransaction
            changeLocally(item.copy(quantity = item.quantity - moved))
            // The same product may already be there with that date: one row, as when saving a shopping.
            val existing = item.barcode
                ?.let { items.findByBarcode(it, expiryDate) }
                ?: if (item.barcode == null) items.findByName(item.name, expiryDate) else null
            if (existing != null) {
                changeLocally(existing.copy(quantity = existing.quantity + moved))
            } else {
                items.insert(
                    item.copy(
                        id = 0, expiryDate = expiryDate, dateSource = DateSource.MANUAL, quantity = moved,
                        syncId = UUID.randomUUID().toString(), pendingSync = true, version = 0,
                    ),
                )
            }
        }
    }

    override suspend fun open(id: Long, days: Int) {
        db.withTransaction {
            val item = items.get(id) ?: return@withTransaction
            if (item.openedAt != null) return@withTransaction
            val today = LocalDate.now(clock)
            val opened = item.copy(openedAt = today, expiryDate = minOf(item.expiryDate, today.plusDays(days.toLong())))
            if (item.quantity == 1) {
                changeLocally(opened)
            } else {
                changeLocally(item.copy(quantity = item.quantity - 1))
                items.insert(
                    opened.copy(id = 0, quantity = 1, syncId = UUID.randomUUID().toString(), pendingSync = true, version = 0),
                )
            }
            openDays.upsert(OpenDaysEntity(knownProductKey(item.barcode, item.name), days))
        }
    }

    override suspend fun openDays(id: Long): Int? {
        val item = items.get(id) ?: return null
        return openDays.get(knownProductKey(item.barcode, item.name))
    }

    override suspend fun delete(id: Long) {
        db.withTransaction { items.get(id)?.let { deleteLocally(it) } }
    }

    /** Every change made on this phone waits to be handed to the shared fridge, if there is one. */
    private suspend fun changeLocally(item: FoodItemEntity) =
        items.update(item.copy(pendingSync = true, version = item.version + 1))

    private suspend fun deleteLocally(item: FoodItemEntity) {
        items.delete(item.id)
        deleted.insert(DeletedItemEntity(item.syncId, clock.instant()))
    }

    override fun observeMonthlyStats(month: YearMonth): Flow<MonthlyStats> {
        val zone = clock.zone
        val from = month.atDay(1).atStartOfDay(zone).toInstant()
        val to = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant()
        return events.observeBetween(from, to).map { list -> monthlyStats(list.map { it.toDomain() }, month, zone) }
    }

    private fun NewFoodItem.toEntity(addedAt: java.time.Instant) = FoodItemEntity(
        barcode = barcode, name = name, brand = brand, imageUrl = imageUrl, packageSize = packageSize,
        emoji = emoji, expiryDate = expiryDate, dateSource = dateSource, location = location,
        quantity = quantity, addedAt = addedAt,
    )

    override fun observeKnownProducts(): Flow<List<KnownProduct>> =
        known.observeAll().map { list -> list.map { it.toDomain() } }

    /**
     * Adds [item] to "my products", or bumps it. Fresh produce with an estimated date has its own picker, so it is only
     * bumped when the user made that product themselves.
     */
    private suspend fun remember(item: NewFoodItem, at: Instant) {
        val previous = known.get(knownProductKey(item.barcode, item.name))
        if (item.dateSource == DateSource.ESTIMATED && previous == null) return
        known.upsert(item.toKnownProduct(timesAdded = (previous?.timesAdded ?: 0) + 1, at = at, usualDays = previous?.usualDays))
    }

    override suspend fun saveProduct(product: KnownProduct) {
        val previous = known.get(knownProductKey(product.barcode, product.name))
        known.upsert(product.toKnownEntity(timesAdded = previous?.timesAdded ?: 0, at = clock.instant()))
    }
}
