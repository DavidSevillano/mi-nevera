package com.burixer85.minevera.voice.presentation

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.domain.model.ConsumptionOutcome
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.FoodItem
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.presentation.theme.MiNeveraTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class VoiceSheetTest {

    @get:Rule val compose = createComposeRule()

    private val today = LocalDate.of(2026, 12, 18)
    private var confirmed = 0
    private var retried = 0
    private var outcome: ConsumptionOutcome? = null

    private fun add(expiry: LocalDate?) = VoicePlan.Add(
        heard = "añade 4 yogures", name = "Yogures", quantity = 4, expiry = expiry,
        location = StorageLocation.FRIDGE, emoji = "🛒", imageUrl = null, product = null,
    )

    private fun show(plan: VoicePlan) = compose.setContent {
        MiNeveraTheme {
            VoiceSheet(
                plan = plan,
                today = today,
                onNameChange = {},
                onQuantityChange = {},
                onDateChange = {},
                onLocationChange = {},
                onOutcomeChange = { outcome = it },
                onConfirm = { confirmed++ },
                onTryAgain = { retried++ },
                onDismiss = {},
            )
        }
    }

    @Test
    fun `an add shows what was heard and saves`() {
        show(add(LocalDate.of(2027, 12, 12)))

        compose.onNodeWithText("«añade 4 yogures»", substring = true).assertIsDisplayed()
        compose.onNodeWithText("12 dic 2027").assertIsDisplayed()
        compose.onNodeWithText("Guardar").assertIsEnabled().performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(1, confirmed)
    }

    @Test
    fun `an add with no date asks for one before saving`() {
        show(add(null))

        compose.onNodeWithText("Elegir fecha").assertIsDisplayed()
        compose.onNodeWithText("Guardar").assertIsNotEnabled()
    }

    @Test
    fun `a remove lists what comes out and can count it as thrown`() {
        val yogur = FoodItem(
            1, null, "Yogur natural", null, null, null, "🥛", LocalDate.of(2026, 12, 20),
            DateSource.SCANNED, StorageLocation.FRIDGE, 3, Instant.EPOCH,
        )
        show(VoicePlan.Remove("quita dos yogures", listOf(VoicePlan.Take(yogur, 2)), ConsumptionOutcome.EATEN))

        compose.onNodeWithText("Yogur natural").assertIsDisplayed()
        compose.onNodeWithText("×2", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Tirado").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithText("Quitar").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(ConsumptionOutcome.THROWN, outcome)
        assertEquals(1, confirmed)
    }

    @Test
    fun `not understanding offers examples and another try`() {
        show(VoicePlan.NotUnderstood("hola"))

        compose.onNodeWithText("No te he entendido").assertIsDisplayed()
        compose.onNodeWithText("Probar otra vez").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(1, retried)
    }

    @Test
    fun `something that is not in the fridge says so`() {
        show(VoicePlan.NotFound("quita un yogur", "yogur"))

        compose.onNodeWithText("No tienes «yogur» guardado.", substring = true).assertIsDisplayed()
    }

    @Test
    fun `the microphone button says what it does`() {
        compose.setContent { MiNeveraTheme { MicButton(onClick = { confirmed++ }) } }

        compose.onNodeWithContentDescription("Hablar").performClick()

        assertEquals(1, confirmed)
    }
}
