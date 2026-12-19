package com.burixer85.minevera.detail.presentation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.domain.model.ConsumptionOutcome
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.FoodItem
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.presentation.theme.MiNeveraTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class DetailScreenTest {

    @get:Rule val compose = createComposeRule()

    private fun item(quantity: Int, openedAt: LocalDate? = null) = FoodItem(
        id = 1, barcode = null, name = "Huevos L", brand = null, imageUrl = null, packageSize = "12 uds",
        emoji = "🥚", expiryDate = LocalDate.of(2027, 1, 1), dateSource = DateSource.SCANNED,
        location = StorageLocation.FRIDGE, quantity = quantity, addedAt = Instant.EPOCH, openedAt = openedAt,
    )

    private fun show(
        quantity: Int,
        onConsume: (Int, ConsumptionOutcome) -> Unit = { _, _ -> },
        onChangeImage: () -> Unit = {},
        onSplit: (Int, LocalDate) -> Unit = { _, _ -> },
        onShoppingList: Boolean = false,
        onAddToShoppingList: () -> Unit = {},
        openedAt: LocalDate? = null,
        openDays: Int = 3,
        onOpen: (Int) -> Unit = {},
    ) =
        compose.setContent {
            MiNeveraTheme {
                DetailScreen(
                    state = DetailUiState(
                        original = item(quantity, openedAt), draft = item(quantity, openedAt), consumeCount = quantity,
                        onShoppingList = onShoppingList, openDays = openDays,
                    ),
                    today = LocalDate.of(2026, 12, 18),
                    onBack = {}, onNameChange = {}, onDateChange = {}, onLocationChange = {},
                    onQuantityChange = {}, onConsumeCountChange = {}, onSave = {},
                    onConsume = onConsume, onDelete = {}, onChangeImage = onChangeImage, onSplit = onSplit,
                    onAddToShoppingList = onAddToShoppingList, onOpen = onOpen,
                )
            }
        }

    @Test
    fun `the product can be put on the shopping list`() {
        var added = 0
        show(quantity = 1, onAddToShoppingList = { added++ })

        compose.onNodeWithText("Añadir a la lista de la compra").performScrollTo().performClick()

        assertEquals(1, added)
    }

    @Test
    fun `a product already on the list says so`() {
        show(quantity = 1, onShoppingList = true)

        compose.onNodeWithText("En tu lista de la compra").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Añadir a la lista de la compra").assertDoesNotExist()
    }

    @Test
    fun `screen shows unit selector only when quantity greater than one`() {
        show(quantity = 1)
        compose.onNodeWithTag("consume-count").assertDoesNotExist()
    }

    @Test
    fun `unit selector is shown for several units`() {
        show(quantity = 6)
        compose.onNodeWithTag("consume-count").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `eaten button consumes the selected units`() {
        var consumed: Pair<Int, ConsumptionOutcome>? = null
        show(quantity = 6, onConsume = { n, outcome -> consumed = n to outcome })

        compose.onNodeWithText("Gastado").performScrollTo().performClick()

        assertEquals(6 to ConsumptionOutcome.EATEN, consumed)
    }

    @Test
    fun `a single unit cannot be split`() {
        show(quantity = 1)
        compose.onNodeWithText("Separar con otra fecha").assertDoesNotExist()
    }

    @Test
    fun `split asks how many units and then their date`() {
        var split: Pair<Int, LocalDate>? = null
        show(quantity = 4, onSplit = { n, date -> split = n to date })

        compose.onNodeWithText("Separar con otra fecha").performScrollTo().performClick()
        compose.onNodeWithText("¿Cuántas tienen otra fecha?").assertIsDisplayed()
        compose.onNodeWithText("Elegir la fecha").performClick()
        compose.onNodeWithText("Aceptar").performClick()

        assertEquals(1 to LocalDate.of(2027, 1, 1), split)
    }

    @Test
    fun `tapping the picture offers to change it`() {
        var asked = false
        show(quantity = 1, onChangeImage = { asked = true })

        compose.onNodeWithContentDescription("Cambiar imagen").performClick()

        assertTrue(asked)
    }

    @Test
    fun `a closed pack can be marked as opened with the days it lasts`() {
        var opened: Int? = null
        show(quantity = 1, openDays = 4, onOpen = { opened = it })

        compose.onNodeWithText("Lo he abierto").performScrollTo().performClick()
        compose.onNodeWithText("¿Cuántos días dura abierto?").assertIsDisplayed()
        compose.onNodeWithText("4").assertIsDisplayed()
        compose.onNodeWithContentDescription("Un día más").performClick()
        compose.onNodeWithText("Guardar").performClick()

        assertEquals(5, opened)
    }

    @Test
    fun `an opened pack says when it was opened`() {
        show(quantity = 1, openedAt = LocalDate.of(2026, 12, 15))

        compose.onNodeWithText("Abierto el 15 dic").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Lo he abierto").assertDoesNotExist()
    }
}
