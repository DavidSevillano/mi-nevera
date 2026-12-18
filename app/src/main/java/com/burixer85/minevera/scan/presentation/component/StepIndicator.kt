package com.burixer85.minevera.scan.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.burixer85.minevera.R
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.LightPalette
import com.burixer85.minevera.core.presentation.theme.AppType
import com.burixer85.minevera.core.presentation.theme.bold
import com.burixer85.minevera.scan.presentation.ScanStep

/** "1 · Producto → 2 · Fecha": the product chip turns into a green tick once the barcode is read. */
@Composable
fun StepIndicator(step: ScanStep, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (step == ScanStep.PRODUCT) {
            StepChip(stringResource(R.string.scan_step_product_now), current = true)
            StepChip(stringResource(R.string.scan_step_date), current = false)
        } else {
            StepChip(stringResource(R.string.scan_step_product), current = false, done = true)
            StepChip(stringResource(R.string.scan_step_date), current = true)
        }
    }
}

@Composable
private fun StepChip(text: String, current: Boolean, done: Boolean = false) {
    val background = when {
        current -> Color.White
        done -> AppColors.Accent.copy(alpha = 0.9f)
        else -> Color.White.copy(alpha = 0.12f)
    }
    // The chips sit on the camera, always dark: the current one is white with dark text in both themes.
    val content = if (current) LightPalette.ink else Color.White
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .background(background, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        if (done) Icon(Icons.Rounded.Check, contentDescription = null, tint = content, modifier = Modifier.size(14.dp))
        Text(text, style = AppType.Label12.bold(), color = content)
    }
}
