package com.burixer85.minevera.core.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private fun colorScheme(p: Palette): ColorScheme {
    // The dark defaults are tinted purple: sheets, menus and dialogs take the surface colour instead.
    val base = if (p.isDark) darkColorScheme(surfaceContainerLow = p.surface, surfaceContainer = p.surface) else lightColorScheme()
    return base.copy(
        primary = p.accent,
        onPrimary = Color.White,
        background = p.background,
        onBackground = p.ink,
        surface = p.surface,
        onSurface = p.ink,
        surfaceVariant = p.background,
        onSurfaceVariant = p.ink.copy(alpha = 0.6f),
        surfaceContainerHigh = p.surface,
        error = p.danger,
    )
}

private val Typography = Typography(
    headlineMedium = AppType.Title28,
    titleMedium = AppType.Title17,
    bodyMedium = AppType.Body14,
    bodyLarge = AppType.Body14,
    labelMedium = AppType.Label12,
    labelLarge = AppType.Body14.bold(),
)

@Composable
fun MiNeveraTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = colorScheme(palette), typography = Typography) {
            // Text and icons with no colour of their own take the ink of the theme, not black.
            CompositionLocalProvider(LocalContentColor provides palette.ink, content = content)
        }
    }
}
