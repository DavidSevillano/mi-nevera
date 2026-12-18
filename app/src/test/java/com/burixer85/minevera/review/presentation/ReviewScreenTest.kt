package com.burixer85.minevera.review.presentation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.presentation.theme.MiNeveraTheme
import com.burixer85.minevera.scan.domain.Confidence
import com.burixer85.minevera.scan.domain.ScannedItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w393dp-h852dp-xxhdpi")
class ReviewScreenTest {

    @get:Rule val compose = createComposeRule()

    private fun item(id: Long, name: String, quantity: Int, confidence: Confidence = Confidence.HIGH) = ScannedItem(
        tempId = id, barcode = null, name = name, brand = null, imageUrl = null, packageSize = null, emoji = "🛒",
        expiryDate = LocalDate.of(2026, 12, 28), dateSource = DateSource.SCANNED, confidence = confidence,
        location = StorageLocation.FRIDGE, quantity = quantity,
    )

    private fun show(state: ReviewUiState, onSave: () -> Unit = {}) = compose.setContent {
        MiNeveraTheme {
            ReviewScreen(
                state = state, onBack = {}, onName = { _, _ -> }, onDate = { _, _ -> }, onLocation = { _, _ -> },
                onQuantity = { _, _ -> }, onRemove = {}, onSave = onSave,
            )
        }
    }

    @Test
    fun `save button label shows total units`() {
        var saved = false
        show(ReviewUiState(listOf(item(1, "Leche", 2), item(2, "Yogur", 4))), onSave = { saved = true })

        compose.onNodeWithText("Guardar 6 productos").performClick()

        assertEquals(true, saved)
    }

    @Test
    fun `low confidence row asks to check the date`() {
        show(ReviewUiState(listOf(item(1, "Queso curado", 1, Confidence.LOW))))

        compose.onNodeWithText("¿Es esta la fecha?").assertIsDisplayed()
    }
}
