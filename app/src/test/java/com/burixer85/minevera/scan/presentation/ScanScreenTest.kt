package com.burixer85.minevera.scan.presentation

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.KnownProduct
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

    private fun known(name: String, barcode: String) = KnownProduct(
        barcode = barcode, name = name, brand = "MERCADONA", imageUrl = null, packageSize = null, emoji = "🛒",
        location = StorageLocation.FRIDGE,
    )

    private fun current(name: String) = CurrentProduct(
        barcode = "2", name = name, brand = null, imageUrl = null, packageSize = null, emoji = "🛒",
        location = StorageLocation.FRIDGE, loading = false,
    )

    private fun show(
        state: ScanUiState,
        permissionGranted: Boolean = true,
        onPlusOne: () -> Unit = {},
        onOtherDate: () -> Unit = {},
        onGoOnWithLastTime: () -> Unit = {},
        onStartOver: () -> Unit = {},
        onCancelProduct: () -> Unit = {},
        onAcceptDetectedDate: () -> Unit = {},
        onKnownProductPicked: (KnownProduct) -> Unit = {},
        onChangeLastDate: (LocalDate) -> Unit = {},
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
                onOtherDate = onOtherDate,
                onGoOnWithLastTime = onGoOnWithLastTime,
                onStartOver = onStartOver,
                onCancelProduct = onCancelProduct,
                onAcceptDetectedDate = onAcceptDetectedDate,
                onKnownProductPicked = onKnownProductPicked,
                onChangeLastDate = onChangeLastDate,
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
        compose.onNodeWithText("Yogur griego natural").assertIsDisplayed()
        compose.onNodeWithText("×4").assertIsDisplayed()
    }

    @Test
    fun `a long name never hides how many there are`() {
        val nuggets = yogurt.copy(name = "Nuggets de pollo empanados congelados ultracongelados", quantity = 2)
        show(ScanUiState(lastAdded = nuggets, sessionCount = 1))

        compose.onNodeWithText("×2").assertIsDisplayed()
    }

    @Test
    fun `a single unit shows no count`() {
        show(ScanUiState(lastAdded = yogurt.copy(quantity = 1), sessionCount = 1))

        compose.onAllNodesWithText("×1").assertCountEquals(0)
    }

    @Test
    fun `the date of the last product can be tapped to change it`() {
        show(ScanUiState(lastAdded = yogurt, sessionCount = 1))

        compose.onNodeWithContentDescription("Cambiar la fecha").performClick()

        compose.onNodeWithText("Aceptar").assertIsDisplayed()
    }

    @Test
    fun `plus one button calls onPlusOne`() {
        var plus = 0
        show(ScanUiState(lastAdded = yogurt, sessionCount = 1), onPlusOne = { plus++ })

        compose.onNodeWithContentDescription("Sumar una unidad").performClick()

        assertEquals(1, plus)
    }

    @Test
    fun `products left from last time offer to go on or start over`() {
        var startedOver = 0
        show(ScanUiState(leftFromLastTime = 3, sessionCount = 3), onStartOver = { startedOver++ })

        compose.onNodeWithText("Tienes 3 productos sin guardar").assertIsDisplayed()
        compose.onNodeWithText("Seguir con ellos").assertIsDisplayed()
        compose.onNodeWithText("Empezar de cero").performClick()

        assertEquals(1, startedOver)
    }

    @Test
    fun `nothing left from last time asks nothing`() {
        show(ScanUiState())

        compose.onNodeWithText("Empezar de cero").assertDoesNotExist()
    }

    @Test
    fun `other date button calls onOtherDate`() {
        var other = 0
        show(ScanUiState(lastAdded = yogurt, sessionCount = 1), onOtherDate = { other++ })

        compose.onNodeWithText("Otra fecha").performClick()

        assertEquals(1, other)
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

    @Test
    fun `picking from my products hands the product over`() {
        var picked: KnownProduct? = null
        val panettone = known("Panettone chocolate", "8402001013447")
        show(ScanUiState(knownProducts = listOf(panettone)), onKnownProductPicked = { picked = it })

        compose.onNodeWithText("Elegir de mis productos").performClick()
        // Robolectric does not deliver injected touches inside a bottom sheet, so the row is clicked through
        // its accessibility action, which runs the same onClick.
        compose.onNodeWithText("Panettone chocolate").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(panettone, picked)
    }

    @Test
    fun `my products can be searched`() {
        show(ScanUiState(knownProducts = listOf(known("Panettone chocolate", "1"), known("Leche entera", "2"))))

        compose.onNodeWithText("Elegir de mis productos").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("pane")

        compose.onNodeWithText("Panettone chocolate").assertIsDisplayed()
        compose.onAllNodesWithText("Leche entera").assertCountEquals(0)
    }

    @Test
    fun `no my products button before anything was saved`() {
        show(ScanUiState())

        compose.onAllNodesWithText("Elegir de mis productos").assertCountEquals(0)
    }
}
