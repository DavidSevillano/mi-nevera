package com.burixer85.minevera.core.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.data.local.AppDatabase
import com.burixer85.minevera.core.data.repository.RoomFoodRepository
import com.burixer85.minevera.core.domain.model.ConsumptionOutcome.EATEN
import com.burixer85.minevera.core.domain.model.ConsumptionOutcome.THROWN
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.MonthlyStats
import com.burixer85.minevera.core.domain.model.NewFoodItem
import com.burixer85.minevera.core.domain.model.StorageLocation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class RoomFoodRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repo: RoomFoodRepository
    private val clock = Clock.fixed(Instant.parse("2026-12-18T10:00:00Z"), ZoneOffset.UTC)

    private val jan12 = LocalDate.of(2027, 1, 12)

    private fun yogurt(quantity: Int, date: LocalDate = jan12, barcode: String? = "8480000123456", name: String = "Yogur griego") =
        NewFoodItem(
            barcode = barcode, name = name, brand = null, imageUrl = null, packageSize = "4 x 125 g",
            emoji = "🥣", expiryDate = date, dateSource = DateSource.SCANNED,
            location = StorageLocation.FRIDGE, quantity = quantity,
        )

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = RoomFoodRepository(db, clock)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `saveShopping merges same barcode and date into one item`() = runTest {
        repo.saveShopping(listOf(yogurt(2)))
        repo.saveShopping(listOf(yogurt(4)))

        val items = repo.observeItems().first()
        assertEquals(1, items.size)
        assertEquals(6, items.single().quantity)
    }

    @Test
    fun `saveShopping merges within the same shopping list`() = runTest {
        repo.saveShopping(listOf(yogurt(1), yogurt(2)))

        assertEquals(listOf(3), repo.observeItems().first().map { it.quantity })
    }

    @Test
    fun `saveShopping keeps same barcode with different dates separate`() = runTest {
        repo.saveShopping(listOf(yogurt(2), yogurt(1, date = jan12.plusDays(5))))

        assertEquals(2, repo.observeItems().first().size)
    }

    @Test
    fun `saveShopping merges barcode-less items by case-insensitive name and date`() = runTest {
        repo.saveShopping(listOf(yogurt(1, barcode = null, name = "Lechuga")))
        repo.saveShopping(listOf(yogurt(1, barcode = null, name = "lechuga")))

        assertEquals(listOf(2), repo.observeItems().first().map { it.quantity })
    }

    @Test
    fun `consume reduces quantity and records event`() = runTest {
        repo.saveShopping(listOf(yogurt(6)))
        val id = repo.observeItems().first().single().id

        repo.consume(id, 1, EATEN)

        assertEquals(5, repo.observeItems().first().single().quantity)
        assertEquals(MonthlyStats(saved = 1, thrown = 0), repo.observeMonthlyStats(YearMonth.of(2026, 12)).first())
    }

    @Test
    fun `consuming the last unit removes the item`() = runTest {
        repo.saveShopping(listOf(yogurt(1)))
        val id = repo.observeItems().first().single().id

        repo.consume(id, 1, EATEN)

        assertTrue(repo.observeItems().first().isEmpty())
        assertEquals(MonthlyStats(saved = 1, thrown = 0), repo.observeMonthlyStats(YearMonth.of(2026, 12)).first())
    }

    @Test
    fun `consume more than available is clamped to available`() = runTest {
        repo.saveShopping(listOf(yogurt(2)))
        val id = repo.observeItems().first().single().id

        repo.consume(id, 5, THROWN)

        assertTrue(repo.observeItems().first().isEmpty())
        assertEquals(MonthlyStats(saved = 0, thrown = 2), repo.observeMonthlyStats(YearMonth.of(2026, 12)).first())
    }

    @Test
    fun `split moves some units to another date as a row of their own`() = runTest {
        repo.saveShopping(listOf(yogurt(4)))
        val id = repo.observeItems().first().single().id
        val jan20 = LocalDate.of(2027, 1, 20)

        repo.split(id, 1, jan20)

        val items = repo.observeItems().first()
        assertEquals(listOf(jan12 to 3, jan20 to 1), items.map { it.expiryDate to it.quantity })
        assertEquals(listOf("Yogur griego", "Yogur griego"), items.map { it.name })
        assertEquals(DateSource.MANUAL, items.last().dateSource)
        assertEquals(MonthlyStats(saved = 0, thrown = 0), repo.observeMonthlyStats(YearMonth.of(2026, 12)).first())
    }

    @Test
    fun `split into a date the product already has adds to that row`() = runTest {
        val jan20 = LocalDate.of(2027, 1, 20)
        repo.saveShopping(listOf(yogurt(4), yogurt(2, date = jan20)))
        val id = repo.observeItems().first().first { it.expiryDate == jan12 }.id

        repo.split(id, 1, jan20)

        assertEquals(listOf(jan12 to 3, jan20 to 3), repo.observeItems().first().map { it.expiryDate to it.quantity })
    }

    @Test
    fun `split always leaves at least one unit with the old date`() = runTest {
        repo.saveShopping(listOf(yogurt(4)))
        val id = repo.observeItems().first().single().id
        val jan20 = LocalDate.of(2027, 1, 20)

        repo.split(id, 9, jan20)

        assertEquals(listOf(jan12 to 1, jan20 to 3), repo.observeItems().first().map { it.expiryDate to it.quantity })
    }

    @Test
    fun `delete does not record a consumption event`() = runTest {
        repo.saveShopping(listOf(yogurt(2)))
        val id = repo.observeItems().first().single().id

        repo.delete(id)

        assertTrue(repo.observeItems().first().isEmpty())
        assertEquals(MonthlyStats(saved = 0, thrown = 0), repo.observeMonthlyStats(YearMonth.of(2026, 12)).first())
    }

    @Test
    fun `update changes the stored item`() = runTest {
        repo.saveShopping(listOf(yogurt(2)))
        val item = repo.observeItems().first().single()

        repo.update(item.copy(name = "Yogur natural", location = StorageLocation.FREEZER))

        val stored = repo.observeItem(item.id).first()!!
        assertEquals("Yogur natural", stored.name)
        assertEquals(StorageLocation.FREEZER, stored.location)
    }

    @Test
    fun `observeMonthlyStats counts saved and thrown units`() = runTest {
        repo.saveShopping(listOf(yogurt(4), yogurt(3, barcode = "111")))
        val (first, second) = repo.observeItems().first()

        repo.consume(first.id, 2, EATEN)
        repo.consume(second.id, 3, THROWN)

        assertEquals(MonthlyStats(saved = 2, thrown = 3), repo.observeMonthlyStats(YearMonth.of(2026, 12)).first())
    }

    @Test
    fun `saved products are remembered, the most added first`() = runTest {
        repo.saveShopping(listOf(yogurt(1)))
        repo.saveShopping(listOf(yogurt(1, barcode = "8480000999999", name = "Leche entera")))
        repo.saveShopping(listOf(yogurt(1, date = jan12.plusDays(3), barcode = "8480000999999", name = "Leche entera")))

        assertEquals(listOf("Leche entera", "Yogur griego"), repo.observeKnownProducts().first().map { it.name })
    }

    @Test
    fun `a product stays in my products after it is eaten`() = runTest {
        repo.saveShopping(listOf(yogurt(1)))
        val id = repo.observeItems().first().single().id

        repo.consume(id, 1, EATEN)

        assertEquals(listOf("8480000123456"), repo.observeKnownProducts().first().map { it.barcode })
    }

    @Test
    fun `a product typed by hand is remembered once by its name`() = runTest {
        repo.saveShopping(listOf(yogurt(1, barcode = null, name = "Queso de cabra")))
        repo.saveShopping(listOf(yogurt(1, date = jan12.plusDays(2), barcode = null, name = "queso de cabra ")))

        assertEquals(1, repo.observeKnownProducts().first().size)
    }

    @Test
    fun `fresh produce with an estimated date is not remembered`() = runTest {
        repo.saveShopping(listOf(yogurt(1, barcode = null, name = "Plátanos").copy(dateSource = DateSource.ESTIMATED)))

        assertTrue(repo.observeKnownProducts().first().isEmpty())
    }

    @Test
    fun `a picture changed later is kept in my products`() = runTest {
        repo.saveShopping(listOf(yogurt(1)))
        val item = repo.observeItems().first().single()

        repo.update(item.copy(imageUrl = "file:///mine.jpg", emoji = "🥛"))

        val known = repo.observeKnownProducts().first().single()
        assertEquals("file:///mine.jpg", known.imageUrl)
        assertEquals("🥛", known.emoji)
        assertEquals(1, repo.observeKnownProducts().first().size)
    }

    @Test
    fun `a place changed later is kept in my products`() = runTest {
        repo.saveShopping(listOf(yogurt(1)))
        val item = repo.observeItems().first().single()

        repo.update(item.copy(location = StorageLocation.PANTRY))

        assertEquals(StorageLocation.PANTRY, repo.observeKnownProducts().first().single().location)
    }

    @Test
    fun `a name changed later is kept in my products`() = runTest {
        repo.saveShopping(listOf(yogurt(1)))
        val item = repo.observeItems().first().single()

        repo.update(item.copy(name = "Yogur natural"))

        assertEquals(listOf("Yogur natural"), repo.observeKnownProducts().first().map { it.name })
    }

    @Test
    fun `a product typed by hand and renamed is found only by its new name`() = runTest {
        repo.saveShopping(listOf(yogurt(1, barcode = null, name = "Tomate frito")))
        val item = repo.observeItems().first().single()

        repo.update(item.copy(name = "Tomate casero"))
        repo.saveShopping(listOf(yogurt(1, barcode = null, name = "Tomate casero", date = jan12.plusDays(3))))

        assertEquals(listOf("Tomate casero"), repo.observeKnownProducts().first().map { it.name })
    }

    @Test
    fun `a product typed by hand and renamed keeps how long it lasts opened`() = runTest {
        repo.saveShopping(listOf(yogurt(1, barcode = null, name = "Tomate frito")))
        val sauce = repo.observeItems().first().single()
        repo.open(sauce.id, 10)

        repo.update(repo.observeItems().first().single().copy(name = "Tomate casero"))
        repo.saveShopping(listOf(yogurt(1, barcode = null, name = "Tomate casero")))

        val newSauce = repo.observeItems().first().first { it.openedAt == null }
        assertEquals(10, repo.openDays(newSauce.id))
    }

    private val steaks = com.burixer85.minevera.core.domain.model.KnownProduct(
        barcode = null, name = "Filetes de ternera", brand = null, imageUrl = null, packageSize = null, emoji = "🥩",
        location = StorageLocation.FRIDGE, usualDays = 3,
    )

    @Test
    fun `a product created by hand is kept in my products with how long it lasts`() = runTest {
        repo.saveProduct(steaks)

        assertEquals(listOf(steaks), repo.observeKnownProducts().first())
        assertTrue(repo.observeItems().first().isEmpty())
    }

    @Test
    fun `adding a created product keeps how long it lasts`() = runTest {
        repo.saveProduct(steaks)

        repo.saveShopping(listOf(yogurt(1, barcode = null, name = "Filetes de ternera").copy(dateSource = DateSource.ESTIMATED, emoji = "🥩")))
        repo.saveShopping(listOf(yogurt(1, barcode = null, name = "Filetes de ternera").copy(dateSource = DateSource.MANUAL, emoji = "🥩")))

        assertEquals(listOf(3), repo.observeKnownProducts().first().map { it.usualDays })
    }

    @Test
    fun `a created product used more often comes first`() = runTest {
        repo.saveProduct(steaks)
        repo.saveProduct(steaks.copy(name = "Lentejas", emoji = "🥡"))

        repo.saveShopping(listOf(yogurt(1, barcode = null, name = "Lentejas").copy(dateSource = DateSource.ESTIMATED)))

        assertEquals(listOf("Lentejas", "Filetes de ternera"), repo.observeKnownProducts().first().map { it.name })
    }

    private suspend fun row() = db.foodItemDao().observeAll().first().single()

    @Test
    fun `a saved item gets its own sync id and waits to be shared`() = runTest {
        repo.saveShopping(listOf(yogurt(2)))

        val row = row()
        assertTrue(row.syncId.isNotBlank())
        assertTrue(row.pendingSync)
    }

    @Test
    fun `changing a shared item keeps its sync id and marks it to share again`() = runTest {
        repo.saveShopping(listOf(yogurt(2)))
        val saved = row()
        db.foodItemDao().markSynced(saved.syncId, saved.version)
        assertFalse(row().pendingSync)

        repo.update(repo.observeItems().first().single().copy(name = "Yogur natural"))

        val changed = row()
        assertEquals(saved.syncId, changed.syncId)
        assertTrue(changed.pendingSync)
        assertTrue(changed.version > saved.version)
    }

    @Test
    fun `an item taken out entirely is remembered as deleted`() = runTest {
        repo.saveShopping(listOf(yogurt(2)))
        val saved = row()

        repo.consume(saved.id, 2, EATEN)

        assertEquals(listOf(saved.syncId), db.deletedItemDao().observeAll().first().map { it.syncId })
    }

    @Test
    fun `an item deleted by mistake is remembered as deleted`() = runTest {
        repo.saveShopping(listOf(yogurt(2)))
        val saved = row()

        repo.delete(saved.id)

        assertEquals(listOf(saved.syncId), db.deletedItemDao().observeAll().first().map { it.syncId })
    }

    @Test
    fun `units moved to another date get their own sync id`() = runTest {
        repo.saveShopping(listOf(yogurt(4)))
        val saved = row()

        repo.split(saved.id, 1, jan12.plusDays(3))

        val ids = db.foodItemDao().observeAll().first().map { it.syncId }
        assertEquals(2, ids.toSet().size)
        assertTrue(saved.syncId in ids)
    }

    private val today = LocalDate.of(2026, 12, 18)

    @Test
    fun `opening the only unit marks it opened and brings its date forward`() = runTest {
        repo.saveShopping(listOf(yogurt(1)))
        val id = repo.observeItems().first().single().id

        repo.open(id, 3)

        val item = repo.observeItems().first().single()
        assertEquals(today, item.openedAt)
        assertEquals(today.plusDays(3), item.expiryDate)
        assertEquals(1, item.quantity)
    }

    @Test
    fun `opening never makes the date later than the one on the pack`() = runTest {
        val tomorrow = today.plusDays(1)
        repo.saveShopping(listOf(yogurt(1, date = tomorrow)))
        val id = repo.observeItems().first().single().id

        repo.open(id, 5)

        assertEquals(tomorrow, repo.observeItems().first().single().expiryDate)
    }

    @Test
    fun `opening one of several moves it to a row of its own`() = runTest {
        repo.saveShopping(listOf(yogurt(4)))
        val id = repo.observeItems().first().single().id

        repo.open(id, 3)

        val items = repo.observeItems().first()
        assertEquals(
            listOf(Triple(today.plusDays(3), 1, today), Triple(jan12, 3, null)),
            items.map { Triple(it.expiryDate, it.quantity, it.openedAt) },
        )
        assertEquals(2, db.foodItemDao().observeAll().first().map { it.syncId }.toSet().size)
    }

    @Test
    fun `the days chosen are remembered for the product`() = runTest {
        repo.saveShopping(listOf(yogurt(4), yogurt(1, barcode = null, name = "Tomate frito")))
        val (yogurtId, sauceId) = repo.observeItems().first().let { list -> list.first { it.barcode != null }.id to list.first { it.barcode == null }.id }

        repo.open(yogurtId, 5)
        repo.open(sauceId, 10)

        val stillClosed = repo.observeItems().first().first { it.barcode != null && it.openedAt == null }
        assertEquals(5, repo.openDays(stillClosed.id))
        repo.saveShopping(listOf(yogurt(1, barcode = null, name = "tomate frito ")))
        val newSauce = repo.observeItems().first().first { it.barcode == null && it.openedAt == null }
        assertEquals(10, repo.openDays(newSauce.id))
    }

    @Test
    fun `a product never opened has no days remembered`() = runTest {
        repo.saveShopping(listOf(yogurt(1)))

        assertEquals(null, repo.openDays(repo.observeItems().first().single().id))
    }

    @Test
    fun `a new shopping never adds to an opened pack`() = runTest {
        repo.saveShopping(listOf(yogurt(1)))
        repo.open(repo.observeItems().first().single().id, 3)

        repo.saveShopping(listOf(yogurt(1, date = today.plusDays(3))))

        assertEquals(listOf(1, 1), repo.observeItems().first().map { it.quantity })
    }
}
