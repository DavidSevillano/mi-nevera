package com.burixer85.minevera.core.presentation.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class Palette(
    val background: Color,
    val surface: Color,
    val ink: Color,
    val accent: Color,
    val danger: Color,
    val dangerBg: Color,
    val warn: Color,
    val warnBg: Color,
    val ok: Color,
    val okBg: Color,
    /** Tint for soft shadows: warm on the cream background so they never look grey. */
    val shadowTint: Color,
    /** Behind the emoji of a product with no picture. */
    val thumbBg: Color,
    val isDark: Boolean,
)

val LightPalette = Palette(
    background = Color(0xFFF6F4EF),
    surface = Color(0xFFFFFFFF),
    ink = Color(0xFF1A1D1A),
    accent = Color(0xFF1F8A5B),
    danger = Color(0xFFD23A2A),
    dangerBg = Color(0xFFFCE9E6),
    warn = Color(0xFFA15C00),
    warnBg = Color(0xFFFFF2DB),
    ok = Color(0xFF1F6E4A),
    okBg = Color(0xFFE3F3EA),
    shadowTint = Color(0xFF78643C),
    thumbBg = Color(0xFFF3EEE4),
    isDark = false,
)

val DarkPalette = Palette(
    background = Color(0xFF121412),
    surface = Color(0xFF1E211F),
    ink = Color(0xFFECEAE4),
    accent = Color(0xFF2E9E6B),
    danger = Color(0xFFFF7A6B),
    dangerBg = Color(0xFF3B201C),
    warn = Color(0xFFF2A94A),
    warnBg = Color(0xFF392C16),
    ok = Color(0xFF63CC97),
    okBg = Color(0xFF17322A),
    shadowTint = Color(0xFF000000),
    thumbBg = Color(0xFF2A2E2B),
    isDark = true,
)

val LocalPalette = staticCompositionLocalOf { LightPalette }

/** The colours of the current theme, light or dark as the phone is set. */
object AppColors {
    val Background: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.background
    val Surface: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.surface
    val Ink: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.ink
    val Accent: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.accent
    val Danger: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.danger
    val DangerBg: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.dangerBg
    val Warn: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.warn
    val WarnBg: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.warnBg
    val Ok: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.ok
    val OkBg: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.okBg
    val ShadowTint: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.shadowTint
    val ThumbBg: Color @Composable @ReadOnlyComposable get() = LocalPalette.current.thumbBg
    val IsDark: Boolean @Composable @ReadOnlyComposable get() = LocalPalette.current.isDark

    val Ink80: Color @Composable @ReadOnlyComposable get() = Ink.copy(alpha = 0.8f)
    val Ink60: Color @Composable @ReadOnlyComposable get() = Ink.copy(alpha = 0.6f)
    val Divider: Color @Composable @ReadOnlyComposable get() = Ink.copy(alpha = if (IsDark) 0.10f else 0.06f)
    val AccentSoft: Color @Composable @ReadOnlyComposable get() = Accent.copy(alpha = if (IsDark) 0.16f else 0.08f)
}
