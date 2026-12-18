package com.burixer85.minevera.review.presentation

import app.cash.turbine.test
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.review.domain.LastSaveHolder
import com.burixer85.minevera.scan.domain.Confidence
import com.burixer85.minevera.scan.domain.ScannedItem
import com.burixer85.minevera.scan.domain.ShoppingSessionStore
import com.burixer85.minevera.scan.domain.SessionFile
import com.burixer85.minevera.testing.FakeFoodRepository
import com.burixer85.minevera.testing.FakeShoppingListRepository
import com.burixer85.minevera.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class ReviewViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val start = Instant.parse("2026-12-18T10:00:00Z")
    private val startClock = Clock.fixed(start, ZoneOffset.UTC)
    private val saveClock = Clock.fixed(start.plusSeconds(100), ZoneOffset.UTC)
    private val store = ShoppingSessionStore(startClock, SessionFile(File.createTempFile("session", ".json").apply { delete(); deleteOnExit() })).apply { start() }
    private val repo = FakeFoodRepository(saveClock)
    private val holder = LastSaveHolder()

    private fun scanned(
        name: String,
        expiry: LocalDate,
        quantity: Int = 1,
        confidence: Confidence = Confidence.HIGH,
    ) = ScannedItem(
        tempId = 0, barcode = null, name = name, brand = null, imageUrl = null, packageSize = null,
        emoji = "🛒", expiryDate = expiry, dateSource = DateSource.SCANNED, confidence = confidence,
        location = StorageLocation.FRIDGE, quantity = quantity,
    )

    private val shoppingList = FakeShoppingListRepository()

    private fun viewModel() = ReviewViewModel(store, repo, shoppingList, holder, saveClock)

    @Test
    fun `a picture chosen in review goes with the product`() {
        store.add(scanned("Leche", LocalDate.of(2026, 12, 28)).copy(imageUrl = "https://off/leche.jpg"))
        val tempId = store.items.value.single().tempId

        viewModel().onImage(tempId, imageUrl = null, emoji = "🥛")

        assertNull(store.items.value.single().imageUrl)
        assertEquals("🥛", store.items.value.single().emoji)
    }

    @Test
    fun `low confidence item is flagged for review`() {
        store.add(scanned("Queso curado", LocalDate.of(2027, 3, 3), confidence = Confidence.LOW))
        store.add(scanned("Leche", LocalDate.of(2026, 12, 28)))

        val items = viewModel().state.value.items

        assertTrue(items[0].needsCheck)
        assertFalse(items[1].needsCheck)
    }

    @Test
    fun `editing a flagged date clears the flag`() {
        store.add(scanned("Queso curado", LocalDate.of(2027, 3, 3), confidence = Confidence.LOW))
        val vm = viewModel()
        val id = vm.state.value.items.single().tempId

        vm.onDate(id, LocalDate.of(2027, 3, 30))

        val item = vm.state.value.items.single()
        assertEquals(LocalDate.of(2027, 3, 30), item.expiryDate)
        assertEquals(DateSource.MANUAL, item.dateSource)
        assertEquals(Confidence.HIGH, item.confidence)
        assertFalse(item.needsCheck)
    }

    @Test
    fun `quantity cannot go below one`() {
        store.add(scanned("Leche", LocalDate.of(2026, 12, 28)))
        val vm = viewModel()
        val id = vm.state.value.items.single().tempId

        vm.onQuantity(id, 0)

        assertEquals(1, vm.state.value.items.single().quantity)
    }

    @Test
    fun `item without name blocks saving until it gets one`() {
        store.add(scanned("", LocalDate.of(2026, 12, 28)))
        val vm = viewModel()
        assertFalse(vm.state.value.canSave)

        vm.onName(vm.state.value.items.single().tempId, "Turrón")

        assertTrue(vm.state.value.canSave)
    }

    @Test
    fun `save persists all items, clears session and emits summary`() = runTest {
        store.add(scanned("Leche", LocalDate.of(2026, 12, 28)))
        store.add(scanned("Pollo", LocalDate.of(2026, 12, 20)))
        store.add(scanned("Yogur", LocalDate.of(2027, 1, 12), quantity = 4))
        val vm = viewModel()

        vm.effects.test {
            vm.onSave()
            assertEquals(ReviewEffect.Saved, awaitItem())
        }

        assertEquals(listOf("Leche", "Pollo", "Yogur"), repo.savedShoppings.single().map { it.name })
        assertTrue(store.items.value.isEmpty())
        assertNull(store.startedAt)
        val summary = holder.summary!!
        assertEquals(6, summary.count)
        assertEquals(Duration.ofSeconds(100), summary.duration)
        assertEquals("Pollo", summary.firstExpiring!!.name)
    }

    @Test
    fun `what was bought is taken off the shopping list`() = runTest {
        shoppingList.add("Leche")
        shoppingList.add("Pan")
        store.add(scanned("Leche", LocalDate.of(2026, 12, 28)))
        val vm = viewModel()

        vm.effects.test {
            vm.onSave()
            awaitItem()
        }

        assertEquals(listOf("Pan"), shoppingList.items.value.map { it.name })
    }

    @Test
    fun `remove takes the item out of the session`() {
        store.add(scanned("Leche", LocalDate.of(2026, 12, 28)))
        val vm = viewModel()

        vm.onRemove(vm.state.value.items.single().tempId)

        assertTrue(vm.state.value.items.isEmpty())
        assertFalse(vm.state.value.canSave)
    }

}
