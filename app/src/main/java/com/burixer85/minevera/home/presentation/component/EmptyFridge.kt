package com.burixer85.minevera.home.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.burixer85.minevera.R
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.AppType

@Composable
fun EmptyFridge(onLoadSample: (() -> Unit)?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(96.dp).background(AppColors.AccentSoft, RoundedCornerShape(32.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text("🧊", fontSize = 44.sp)
        }
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.home_empty_title), style = AppType.Title17, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.home_empty_body),
            style = AppType.Body14,
            color = AppColors.Ink60,
            textAlign = TextAlign.Center,
        )
        if (onLoadSample != null) {
            Spacer(Modifier.height(16.dp))
            TextButton(onClick = onLoadSample) {
                Text(stringResource(R.string.home_load_sample), style = AppType.Label12, color = AppColors.Accent)
            }
        }
    }
}
