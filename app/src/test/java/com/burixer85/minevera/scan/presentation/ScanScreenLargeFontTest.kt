package com.burixer85.minevera.scan.presentation

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.KnownProduct
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.presentation.theme.MiNeveraTheme
import com.burixer85.minevera.scan.domain.Confidence
import com.burixer85.minevera.scan.domain.ScannedItem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/** A 360 x 800 dp phone less its status and navigation bars, with the font at 135 %, as some users have it. */
@RunWith(AndroidJUnit4::class)
// Real text measuring: the default graphics mode gives text a made-up width.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h716dp-xxhdpi", fontScale = 1.35f)
class ScanScreenLargeFontTest {

    @get:Rule val compose = createComposeRule()

    private val lentils = ScannedItem(
        tempId = 1, barcode = null, name = "Lentejas", brand = null, imageUrl = null, packageSize = null,
        emoji = "🥡", expiryDate = LocalDate.of(2026, 12, 22), dateSource = DateSource.ESTIMATED,
        confidence = Confidence.HIGH, location = StorageLocation.FRIDGE, quantity = 2,
    )

    private fun show() = compose.setContent {
        MiNeveraTheme {
            ScanScreen(
                state = ScanUiState(
                    lastAdded = lentils, sessionThumbs = listOf("🥛", "🥡"), sessionCount = 2,
                    knownProducts = listOf(
                        KnownProduct(null, "Lentejas", null, null, null, "🥡", StorageLocation.FRIDGE, usualDays = 4),
                    ),
                ),
                today = LocalDate.of(2026, 12, 18),
                permissionGranted = true,
                canAskPermission = true,
                onRequestPermission = {}, onOpenSettings = {}, onClose = {}, onToggleTorch = {}, onManualName = {},
                onManualDate = {}, onManualEntry = { _, _, _ -> }, onPlusOne = {}, onMinusOne = {}, onOtherDate = {},
                onGoOnWithLastTime = {}, onStartOver = {}, onCancelProduct = {}, onAcceptDetectedDate = {},
                onKnownProductPicked = {}, onChangeLastDate = {}, onOwnProductPicked = {}, onCreateProduct = {},
                imagePicker = { _, _, _, _, _ -> }, onPaused = {}, onFinish = {}, cameraContent = {},
            )
        }
    }

    @Test
    fun `the last product's name is not cut by its buttons`() {
        show()

        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("Lentejas").performSemanticsActionResult { layouts += it }

        assertFalse(layouts.single().isCut())
    }

    @Test
    fun `the whole tray fits on the screen`() {
        show()

        val screenBottom: Dp = compose.onRoot().getBoundsInRoot().bottom
        val finishBottom: Dp = compose.onNodeWithText("Terminar (2)").getBoundsInRoot().bottom
        assertTrue("Terminar ends at $finishBottom, the screen at $screenBottom", finishBottom <= screenBottom)
        // Squeezed for room, a button cuts its own text.
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("Terminar (2)").performSemanticsActionResult { layouts += it }
        compose.onNodeWithText("Sin código").performSemanticsActionResult { layouts += it }
        assertFalse(layouts.any { it.isCut() })
    }

    /** Shortened with an ellipsis, or taller than the room it was given. */
    private fun TextLayoutResult.isCut() = didOverflowHeight || isLineEllipsized(lineCount - 1)

    private fun androidx.compose.ui.test.SemanticsNodeInteraction.performSemanticsActionResult(
        collect: (TextLayoutResult) -> Unit,
    ) {
        val node = fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        results.forEach(collect)
    }
}
