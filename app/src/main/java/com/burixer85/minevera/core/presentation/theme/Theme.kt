package com.burixer85.minevera.core.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ColorScheme = lightColorScheme(
    primary = AppColors.Accent,
    onPrimary = Color.White,
    background = AppColors.Background,
    onBackground = AppColors.Ink,
    surface = AppColors.Surface,
    onSurface = AppColors.Ink,
    surfaceVariant = AppColors.Background,
    onSurfaceVariant = AppColors.Ink60,
    surfaceContainerHigh = AppColors.Surface,
    error = AppColors.Danger,
)

private val Typography = Typography(
    headlineMedium = AppType.Title28,
    titleMedium = AppType.Title17,
    bodyMedium = AppType.Body14,
    bodyLarge = AppType.Body14,
    labelMedium = AppType.Label12,
    labelLarge = AppType.Body14.bold(),
)

@Composable
fun MiNeveraTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ColorScheme, typography = Typography, content = content)
}
