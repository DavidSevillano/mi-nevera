package com.burixer85.minevera.core.presentation.theme

import androidx.compose.ui.graphics.Color

object AppColors {
    val Background = Color(0xFFF6F4EF)
    val Surface = Color(0xFFFFFFFF)
    val Ink = Color(0xFF1A1D1A)
    val Accent = Color(0xFF1F8A5B)
    val Danger = Color(0xFFD23A2A)
    val DangerBg = Color(0xFFFCE9E6)
    val Warn = Color(0xFFA15C00)
    val WarnBg = Color(0xFFFFF2DB)
    val Ok = Color(0xFF1F6E4A)
    val OkBg = Color(0xFFE3F3EA)

    val Ink80 = Ink.copy(alpha = 0.8f)
    val Ink60 = Ink.copy(alpha = 0.6f)
    val Divider = Ink.copy(alpha = 0.06f)
    val AccentSoft = Accent.copy(alpha = 0.08f)

    /** Warm tint used for soft shadows so they never look grey on the cream background. */
    val ShadowTint = Color(0xFF78643C)
}
