package com.burixer85.minevera.share.presentation

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.presentation.theme.MiNeveraTheme
import com.burixer85.minevera.core.sync.ShareState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShareSheetTest {

    @get:Rule val compose = createComposeRule()

    private var created = 0
    private var joined: String? = null
    private var left = 0
    private var sent: String? = null

    private fun show(state: ShareUiState) = compose.setContent {
        MiNeveraTheme {
            ShareSheetContent(
                state = state,
                onCreate = { created++ },
                onJoin = { joined = it },
                onLeave = { left++ },
                onSendCode = { sent = it },
            )
        }
    }

    @Test
    fun `a fridge not shared yet can be shared`() {
        show(ShareUiState(ShareState.Off))

        compose.onNodeWithText("Crear nevera compartida").performClick()

        assertEquals(1, created)
    }

    @Test
    fun `joining needs the whole code`() {
        show(ShareUiState(ShareState.Off))

        compose.onNodeWithText("Unirme").assertIsNotEnabled()
        compose.onNodeWithText("Código de 6 letras").performTextInput("kxm4tp")
        compose.onNodeWithText("Unirme").assertIsEnabled().performClick()

        assertEquals("KXM4TP", joined)
    }

    @Test
    fun `a shared fridge shows its code, to send it or stop sharing`() {
        show(ShareUiState(ShareState.On("KXM4TP")))

        compose.onNodeWithText("KXM4TP").assertExists()
        compose.onNodeWithText("Enviar código").performClick()
        compose.onNodeWithText("Dejar de compartir").performClick()

        assertEquals("KXM4TP", sent)
        assertEquals(1, left)
    }

    @Test
    fun `a wrong code says so`() {
        show(ShareUiState(ShareState.Off, error = ShareError.NotFound))

        compose.onNodeWithText("No hay ninguna nevera con ese código.").assertExists()
    }

    @Test
    fun `without a connection it says so`() {
        show(ShareUiState(ShareState.Off, error = ShareError.Offline))

        compose.onNodeWithText("No hay conexión. Prueba otra vez.").assertExists()
    }
}
