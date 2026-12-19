package com.burixer85.minevera.home.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import org.junit.Assert.assertTrue
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.domain.Urgency
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.presentation.theme.MiNeveraTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class HomeScreenLargeFontTest {

    @get:Rule val compose = createComposeRule()

    private fun row(id: Long, name: String, urgency: Urgency, days: Long) = ItemRow(
        id = id, name = name, emoji = "🥛", imageUrl = null, quantity = 1, location = StorageLocation.FRIDGE,
        urgency = urgency, daysLeft = days, estimated = false, opened = true,
    )

    private fun show(later: List<ItemRow> = emptyList()) = compose.setContent {
        MiNeveraTheme {
            HomeScreen(
                state = HomeUiState(
                    isLoading = false,
                    today = LocalDate.of(2026, 12, 19),
                    eatFirst = listOf(row(1, "Leche vaquera semi", Urgency.TODAY, 1)),
                    thisWeek = listOf(row(2, "Leche Semidesnatada Hacendado", Urgency.THIS_WEEK, 2)),
                    later = later,
                ),
                onFilter = {}, onQuery = {}, onEatOne = {}, onOpenItem = {}, onScan = {}, onLoadSample = null,
                // The microphone beside the scan button takes its room, as in the app.
                voiceButton = { Box(Modifier.size(56.dp)) },
            )
        }
    }

    @Test
    fun `the opened label stays on one line`() {
        show()

        // Unmerged: each row is one clickable node, and its merged text layout would be the name's.
        val tags = compose.onAllNodesWithText("Abierto", useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals(2, tags.size)
        tags.forEach { node ->
            val layouts = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            assertEquals(1, layouts.single().lineCount)
        }
    }

    @Test
    fun `the scan button shows its whole label`() {
        show()

        assertFalse(compose.onNodeWithText("Escanear productos").layout().didOverflowHeight)
    }

    @Test
    fun `the last product can be scrolled clear of the scan button`() {
        show(later = (1..12).map { row(10L + it, "Producto $it", Urgency.LATER, 30L + it).copy(opened = false) })

        // The fridge list comes before the row of filters in the tree.
        val list = compose.onAllNodes(hasScrollToIndexAction())[0]
        list.performScrollToNode(hasText("Producto 12"))
        repeat(3) { list.performTouchInput { swipeUp() } }
        compose.waitForIdle()

        val lastBottom = compose.onNodeWithText("Producto 12").getBoundsInRoot().bottom
        val buttonTop = compose.onNodeWithText("Escanear productos").getBoundsInRoot().top
        assertTrue("last product ends at $lastBottom, the button starts at $buttonTop", lastBottom <= buttonTop)
    }

    private fun SemanticsNodeInteraction.layout(): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        return layouts.single()
    }
}
