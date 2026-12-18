package com.burixer85.minevera.scan.domain

import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.StorageLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class ShoppingSessionStoreTest {

    private val now = Instant.parse("2026-12-18T10:00:00Z")
    private val store = ShoppingSessionStore(Clock.fixed(now, ZoneOffset.UTC))

    private fun scanned(name: String, quantity: Int = 1) = ScannedItem(
        tempId = 0, barcode = null, name = name, brand = null, imageUrl = null, packageSize = null,
        emoji = "🛒", expiryDate = LocalDate.of(2026, 12, 25), dateSource = DateSource.SCANNED,
        confidence = Confidence.HIGH, location = StorageLocation.FRIDGE, quantity = quantity,
    )

    @Test
    fun `start resets the list and marks the start time`() {
        store.add(scanned("Leche"))

        store.start()

        assertTrue(store.items.value.isEmpty())
        assertEquals(now, store.startedAt)
    }

    @Test
    fun `add assigns increasing temp ids`() {
        store.start()
        store.add(scanned("Leche"))
        store.add(scanned("Pan"))

        val ids = store.items.value.map { it.tempId }
        assertEquals(2, ids.distinct().size)
        assertTrue(ids[1] > ids[0])
    }

    @Test
    fun `increment last adds one unit to the last item`() {
        store.start()
        store.add(scanned("Leche"))
        store.add(scanned("Yogur", quantity = 2))

        store.incrementLast()

        assertEquals(listOf(1, 3), store.items.value.map { it.quantity })
    }

    @Test
    fun `increment last on empty session does nothing`() {
        store.start()

        store.incrementLast()

        assertTrue(store.items.value.isEmpty())
    }

    @Test
    fun `update and remove act on the item with that temp id`() {
        store.start()
        store.add(scanned("Leche"))
        store.add(scanned("Pan"))
        val (leche, pan) = store.items.value

        store.update(leche.copy(name = "Leche sin lactosa"))
        store.remove(pan.tempId)

        assertEquals(listOf("Leche sin lactosa"), store.items.value.map { it.name })
    }

    @Test
    fun `clear empties the session and forgets the start time`() {
        store.start()
        store.add(scanned("Leche"))

        store.clear()

        assertTrue(store.items.value.isEmpty())
        assertNull(store.startedAt)
    }

    @Test
    fun `to new food item keeps every field`() {
        val item = scanned("Leche", quantity = 3).copy(barcode = "8410", brand = "Pascual", packageSize = "1 L")

        val new = item.toNewFoodItem()

        assertEquals("8410", new.barcode)
        assertEquals("Leche", new.name)
        assertEquals("Pascual", new.brand)
        assertEquals("1 L", new.packageSize)
        assertEquals(item.expiryDate, new.expiryDate)
        assertEquals(DateSource.SCANNED, new.dateSource)
        assertEquals(3, new.quantity)
    }
}
