package com.burixer85.minevera.core.presentation.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * The whole app uses four sizes and two weights. Hierarchy beyond that comes from
 * opacity ([AppColors.Ink80], [AppColors.Ink60]) rather than new styles.
 */
object AppType {
    val Title28 = TextStyle(
        fontSize = 28.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.015).em,
    )
    val Title17 = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
    val Body14 = TextStyle(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium)
    val Label12 = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
}

/** Fixed-width digits, so day counters and totals line up. */
fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

fun TextStyle.bold(): TextStyle = copy(fontWeight = FontWeight.Bold)
