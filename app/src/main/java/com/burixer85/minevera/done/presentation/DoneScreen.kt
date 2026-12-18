package com.burixer85.minevera.done.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.burixer85.minevera.R
import com.burixer85.minevera.core.presentation.component.BottomActionButton
import com.burixer85.minevera.core.presentation.component.ProductThumb
import com.burixer85.minevera.core.presentation.component.card
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.AppType
import com.burixer85.minevera.core.presentation.theme.bold
import com.burixer85.minevera.core.presentation.theme.tabular
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DoneRoute(onHome: () -> Unit, viewModel: DoneViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AskForNotifications()
    DoneScreen(state, onHome)
}

/** The first saved shopping is when a reminder starts to make sense, so that is where we ask (Android 13+). */
@Composable
private fun AskForNotifications() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

@Composable
fun DoneScreen(state: DoneUiState, onHome: () -> Unit) {
    var appeared by remember { mutableStateOf(false) }
    val checkScale = remember { Animatable(0.4f) }
    LaunchedEffect(Unit) {
        appeared = true
        checkScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }

    Box(Modifier.fillMaxSize().background(AppColors.Background)) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(72.dp))
            Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.radialGradient(listOf(AppColors.Accent.copy(alpha = 0.22f), Color.Transparent)),
                    ),
                )
                Box(
                    Modifier.size(96.dp).scale(checkScale.value).background(AppColors.Accent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(52.dp))
                }
                Sparkle(appeared, delayMs = 150, x = (-72).dp, y = (-56).dp, size = 18)
                Sparkle(appeared, delayMs = 300, x = 76.dp, y = (-32).dp, size = 18)
                Sparkle(appeared, delayMs = 450, x = (-52).dp, y = 64.dp, size = 12)
            }
            Text(stringResource(R.string.done_title), style = AppType.Title28)
            Text(
                pluralStringResource(R.plurals.done_count, state.count, state.count, state.durationText),
                style = AppType.Body14.tabular(),
                color = AppColors.Ink60,
                modifier = Modifier.padding(top = 8.dp),
            )
            Spacer(Modifier.height(32.dp))
            SummaryCard(state)
        }

        BottomActionButton(
            text = stringResource(R.string.done_see_fridge),
            onClick = onHome,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun Sparkle(appeared: Boolean, delayMs: Int, x: Dp, y: Dp, size: Int) {
    val progress by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 500, delayMillis = delayMs),
        label = "sparkle",
    )
    Text(
        "✨",
        fontSize = size.sp,
        modifier = Modifier
            .offset(x, y)
            .graphicsLayer {
                alpha = progress
                scaleX = 0.5f + progress * 0.5f
                scaleY = 0.5f + progress * 0.5f
            },
    )
}

@Composable
private fun SummaryCard(state: DoneUiState) {
    Column(Modifier.fillMaxWidth().card(radius = 24.dp).padding(16.dp)) {
        state.firstExpiring?.let { item ->
            Text(stringResource(R.string.done_first_expiring), style = AppType.Body14.bold())
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)) {
                ProductThumb(item.emoji, item.imageUrl, size = 40.dp)
                Spacer(Modifier.size(12.dp))
                Column {
                    Text(item.name, style = AppType.Body14.bold())
                    val day = item.expiryDate.format(EXPIRY_DAY).replaceFirstChar { it.titlecase(SPANISH) }
                    Text(
                        state.reminderDayText?.let { stringResource(R.string.done_reminder, day, it) } ?: day,
                        style = AppType.Label12,
                        color = AppColors.Ink60,
                    )
                }
            }
            HorizontalDivider(color = AppColors.Divider, modifier = Modifier.padding(bottom = 16.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Kpi(state.stats.saved.toString(), stringResource(R.string.done_saved_month), AppColors.Ok, Modifier.weight(1f))
            Kpi(state.stats.thrown.toString(), stringResource(R.string.done_thrown_month), AppColors.Ink, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Kpi(value: String, label: String, color: Color, modifier: Modifier) {
    Column(modifier.background(AppColors.Background, androidx.compose.foundation.shape.RoundedCornerShape(16.dp)).padding(12.dp)) {
        Text(value, style = AppType.Title28.tabular(), color = color)
        Text(label, style = AppType.Label12, color = AppColors.Ink60)
    }
}

private val SPANISH = Locale.forLanguageTag("es-ES")
private val EXPIRY_DAY = DateTimeFormatter.ofPattern("EEEE d", SPANISH)
