package com.burixer85.minevera.home.presentation

import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.domain.Urgency
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.presentation.theme.MiNeveraTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    @get:Rule val compose = createComposeRule()

    private val today = LocalDate.of(2026, 12, 18)

    private fun row(id: Long, name: String, urgency: Urgency, days: Long, quantity: Int = 1) = ItemRow(
        id = id, name = name, emoji = "🥛", imageUrl = null, quantity = quantity,
        location = StorageLocation.FRIDGE, urgency = urgency, daysLeft = days, estimated = false,
    )

    private val state = HomeUiState(
        isLoading = false,
        today = today,
        eatFirst = listOf(row(1, "Leche entera", Urgency.TODAY, 0)),
        thisWeek = listOf(row(2, "Yogur griego", Urgency.THIS_WEEK, 3, quantity = 4)),
    )

    private fun show(
        state: HomeUiState,
        onEatOne: (Long) -> Unit = {},
        onScan: () -> Unit = {},
    ) = compose.setContent {
        MiNeveraTheme {
            HomeScreen(
                state = state, onFilter = {}, onQuery = {}, onEatOne = onEatOne,
                onOpenItem = {}, onScan = onScan, onLoadSample = null,
            )
        }
    }

    @Test
    fun `the summary says what expires soon`() {
        show(state.copy(summary = HomeSummary(eatNow = 0, thisWeek = 2)))
        compose.onNodeWithText("2 productos caducan esta semana").assertIsDisplayed()
    }

    @Test
    fun `the summary says when nothing expires soon`() {
        show(state.copy(summary = HomeSummary()))
        compose.onNodeWithText("Nada caduca esta semana").assertIsDisplayed()
    }

    @Test
    fun `a row says how long is left and the date`() {
        show(state.copy(later = listOf(row(3, "Panettone chocolate", Urgency.LATER, 143))))

        compose.onNodeWithText("Quedan 3 días").assertIsDisplayed()
        compose.onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("10 may"))
        compose.onNodeWithText("Quedan 5 meses").assertIsDisplayed()
        compose.onNodeWithText("10 may").assertIsDisplayed()
    }

    @Test
    fun `shows eat-first card with expiring items`() {
        show(state)

        compose.onNodeWithText("Come esto primero").assertIsDisplayed()
        compose.onNodeWithText("Leche entera").assertIsDisplayed()
        compose.onNodeWithText("Caduca hoy").assertIsDisplayed()
    }

    @Test
    fun `tapping check calls onEatOne with the item id`() {
        var eaten: Long? = null
        show(state, onEatOne = { eaten = it })

        compose.onNodeWithContentDescription("Marcar como gastado").performClick()

        assertEquals(1L, eaten)
    }

    @Test
    fun `shows quantity suffix for multiple units`() {
        show(state)

        compose.onNodeWithText("Yogur griego ×4").assertIsDisplayed()
    }

    @Test
    fun `empty state shows guidance and scan button`() {
        show(HomeUiState(isLoading = false, today = today, isEmpty = true))

        compose.onNodeWithText("Tu nevera está vacía").assertIsDisplayed()
        compose.onNodeWithText("Escanear productos").assertIsDisplayed()
    }

    @Test
    fun `scan button calls onScan`() {
        var scanned = false
        show(state, onScan = { scanned = true })

        compose.onNodeWithText("Escanear productos").performClick()

        assertTrue(scanned)
    }

    @Test
    fun `an opened pack says so in the list`() {
        show(state.copy(thisWeek = listOf(row(2, "Tomate frito", Urgency.THIS_WEEK, 3).copy(opened = true))))

        compose.onNodeWithText("Abierto").assertIsDisplayed()
    }

    @Test
    fun `an opened pack to eat first says so too`() {
        show(state.copy(eatFirst = listOf(row(1, "Tomate frito", Urgency.TODAY, 0).copy(opened = true)), thisWeek = emptyList()))

        compose.onNodeWithText("Abierto").assertIsDisplayed()
    }
}
