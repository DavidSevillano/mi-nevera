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

    private fun item(quantity: Int) = FoodItem(
        id = 1, barcode = null, name = "Huevos L", brand = null, imageUrl = null, packageSize = "12 uds",
        emoji = "🥚", expiryDate = LocalDate.of(2027, 1, 1), dateSource = DateSource.SCANNED,
        location = StorageLocation.FRIDGE, quantity = quantity, addedAt = Instant.EPOCH,
    )

    private fun show(
        quantity: Int,
        onConsume: (Int, ConsumptionOutcome) -> Unit = { _, _ -> },
        onChangeImage: () -> Unit = {},
    ) =
        compose.setContent {
            MiNeveraTheme {
                DetailScreen(
                    state = DetailUiState(original = item(quantity), draft = item(quantity), consumeCount = quantity),
                    today = LocalDate.of(2026, 12, 18),
                    onBack = {}, onNameChange = {}, onDateChange = {}, onLocationChange = {},
                    onQuantityChange = {}, onConsumeCountChange = {}, onSave = {},
                    onConsume = onConsume, onDelete = {}, onChangeImage = onChangeImage,
                )
            }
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
    fun `tapping the picture offers to change it`() {
        var asked = false
        show(quantity = 1, onChangeImage = { asked = true })

        compose.onNodeWithContentDescription("Cambiar imagen").performClick()

        assertTrue(asked)
    }
}
