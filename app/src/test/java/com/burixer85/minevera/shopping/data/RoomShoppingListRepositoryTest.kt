package com.burixer85.minevera.shopping.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.data.local.AppDatabase
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.NewFoodItem
import com.burixer85.minevera.core.domain.model.StorageLocation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class RoomShoppingListRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var list: RoomShoppingListRepository
    private val clock = Clock.fixed(Instant.parse("2026-12-18T10:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        list = RoomShoppingListRepository(db.shoppingListDao(), clock)
    }

    @After
    fun tearDown() = db.close()

    private suspend fun names() = list.observe().first().map { it.name }

    private fun bought(name: String, barcode: String? = null) = NewFoodItem(
        barcode = barcode, name = name, brand = null, imageUrl = null, packageSize = null, emoji = "🛒",
        expiryDate = LocalDate.of(2027, 1, 1), dateSource = DateSource.MANUAL, location = StorageLocation.FRIDGE,
        quantity = 1,
    )

    @Test
    fun `things are listed in the order they were added`() = runTest {
        list.add("Leche")
        list.add("Pan")

        assertEquals(listOf("Leche", "Pan"), names())
    }

    @Test
    fun `the same thing is not added twice`() = runTest {
        list.add("Leche")
        list.add(" leche ")
        list.add("Leche entera", barcode = "8410000000017")
        list.add("Leche entera", barcode = "8410000000017")

        assertEquals(listOf("Leche", "Leche entera"), names())
    }

    @Test
    fun `ticked things go to the end and can be cleared`() = runTest {
        list.add("Leche")
        list.add("Pan")
        list.setChecked(list.observe().first().first().key, true)

        assertEquals(listOf("Pan", "Leche"), names())

        list.removeChecked()

        assertEquals(listOf("Pan"), names())
    }

    @Test
    fun `saving what was bought takes it off the list`() = runTest {
        list.add("Leche")
        list.add("Panettone chocolate", barcode = "8402001013447")
        list.add("Pan")

        list.removeBought(listOf(bought("leche"), bought("Panettone", barcode = "8402001013447")))

        assertEquals(listOf("Pan"), names())
    }

    @Test
    fun `a blank name is not added`() = runTest {
        list.add("   ")

        assertEquals(emptyList<String>(), names())
    }
}
