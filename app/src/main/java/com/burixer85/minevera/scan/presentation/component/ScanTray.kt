package com.burixer85.minevera.scan.presentation.component

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.burixer85.minevera.R
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.presentation.component.ProductThumb
import com.burixer85.minevera.core.presentation.component.card
import com.burixer85.minevera.core.presentation.component.shortLabel
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.AppType
import com.burixer85.minevera.core.presentation.theme.bold
import com.burixer85.minevera.core.presentation.theme.tabular
import com.burixer85.minevera.scan.domain.Confidence
import com.burixer85.minevera.scan.domain.ScannedItem
import com.burixer85.minevera.scan.presentation.CurrentProduct
import com.burixer85.minevera.scan.presentation.ScanStep
import com.burixer85.minevera.scan.presentation.ScanUiState

/** White card at the bottom of the camera: what is being scanned, what is already in, and the way out. */
@Composable
fun ScanTray(
    state: ScanUiState,
    onManualName: (String) -> Unit,
    onPlusOne: () -> Unit,
    onMinusOne: () -> Unit,
    onOtherDate: () -> Unit,
    onCancelProduct: () -> Unit,
    onNoCode: () -> Unit,
    onManualDate: () -> Unit,
    onFinish: () -> Unit,
    onChangeLastDate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().card(radius = 28.dp, elevation = 0.dp).padding(16.dp)) {
        val current = state.current
        when {
            current != null -> CurrentRow(current, onManualName, onCancelProduct)
            state.lastAdded != null -> LastAddedRow(state.lastAdded, onPlusOne, onMinusOne, onOtherDate, onChangeLastDate)
            else -> Text(
                stringResource(R.string.scan_first_product),
                style = AppType.Body14,
                color = AppColors.Ink60,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }

        if (state.sessionCount > 0) Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.scan_in_this_shopping), style = AppType.Label12, color = AppColors.Ink60)
                Row(
                    horizontalArrangement = Arrangement.spacedBy((-8).dp),
                    modifier = Modifier.padding(top = 4.dp).height(32.dp),
                ) {
                    state.sessionThumbs.forEach { emoji ->
                        ProductThumb(
                            emoji, null, size = 32.dp,
                            modifier = Modifier.border(2.dp, AppColors.Surface, RoundedCornerShape(10.dp)),
                        )
                    }
                }
            }
            Text(state.sessionCount.toString(), style = AppType.Title28.tabular())
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 16.dp)) {
            if (state.step == ScanStep.PRODUCT) {
                TrayButton(stringResource(R.string.scan_no_code), onNoCode, Modifier.weight(1f))
            } else {
                TrayButton(
                    text = stringResource(R.string.scan_manual_date),
                    onClick = onManualDate,
                    filled = if (state.highlightManualDate) AppColors.Ink else null,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(if (state.highlightManualDate) "manual-date-highlighted" else "manual-date"),
                )
            }
            TrayButton(
                text = stringResource(R.string.scan_finish, state.sessionCount),
                onClick = onFinish,
                filled = AppColors.Accent,
                enabled = state.sessionCount > 0,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CurrentRow(current: CurrentProduct, onManualName: (String) -> Unit, onCancel: () -> Unit) {
    var editing by remember(current.barcode) { mutableStateOf(false) }
    val showField = !current.loading && (editing || current.name.isBlank())
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
        ProductThumb(current.emoji, current.imageUrl, size = 48.dp)
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            when {
                current.loading -> Text(stringResource(R.string.scan_looking_up), style = AppType.Body14, color = AppColors.Ink60)
                showField -> OutlinedTextField(
                    value = current.name,
                    onValueChange = {
                        editing = true
                        onManualName(it)
                    },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.scan_what_is_it), style = AppType.Body14) },
                    textStyle = AppType.Body14,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppColors.Accent,
                        unfocusedBorderColor = AppColors.Divider,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("what-is-it"),
                )
                else -> Text(current.name, style = AppType.Body14.bold(), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!showField) {
                Text(stringResource(R.string.scan_now_date), style = AppType.Label12, color = AppColors.Ink60)
            }
        }
        Spacer(Modifier.size(8.dp))
        IconButton(onClick = onCancel, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Close, stringResource(R.string.scan_cancel_product), tint = AppColors.Ink60)
        }
    }
}

@Composable
private fun LastAddedRow(item: ScannedItem, onPlusOne: () -> Unit, onMinusOne: () -> Unit, onOtherDate: () -> Unit, onChangeDate: () -> Unit) {
    val name = item.name.ifBlank { stringResource(R.string.scan_unnamed) }
    // The buttons go under the product, so a large font never squeezes its name and date.
    Column(Modifier.padding(bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                ProductThumb(item.emoji, item.imageUrl, size = 48.dp)
                if (item.quantity > 1) CountBadge(item.quantity, Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-6).dp))
            }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    name,
                    style = AppType.Body14.bold(),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val date = item.expiryDate.shortLabel()
                val (label, color) = when {
                    item.dateSource == DateSource.ESTIMATED -> stringResource(R.string.scan_date_estimated, date) to AppColors.Ink60
                    item.dateSource == DateSource.MANUAL -> stringResource(R.string.scan_date_manual, date) to AppColors.Ink60
                    item.confidence == Confidence.LOW -> stringResource(R.string.scan_date_check, date) to AppColors.Warn
                    else -> stringResource(R.string.scan_date_read, date) to AppColors.Ok
                }
                // A date read wrong is fixed right here, without waiting for the review at the end.
                val changeDate = stringResource(R.string.scan_change_date)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onChangeDate)
                        .semantics(mergeDescendants = true) { contentDescription = changeDate }
                        .padding(vertical = 4.dp),
                ) {
                    Text(label, style = AppType.Label12.bold().tabular(), color = color)
                    Spacer(Modifier.size(4.dp))
                    Icon(Icons.Rounded.Edit, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            // Same product, different date: a unit of its own instead of one more of the same.
            Surface(
                onClick = onOtherDate,
                shape = RoundedCornerShape(14.dp),
                color = AppColors.AccentSoft,
                border = BorderStroke(1.dp, AppColors.Accent.copy(alpha = 0.12f)),
                modifier = Modifier.weight(1f).height(48.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp),
                ) {
                    Icon(Icons.Rounded.EditCalendar, contentDescription = null, tint = AppColors.Accent, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.scan_other_date), style = AppType.Label12.bold(), color = AppColors.Accent)
                }
            }
            // −1 takes back a unit added by mistake; a product never drops below one unit here.
            UnitButton("−1", stringResource(R.string.scan_minus_one), onMinusOne, Modifier.weight(0.5f), enabled = item.quantity > 1)
            UnitButton("+1", stringResource(R.string.scan_plus_one), onPlusOne, Modifier.weight(0.5f))
        }
    }
}

@Composable
private fun UnitButton(label: String, description: String, onClick: () -> Unit, modifier: Modifier, enabled: Boolean = true) {
    val haptics = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = AppColors.AccentSoft,
        border = BorderStroke(1.dp, AppColors.Accent.copy(alpha = 0.12f)),
        modifier = modifier.height(48.dp).semantics { contentDescription = description },
    ) {
        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = AppType.Title17, color = AppColors.Accent.copy(alpha = if (enabled) 1f else 0.35f))
        }
    }
}

/** How many units of the last product there are, on its picture so a long name never cuts it; it pops on every +1. */
@Composable
private fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(count) {
        scale.snapTo(1.35f)
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = AppColors.Accent,
        contentColor = Color.White,
        modifier = modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value },
    ) {
        Text("×$count", style = AppType.Label12.bold().tabular(), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
    }
}

@Composable
private fun TrayButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Color? = null,
    enabled: Boolean = true,
) {
    val background = filled ?: AppColors.AccentSoft
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) background else background.copy(alpha = background.alpha * 0.4f),
        contentColor = if (filled != null) Color.White else AppColors.Ink,
        modifier = modifier.height(48.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
        ) {
            Text(text, style = AppType.Body14.bold(), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
    }
}
