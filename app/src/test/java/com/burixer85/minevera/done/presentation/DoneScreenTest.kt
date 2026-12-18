package com.burixer85.minevera.done.presentation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.domain.model.MonthlyStats
import com.burixer85.minevera.core.presentation.theme.MiNeveraTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w393dp-h852dp-xxhdpi")
class DoneScreenTest {

    @get:Rule val compose = createComposeRule()

    @Test
    fun `screen shows the summary and this month's counters`() {
        var home = 0
        compose.setContent {
            MiNeveraTheme {
                DoneScreen(
                    state = DoneUiState(
                        count = 6, durationText = "1 min 40 s", firstExpiring = null, reminderDayText = null,
                        stats = MonthlyStats(saved = 23, thrown = 2),
                    ),
                    onHome = { home++ },
                )
            }
        }

        compose.onNodeWithText("¡Ya está en tu nevera!").assertIsDisplayed()
        compose.onNodeWithText("6 productos en 1 min 40 s").assertIsDisplayed()
        compose.onNodeWithText("23").assertIsDisplayed()
        compose.onNodeWithText("salvados este mes").assertIsDisplayed()
        compose.onNodeWithText("2").assertIsDisplayed()
        compose.onNodeWithText("tirados este mes").assertIsDisplayed()

        compose.onNodeWithText("Ver mi nevera").performClick()
        assertEquals(1, home)
    }
}
