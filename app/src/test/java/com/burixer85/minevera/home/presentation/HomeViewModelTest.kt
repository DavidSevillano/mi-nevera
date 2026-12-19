package com.burixer85.minevera.home.presentation

import app.cash.turbine.test
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.testing.FakeFoodRepository
import com.burixer85.minevera.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class HomeViewModelTest {

    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val clock = Clock.fixed(Instant.parse("2026-12-18T10:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 12, 18)
    private val repo = FakeFoodRepository(clock)

    private fun viewModel() = HomeViewModel(repo, clock)

    private suspend fun HomeViewModel.loaded() = state.first { !it.isLoading }

    @Test
    fun `splits items into eat-first, this-week and later`() = runTest {
        repo.add("Leche", today)
        repo.add("Pollo", today.plusDays(1))
        repo.add("Yogur", today.plusDays(3))
        repo.add("Huevos", today.plusDays(14))

        val state = viewModel().loaded()

        assertEquals(listOf("Leche", "Pollo"), state.eatFirst.map { it.name })
        assertEquals(listOf("Yogur"), state.thisWeek.map { it.name })
        assertEquals(listOf("Huevos"), state.later.map { it.name })
        assertFalse(state.isEmpty)
    }

    @Test
    fun `the summary counts what needs eating across the whole fridge`() = runTest {
        repo.add("Queso", today.minusDays(1), StorageLocation.FRIDGE)
        repo.add("Yogur", today.plusDays(3), StorageLocation.FRIDGE)
        repo.add("Pan", today.plusDays(5), StorageLocation.PANTRY)
        repo.add("Pizza", today.plusDays(90), StorageLocation.FREEZER)
        val viewModel = viewModel()

        viewModel.onFilter(LocationFilter.FREEZER)
        val state = viewModel.state.first { !it.isLoading && it.filter == LocationFilter.FREEZER }

        assertEquals(HomeSummary(eatNow = 1, thisWeek = 2), state.summary)
    }

    @Test
    fun `expired items appear first in eat-first with negative days`() = runTest {
        repo.add("Leche", today)
        repo.add("Queso", today.minusDays(2))

        val state = viewModel().loaded()

        assertEquals(listOf("Queso", "Leche"), state.eatFirst.map { it.name })
        assertEquals(-2L, state.eatFirst.first().daysLeft)
    }

    @Test
    fun `filter by freezer keeps counts for every location`() = runTest {
        repo.add("Leche", today, StorageLocation.FRIDGE)
        repo.add("Pizza", today.plusDays(90), StorageLocation.FREEZER)
        repo.add("Pan", today.plusDays(2), StorageLocation.PANTRY)
        val viewModel = viewModel()

        viewModel.onFilter(LocationFilter.FREEZER)
        val state = viewModel.state.first { !it.isLoading && it.filter == LocationFilter.FREEZER }

        assertEquals(listOf("Pizza"), (state.eatFirst + state.thisWeek + state.later).map { it.name })
        assertEquals(
            mapOf(
                LocationFilter.ALL to 3, LocationFilter.FRIDGE to 1,
                LocationFilter.FREEZER to 1, LocationFilter.PANTRY to 1,
            ),
            state.counts,
        )
    }

    @Test
    fun `query filters by name ignoring case and accents`() = runTest {
        repo.add("Plátanos", today.plusDays(4))
        repo.add("Leche", today.plusDays(4))
        val viewModel = viewModel()

        viewModel.onQuery("platano")
        val state = viewModel.state.first { !it.isLoading && it.query == "platano" }

        assertEquals(listOf("Plátanos"), state.thisWeek.map { it.name })
        assertEquals(2, state.counts[LocationFilter.ALL])
    }

    @Test
    fun `eat one consumes a single unit`() = runTest {
        val yogurt = repo.add("Yogur", today.plusDays(3), quantity = 4)
        val viewModel = viewModel()
        viewModel.loaded()

        viewModel.onEatOne(yogurt.id)

        assertEquals(3, viewModel.state.first { it.thisWeek.firstOrNull()?.quantity == 3 }.thisWeek.single().quantity)
    }

    @Test
    fun `empty fridge sets isEmpty`() = runTest {
        assertTrue(viewModel().loaded().isEmpty)
    }

    @Test
    fun `item disappears after its last unit is eaten`() = runTest {
        val milk = repo.add("Leche", today)
        val viewModel = viewModel()

        viewModel.state.test {
            assertEquals(listOf("Leche"), expectMostRecentItem().eatFirst.map { it.name })

            viewModel.onEatOne(milk.id)

            val after = awaitItem()
            assertTrue(after.eatFirst.isEmpty())
            assertTrue(after.isEmpty)
        }
    }

    @Test
    fun `an opened pack is marked as opened`() = runTest {
        val sauce = repo.add("Tomate frito", today.plusDays(3))
        repo.add("Yogur", today.plusDays(4))
        repo.update(sauce.copy(openedAt = today))

        val state = viewModel().loaded()

        assertEquals(listOf(true, false), state.thisWeek.map { it.opened })
    }
}
