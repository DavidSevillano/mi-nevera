package com.burixer85.minevera.core.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.burixer85.minevera.core.presentation.theme.AppColors

/** Card on the surface colour with a soft shadow, the base surface of the design. */
@Composable
@ReadOnlyComposable
fun Modifier.card(radius: Dp = 24.dp, elevation: Dp = 8.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = AppColors.ShadowTint.copy(alpha = 0.10f),
            spotColor = AppColors.ShadowTint.copy(alpha = 0.14f),
        )
        .background(AppColors.Surface, shape)
}
