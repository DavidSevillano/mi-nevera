package com.burixer85.minevera.shopping.presentation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.presentation.theme.MiNeveraTheme
import com.burixer85.minevera.shopping.domain.ShoppingItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShoppingListScreenTest {

    @get:Rule val compose = createComposeRule()

    private val leche = ShoppingItem("name:leche", "Leche", null, "🛒", null, checked = false)
    private val pan = ShoppingItem("name:pan", "Pan", null, "🛒", null, checked = true)

    private var typed = ""
    private var added = 0
    private var toggled: ShoppingItem? = null
    private var cleared = 0

    private fun show(state: ShoppingListUiState) = compose.setContent {
        MiNeveraTheme {
            ShoppingListScreen(
                state = state,
                onBack = {},
                onDraftChange = { typed = it },
                onAdd = { added++ },
                onToggle = { toggled = it },
                onClearChecked = { cleared++ },
            )
        }
    }

    @Test
    fun `an empty list explains what it is for`() {
        show(ShoppingListUiState())

        compose.onNodeWithText("No tienes nada apuntado").assertIsDisplayed()
    }

    @Test
    fun `typing something and adding it`() {
        show(ShoppingListUiState())

        compose.onNodeWithText("Añadir algo para comprar").performTextInput("Huevos")
        compose.onNodeWithContentDescription("Añadir a la lista").performClick()

        assertEquals("Huevos", typed)
        assertEquals(1, added)
    }

    @Test
    fun `tapping a thing ticks it`() {
        show(ShoppingListUiState(items = listOf(leche, pan)))

        compose.onNodeWithText("Leche").performClick()

        assertEquals(leche, toggled)
    }

    @Test
    fun `ticked things can be cleared at once`() {
        show(ShoppingListUiState(items = listOf(leche, pan)))

        compose.onNodeWithText("Quitar los tachados (1)").performClick()

        assertEquals(1, cleared)
    }
}
