package com.burixer85.minevera.core.presentation.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class ThemeTest {

    @get:Rule val compose = createComposeRule()

    private var background = Color.Unspecified
    private var text = Color.Unspecified
    private var materialBackground = Color.Unspecified
    private var plainText = Color.Unspecified

    private fun readColors() {
        compose.setContent {
            MiNeveraTheme {
                background = AppColors.Background
                text = AppColors.Ink
                materialBackground = MaterialTheme.colorScheme.background
                plainText = LocalContentColor.current
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `light background and dark text when the phone is in light mode`() {
        readColors()

        assertTrue(background.luminance() > 0.8f)
        assertTrue(text.luminance() < 0.1f)
        assertEquals(background, materialBackground)
    }

    @Test
    @Config(qualifiers = "night")
    fun `dark background and light text when the phone is in dark mode`() {
        readColors()

        assertTrue(background.luminance() < 0.05f)
        assertTrue(text.luminance() > 0.7f)
        assertEquals(background, materialBackground)
        assertEquals("text with no colour of its own", text, plainText)
    }
}
