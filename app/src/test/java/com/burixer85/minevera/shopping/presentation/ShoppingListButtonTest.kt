package com.burixer85.minevera.shopping.presentation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.presentation.theme.MiNeveraTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShoppingListButtonTest {

    @get:Rule val compose = createComposeRule()

    @Test
    fun `the cart shows how many things are left to buy and opens the list`() {
        var opened = 0
        compose.setContent { MiNeveraTheme { ShoppingListButton(pending = 3, onClick = { opened++ }) } }

        compose.onNodeWithText("3").assertIsDisplayed()
        compose.onNodeWithContentDescription("Lista de la compra").performClick()

        assertEquals(1, opened)
    }

    @Test
    fun `nothing left to buy shows no number`() {
        compose.setContent { MiNeveraTheme { ShoppingListButton(pending = 0, onClick = {}) } }

        compose.onNodeWithText("0").assertDoesNotExist()
    }
}
