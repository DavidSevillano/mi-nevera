package com.burixer85.minevera.detail.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.burixer85.minevera.core.domain.model.ConsumptionOutcome
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.MonthlyStats
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.testing.FakeFoodRepository
import com.burixer85.minevera.testing.FakeShoppingListRepository
import com.burixer85.minevera.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class DetailViewModelTest {

    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val clock = Clock.fixed(Instant.parse("2026-12-18T10:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 12, 18)
    private val repo = FakeFoodRepository(clock)

    private val shoppingList = FakeShoppingListRepository()

    private fun viewModel(id: Long) = DetailViewModel(SavedStateHandle(mapOf("id" to id)), repo, shoppingList)

    private suspend fun DetailViewModel.loaded() = state.first { it.draft != null }

    @Test
    fun `the product can be put on the shopping list`() = runTest {
        val item = repo.add("Yogur", today.plusDays(3))
        val viewModel = viewModel(item.id)
        viewModel.loaded()

        viewModel.addToShoppingList()

        assertEquals(listOf("Yogur"), shoppingList.items.value.map { it.name })
        assertTrue(viewModel.state.first { it.onShoppingList }.onShoppingList)
    }

    @Test
    fun `save persists edited name, date and location`() = runTest {
        val item = repo.add("Yogur", today.plusDays(3))
        val viewModel = viewModel(item.id)
        viewModel.loaded()

        viewModel.closeEvents.test {
            viewModel.onNameChange("Yogur natural")
            viewModel.onDateChange(today.plusDays(10))
            viewModel.onLocationChange(StorageLocation.FREEZER)
            viewModel.save()
            awaitItem()
        }

        val stored = repo.items.value.single()
        assertEquals("Yogur natural", stored.name)
        assertEquals(today.plusDays(10), stored.expiryDate)
        assertEquals(DateSource.MANUAL, stored.dateSource)
        assertEquals(StorageLocation.FREEZER, stored.location)
    }

    @Test
    fun `a new picture is saved with the product`() = runTest {
        val item = repo.add("Yogur", today.plusDays(3))
        val viewModel = viewModel(item.id)
        viewModel.loaded()

        viewModel.closeEvents.test {
            viewModel.onImageChange("file:///mine.jpg", "🥣")
            assertTrue(viewModel.state.value.hasChanges)
            viewModel.save()
            awaitItem()
        }

        assertEquals("file:///mine.jpg", repo.items.value.single().imageUrl)
        assertEquals("🥣", repo.items.value.single().emoji)
    }

    @Test
    fun `consume all as thrown records thrown units and closes`() = runTest {
        val item = repo.add("Pollo", today, quantity = 2)
        val viewModel = viewModel(item.id)
        viewModel.loaded()

        viewModel.closeEvents.test {
            viewModel.consume(2, ConsumptionOutcome.THROWN)
            awaitItem()
        }

        assertTrue(repo.items.value.isEmpty())
        assertEquals(MonthlyStats(saved = 0, thrown = 2), repo.observeMonthlyStats(YearMonth.of(2026, 12)).first())
    }

    @Test
    fun `consume two of six as eaten leaves four`() = runTest {
        val item = repo.add("Huevos", today.plusDays(14), quantity = 6)
        val viewModel = viewModel(item.id)
        viewModel.loaded()

        viewModel.closeEvents.test {
            viewModel.consume(2, ConsumptionOutcome.EATEN)
            awaitItem()
        }

        assertEquals(4, repo.items.value.single().quantity)
    }

    @Test
    fun `splitting moves units to another date and closes`() = runTest {
        val item = repo.add("Yogur", today.plusDays(5), quantity = 4)
        val viewModel = viewModel(item.id)
        viewModel.loaded()

        viewModel.closeEvents.test {
            viewModel.split(1, today.plusDays(9))
            awaitItem()
        }

        assertEquals(
            listOf(today.plusDays(5) to 3, today.plusDays(9) to 1),
            repo.items.value.map { it.expiryDate to it.quantity },
        )
    }

    @Test
    fun `delete closes without recording consumption`() = runTest {
        val item = repo.add("Leche", today)
        val viewModel = viewModel(item.id)
        viewModel.loaded()

        viewModel.closeEvents.test {
            viewModel.delete()
            awaitItem()
        }

        assertTrue(repo.items.value.isEmpty())
        assertTrue(repo.events.value.isEmpty())
    }

    @Test
    fun `quantity cannot go below one`() = runTest {
        val item = repo.add("Leche", today, quantity = 1)
        val viewModel = viewModel(item.id)
        viewModel.loaded()

        viewModel.onQuantityChange(0)

        assertEquals(1, viewModel.state.value.draft!!.quantity)
    }

    @Test
    fun `opening starts at the days remembered for the product`() = runTest {
        val item = repo.add("Tomate frito", today.plusDays(90))
        repo.rememberedOpenDays[item.id] = 7

        assertEquals(7, viewModel(item.id).state.first { it.draft != null && it.openDays == 7 }.openDays)
    }

    @Test
    fun `a product never opened starts at three days`() = runTest {
        val item = repo.add("Tomate frito", today.plusDays(90))

        assertEquals(3, viewModel(item.id).loaded().openDays)
    }

    @Test
    fun `opening a pack saves the days and closes the card`() = runTest {
        val item = repo.add("Tomate frito", today.plusDays(90))
        val viewModel = viewModel(item.id)
        viewModel.loaded()

        viewModel.closeEvents.test {
            viewModel.open(5)
            awaitItem()
        }

        assertEquals(listOf(item.id to 5), repo.opened)
    }
}
