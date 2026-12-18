package com.burixer85.minevera.reminders.presentation

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.presentation.theme.MiNeveraTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReminderBellTest {

    @get:Rule val compose = createComposeRule()

    @Test
    fun `the bell says when the reminders are off`() {
        var opened = 0
        compose.setContent { MiNeveraTheme { ReminderBellButton(notificationsOn = false, onClick = { opened++ }) } }

        compose.onNodeWithContentDescription("Avisos desactivados").performClick()

        assertEquals(1, opened)
    }

    @Test
    fun `the bell opens the reminder time when they are on`() {
        compose.setContent { MiNeveraTheme { ReminderBellButton(notificationsOn = true, onClick = {}) } }

        compose.onNodeWithContentDescription("Hora del aviso").assertIsDisplayed()
    }

    @Test
    fun `with the reminders off the sheet offers to turn them on`() {
        var enabled = 0
        compose.setContent {
            MiNeveraTheme {
                ReminderTimeSheet(selected = 9, notificationsOn = false, onEnable = { enabled++ }, onPick = {}, onDismiss = {})
            }
        }

        compose.onNodeWithText("Los avisos están desactivados").assertIsDisplayed()
        // Robolectric does not deliver injected touches inside a bottom sheet: trigger the click action itself.
        compose.onNodeWithText("Activar avisos").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(1, enabled)
    }

    @Test
    fun `with the reminders on the sheet only asks for the time`() {
        compose.setContent {
            MiNeveraTheme {
                ReminderTimeSheet(selected = 9, notificationsOn = true, onEnable = {}, onPick = {}, onDismiss = {})
            }
        }

        compose.onNodeWithText("¿A qué hora te aviso?").assertIsDisplayed()
        compose.onNodeWithText("Activar avisos").assertDoesNotExist()
    }
}
