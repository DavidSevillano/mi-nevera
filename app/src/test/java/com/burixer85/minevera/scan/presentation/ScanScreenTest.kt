package com.burixer85.minevera.scan.presentation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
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
class ScanScreenTest {

    @get:Rule val compose = createComposeRule()

    private val today = LocalDate.of(2026, 12, 18)

    private val yogurt = ScannedItem(
        tempId = 5, barcode = "1", name = "Yogur griego natural", brand = null, imageUrl = null, packageSize = null,
        emoji = "🥣", expiryDate = LocalDate.of(2027, 1, 12), dateSource = DateSource.SCANNED,
        confidence = Confidence.HIGH, location = StorageLocation.FRIDGE, quantity = 4,
    )

    private fun current(name: String) = CurrentProduct(
        barcode = "2", name = name, brand = null, imageUrl = null, packageSize = null, emoji = "🛒",
        location = StorageLocation.FRIDGE, loading = false,
    )

    private fun show(
        state: ScanUiState,
        permissionGranted: Boolean = true,
        onPlusOne: () -> Unit = {},
        onCancelProduct: () -> Unit = {},
        onAcceptDetectedDate: () -> Unit = {},
    ) = compose.setContent {
        MiNeveraTheme {
            ScanScreen(
                state = state,
                today = today,
                permissionGranted = permissionGranted,
                canAskPermission = true,
                onRequestPermission = {},
                onOpenSettings = {},
                onClose = {},
                onToggleTorch = {},
                onManualName = {},
                onManualDate = {},
                onFreshPicked = { _, _ -> },
                onManualEntry = { _, _, _ -> },
                onPlusOne = onPlusOne,
                onCancelProduct = onCancelProduct,
                onAcceptDetectedDate = onAcceptDetectedDate,
                onPaused = {},
                onFinish = {},
                cameraContent = {},
            )
        }
    }

    @Test
    fun `date step shows manual date button highlighted after timeout state`() {
        show(ScanUiState(step = ScanStep.DATE, current = current("Leche"), highlightManualDate = true))

        compose.onNodeWithTag("manual-date-highlighted").assertIsDisplayed()
        compose.onNodeWithText("Fecha a mano").assertIsDisplayed()
    }

    @Test
    fun `tray shows session count and finish label`() {
        show(ScanUiState(lastAdded = yogurt, sessionCount = 5, sessionThumbs = listOf("🥛", "🥣")))

        compose.onNodeWithText("Terminar (5)").assertIsDisplayed()
        compose.onNodeWithText("Yogur griego natural ×4").assertIsDisplayed()
    }

    @Test
    fun `plus one button calls onPlusOne`() {
        var plus = 0
        show(ScanUiState(lastAdded = yogurt, sessionCount = 1), onPlusOne = { plus++ })

        compose.onNodeWithContentDescription("Sumar una unidad").performClick()

        assertEquals(1, plus)
    }

    @Test
    fun `denied permission shows explanation and manual add`() {
        show(ScanUiState(), permissionGranted = false)

        compose.onNodeWithText("Permitir cámara").assertIsDisplayed()
        compose.onNodeWithText("Añadir a mano").performClick()

        compose.onNodeWithTag("manual-entry-sheet").assertIsDisplayed()
    }

    @Test
    fun `tapping the detected date uses it`() {
        var accepted = 0
        show(
            ScanUiState(step = ScanStep.DATE, current = current("Leche"), detectedDateText = "10 may 2027"),
            onAcceptDetectedDate = { accepted++ },
        )

        compose.onNodeWithText("10 may 2027", substring = true).performClick()

        assertEquals(1, accepted)
    }

    @Test
    fun `date step lets the user drop the product`() {
        var cancelled = 0
        show(ScanUiState(step = ScanStep.DATE, current = current("Leche")), onCancelProduct = { cancelled++ })

        compose.onNodeWithContentDescription("Descartar este producto").performClick()

        assertEquals(1, cancelled)
    }

    @Test
    fun `empty product name shows what-is-it field`() {
        show(ScanUiState(step = ScanStep.DATE, current = current("")))

        compose.onNodeWithTag("what-is-it").assertIsDisplayed()
    }
}
