package com.burixer85.minevera.shopping.presentation

import com.burixer85.minevera.testing.FakeShoppingListRepository
import com.burixer85.minevera.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ShoppingListViewModelTest {

    @get:Rule val mainDispatcherRule = MainDispatcherRule()

    private val list = FakeShoppingListRepository()
    private val viewModel by lazy { ShoppingListViewModel(list) }

    @Test
    fun `what is typed is added and the box is emptied`() = runTest {
        viewModel.onDraftChange("Leche")
        viewModel.onAdd()

        assertEquals(listOf("Leche"), viewModel.state.first { it.items.isNotEmpty() }.items.map { it.name })
        assertEquals("", viewModel.state.value.draft)
    }

    @Test
    fun `ticking and clearing what was bought`() = runTest {
        list.add("Leche")
        list.add("Pan")
        val leche = viewModel.state.first { it.items.size == 2 }.items.first()

        viewModel.onToggle(leche)
        assertEquals(1, viewModel.state.first { it.checkedCount == 1 }.pending)

        viewModel.onClearChecked()

        assertEquals(listOf("Pan"), viewModel.state.first { it.items.size == 1 }.items.map { it.name })
    }
}
