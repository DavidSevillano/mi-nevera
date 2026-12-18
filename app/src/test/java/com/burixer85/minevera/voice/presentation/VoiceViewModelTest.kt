package com.burixer85.minevera.voice.presentation

import com.burixer85.minevera.core.domain.model.ConsumptionOutcome
import com.burixer85.minevera.core.domain.model.KnownProduct
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.testing.FakeFoodRepository
import com.burixer85.minevera.testing.FakeShoppingListRepository
import com.burixer85.minevera.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset

class VoiceViewModelTest {

    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val today = LocalDate.of(2026, 12, 18)
    private val clock = Clock.fixed(today.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
    private val repo = FakeFoodRepository(clock)
    private val shoppingList = FakeShoppingListRepository()
    private val viewModel by lazy { VoiceViewModel(repo, shoppingList, clock) }

    private suspend fun plan() = viewModel.state.first { it != null }!!

    @Test
    fun `an add is shown first and saved when confirmed`() = runTest {
        viewModel.onHeard(listOf("añade 4 yogures fecha 12-12-2027"))

        val add = (plan() as VoicePlan.Add).items.single()
        assertEquals("Yogures", add.name)
        assertEquals(4, add.quantity)
        assertEquals(LocalDate.of(2027, 12, 12), add.expiry)
        assertEquals(StorageLocation.FRIDGE, add.location)
        assertTrue(repo.items.value.isEmpty())

        viewModel.confirm()

        val saved = repo.items.first { it.isNotEmpty() }.single()
        assertEquals("Yogures", saved.name)
        assertEquals(4, saved.quantity)
        assertEquals(LocalDate.of(2027, 12, 12), saved.expiryDate)
        assertNull(viewModel.state.value)
    }

    @Test
    fun `an add takes the picture and place of a product saved before`() = runTest {
        repo.knownProducts.value = listOf(
            KnownProduct("841", "Yogur natural", "Hacendado", "file:///yogur.jpg", null, "🥛", StorageLocation.FRIDGE),
        )

        viewModel.onHeard(listOf("añade dos yogures caducan mañana"))

        val add = (plan() as VoicePlan.Add).items.single()
        assertEquals("Yogur natural", add.name)
        assertEquals("file:///yogur.jpg", add.imageUrl)
        assertEquals("🥛", add.emoji)
    }

    @Test
    fun `an add with no date waits for one`() = runTest {
        viewModel.onHeard(listOf("añade pan"))
        assertNull((plan() as VoicePlan.Add).items.single().expiry)

        viewModel.confirm()
        assertTrue(repo.items.value.isEmpty())

        viewModel.onDateChange(0, today.plusDays(3))
        viewModel.confirm()

        assertEquals(today.plusDays(3), repo.items.first { it.isNotEmpty() }.single().expiryDate)
    }

    @Test
    fun `several products are added in one go`() = runTest {
        viewModel.onHeard(listOf("añade leche y dos yogures caducan mañana"))

        assertEquals(listOf("Leche", "Yogures"), (plan() as VoicePlan.Add).items.map { it.name })

        viewModel.confirm()

        assertEquals(
            listOf("Leche" to 1, "Yogures" to 2),
            repo.items.first { it.size == 2 }.map { it.name to it.quantity },
        )
    }

    @Test
    fun `what is said while the list is open is added to it`() = runTest {
        viewModel.onHeard(listOf("añade leche caduca mañana"))
        plan()

        viewModel.onHeard(listOf("añade pan caduca el lunes"))
        viewModel.onHeard(listOf("dos yogures"))

        val items = viewModel.state.first { (it as VoicePlan.Add).items.size == 3 } as VoicePlan.Add
        assertEquals(listOf("Leche" to 1, "Pan" to 1, "Yogures" to 2), items.items.map { it.name to it.quantity })
        assertEquals("dos yogures", items.heard)

        viewModel.onDateChange(2, today.plusDays(5))
        viewModel.confirm()
        assertEquals(3, repo.items.first { it.isNotEmpty() }.size)
    }

    @Test
    fun `taking something out while the list is open takes it off the list`() = runTest {
        viewModel.onHeard(listOf("añade leche y pan caducan mañana"))
        plan()

        viewModel.onHeard(listOf("quita el pan"))

        assertEquals(listOf("Leche"), (viewModel.state.first { (it as VoicePlan.Add).items.size == 1 } as VoicePlan.Add).items.map { it.name })
    }

    @Test
    fun `a product can be dropped before saving`() = runTest {
        viewModel.onHeard(listOf("añade leche y pan caducan mañana"))
        plan()

        viewModel.onRemoveItem(0)
        viewModel.confirm()

        assertEquals(listOf("Pan"), repo.items.first { it.isNotEmpty() }.map { it.name })
    }

    @Test
    fun `saving waits until every product has a date`() = runTest {
        viewModel.onHeard(listOf("añade leche que caduca mañana y pan"))
        plan()

        viewModel.confirm()
        assertTrue(repo.items.value.isEmpty())

        viewModel.onDateChange(1, today.plusDays(2))
        viewModel.confirm()
        assertEquals(2, repo.items.first { it.isNotEmpty() }.size)
    }

    @Test
    fun `taking out several things says which were not found`() = runTest {
        repo.add("Leche", today)

        viewModel.onHeard(listOf("quita la leche y un yogur"))

        val remove = plan() as VoicePlan.Remove
        assertEquals(listOf("Leche"), remove.takes.map { it.item.name })
        assertEquals(listOf("yogur"), remove.missing)
    }

    @Test
    fun `saving takes it off the shopping list`() = runTest {
        shoppingList.add("Leche")

        viewModel.onHeard(listOf("añade leche caduca mañana"))
        plan()
        viewModel.confirm()

        assertTrue(shoppingList.observe().first { it.isEmpty() }.isEmpty())
    }

    @Test
    fun `a remove takes the ones that expire first`() = runTest {
        val later = repo.add("Yogur natural", today.plusDays(10), quantity = 2)
        val sooner = repo.add("Yogur natural", today.plusDays(2), quantity = 2)
        repo.add("Leche", today.plusDays(1))

        viewModel.onHeard(listOf("quita tres yogures"))

        val remove = plan() as VoicePlan.Remove
        assertEquals(listOf(sooner.id to 2, later.id to 1), remove.takes.map { it.item.id to it.quantity })
        assertEquals(ConsumptionOutcome.EATEN, remove.outcome)

        viewModel.confirm()

        assertEquals(
            listOf("Yogur natural" to 1, "Leche" to 1),
            repo.items.first { it.size == 2 }.map { it.name to it.quantity },
        )
        assertEquals(listOf(ConsumptionOutcome.EATEN), repo.events.value.map { it.outcome }.distinct())
    }

    @Test
    fun `a remove can be counted as thrown`() = runTest {
        repo.add("Pollo", today)

        viewModel.onHeard(listOf("quita el pollo"))
        plan()
        viewModel.onOutcomeChange(ConsumptionOutcome.THROWN)
        viewModel.confirm()

        assertEquals(ConsumptionOutcome.THROWN, repo.events.first { it.isNotEmpty() }.single().outcome)
    }

    @Test
    fun `removing something that is not there says so`() = runTest {
        repo.add("Leche", today)

        viewModel.onHeard(listOf("quita un yogur"))

        assertEquals(VoicePlan.NotFound("quita un yogur", "yogur"), plan())
    }

    @Test
    fun `the first sentence that makes sense is used`() = runTest {
        viewModel.onHeard(listOf("a ver de 4 yogures", "añade 4 yogures"))

        assertEquals("añade 4 yogures", plan().heard)
        assertEquals(VoicePlan.NotUnderstood::class, VoiceViewModel(repo, shoppingList, clock).run {
            onHeard(listOf("hola"))
            state.first { it != null }!!::class
        })
    }

    @Test
    fun `dismissing closes it without changes`() = runTest {
        viewModel.onHeard(listOf("añade leche caduca mañana"))
        plan()

        viewModel.dismiss()

        assertNull(viewModel.state.value)
        assertTrue(repo.items.value.isEmpty())
    }
}
