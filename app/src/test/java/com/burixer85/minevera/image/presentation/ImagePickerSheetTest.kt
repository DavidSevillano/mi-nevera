package com.burixer85.minevera.image.presentation

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.presentation.theme.MiNeveraTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

// Robolectric does not deliver injected touches inside a bottom sheet, so taps go through the
// accessibility click action, which runs the same onClick.
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w393dp-h852dp-xxhdpi")
class ImagePickerSheetTest {

    @get:Rule val compose = createComposeRule()

    private var picked: Pair<String?, String>? = null

    private fun show(state: ImagePickerState, hasPhoto: Boolean = false) = compose.setContent {
        MiNeveraTheme {
            ImagePickerSheet(
                state = state,
                emoji = "🥛",
                hasPhoto = hasPhoto,
                onQueryChange = {},
                onSearch = {},
                onPick = { url, emoji -> picked = url to emoji },
                onCamera = {},
                onGallery = {},
                onDismiss = {},
            )
        }
    }

    @Test
    fun `a photo from the internet is handed over`() {
        show(ImagePickerState(query = "Leche", photos = listOf("https://off/a.jpg", "https://off/b.jpg")))

        compose.onNodeWithContentDescription("Foto 2").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals("https://off/b.jpg" to "🥛", picked)
    }

    @Test
    fun `an emoji replaces the photo`() {
        show(ImagePickerState(query = "Leche"), hasPhoto = true)

        compose.onNodeWithText("🧀").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(null to "🧀", picked)
    }

    @Test
    fun `the photo can be removed only when there is one`() {
        show(ImagePickerState(query = "Leche"), hasPhoto = true)
        compose.onNodeWithText("Quitar foto").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(null to "🥛", picked)
    }

    @Test
    fun `no remove button without a photo`() {
        show(ImagePickerState(query = "Leche"))
        compose.onAllNodesWithText("Quitar foto").assertCountEquals(0)
    }

    @Test
    fun `says so when nothing is found`() {
        show(ImagePickerState(query = "xyz", nothingFound = true))
        compose.onNodeWithText("No hay fotos con ese nombre").assertIsDisplayed()
    }
}
