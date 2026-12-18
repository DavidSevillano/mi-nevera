package com.burixer85.minevera.review.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.burixer85.minevera.R
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.presentation.component.BottomActionButton
import com.burixer85.minevera.core.presentation.component.DateChip
import com.burixer85.minevera.core.presentation.component.ExpiryDatePickerDialog
import com.burixer85.minevera.core.presentation.component.LocationChips
import com.burixer85.minevera.core.presentation.component.EditableProductThumb
import com.burixer85.minevera.image.presentation.ProductImagePicker
import com.burixer85.minevera.core.presentation.component.QuantityStepper
import com.burixer85.minevera.core.presentation.component.card
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.AppType
import com.burixer85.minevera.core.presentation.theme.bold
import com.burixer85.minevera.home.presentation.component.locationLabel
import com.burixer85.minevera.scan.domain.ScannedItem
import java.time.LocalDate

@Composable
fun ReviewRoute(onBack: () -> Unit, onSaved: () -> Unit, viewModel: ReviewViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var changingImageFor by rememberSaveable { mutableStateOf<Long?>(null) }
    LaunchedEffect(viewModel) { viewModel.effects.collect { onSaved() } }
    ReviewScreen(
        state = state,
        onBack = onBack,
        onName = viewModel::onName,
        onDate = viewModel::onDate,
        onLocation = viewModel::onLocation,
        onQuantity = viewModel::onQuantity,
        onRemove = viewModel::onRemove,
        onSave = viewModel::onSave,
        onChangeImage = { changingImageFor = it },
    )
    changingImageFor?.let { id -> state.items.find { it.tempId == id } }?.let { item ->
        ProductImagePicker(
            productName = item.name,
            emoji = item.emoji,
            hasPhoto = item.imageUrl != null,
            onPick = { imageUrl, emoji ->
                viewModel.onImage(item.tempId, imageUrl, emoji)
                changingImageFor = null
            },
            onDismiss = { changingImageFor = null },
        )
    }
}

@Composable
fun ReviewScreen(
    state: ReviewUiState,
    onBack: () -> Unit,
    onName: (Long, String) -> Unit,
    onDate: (Long, LocalDate) -> Unit,
    onLocation: (Long, StorageLocation) -> Unit,
    onQuantity: (Long, Int) -> Unit,
    onRemove: (Long) -> Unit,
    onSave: () -> Unit,
    onChangeImage: (Long) -> Unit,
) {
    var expandedId by rememberSaveable { mutableStateOf<Long?>(null) }
    // Rows that arrived without a name stay open until closed, so typing the first letter does not fold them away.
    var openUntilClosed by remember { mutableStateOf(state.items.filter { it.name.isBlank() }.map { it.tempId }.toSet()) }
    var pickingDateFor by remember { mutableStateOf<ScannedItem?>(null) }

    Box(Modifier.fillMaxSize().background(AppColors.Background)) {
        LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
            item {
                Column(Modifier.statusBarsPadding().padding(start = 4.dp, end = 16.dp, top = 4.dp)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back), tint = AppColors.Ink)
                    }
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(stringResource(R.string.review_before_saving), style = AppType.Label12, color = AppColors.Ink60)
                        Text(stringResource(R.string.review_title), style = AppType.Title28)
                        Text(
                            stringResource(R.string.review_hint),
                            style = AppType.Body14,
                            color = AppColors.Ink60,
                            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
                        )
                    }
                }
            }
            item {
                Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().card(radius = 20.dp, elevation = 4.dp)) {
                    state.items.forEachIndexed { index, item ->
                        if (index > 0) HorizontalDivider(color = AppColors.Divider, modifier = Modifier.padding(horizontal = 16.dp))
                        ReviewRow(
                            item = item,
                            expanded = expandedId == item.tempId || item.tempId in openUntilClosed || item.name.isBlank(),
                            onToggle = {
                                val open = expandedId == item.tempId || item.tempId in openUntilClosed
                                openUntilClosed = openUntilClosed - item.tempId
                                expandedId = if (open) null else item.tempId
                            },
                            onPickDate = { pickingDateFor = item },
                            onName = { onName(item.tempId, it) },
                            onLocation = { onLocation(item.tempId, it) },
                            onQuantity = { onQuantity(item.tempId, it) },
                            onRemove = { onRemove(item.tempId) },
                            onChangeImage = { onChangeImage(item.tempId) },
                        )
                    }
                }
            }
        }

        BottomActionButton(
            text = pluralStringResource(R.plurals.review_save, state.totalUnits, state.totalUnits),
            onClick = onSave,
            enabled = state.canSave,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }

    pickingDateFor?.let { item ->
        ExpiryDatePickerDialog(
            initial = item.expiryDate,
            onPick = { onDate(item.tempId, it) },
            onDismiss = { pickingDateFor = null },
        )
    }
}

@Composable
private fun ReviewRow(
    item: ScannedItem,
    expanded: Boolean,
    onToggle: () -> Unit,
    onPickDate: () -> Unit,
    onName: (String) -> Unit,
    onLocation: (StorageLocation) -> Unit,
    onQuantity: (Int) -> Unit,
    onRemove: () -> Unit,
    onChangeImage: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EditableProductThumb(item.emoji, item.imageUrl, onClick = onChangeImage, size = 40.dp)
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                val name = item.name.ifBlank { stringResource(R.string.scan_unnamed) }
                Text(
                    if (item.quantity > 1) stringResource(R.string.quantity_suffix, name, item.quantity) else name,
                    style = AppType.Body14.bold(),
                    color = if (item.name.isBlank()) AppColors.Ink60 else AppColors.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                when {
                    item.needsCheck -> Text(stringResource(R.string.review_check_date), style = AppType.Label12.bold(), color = AppColors.Warn)
                    item.dateSource == DateSource.ESTIMATED -> Text(stringResource(R.string.review_estimated), style = AppType.Label12, color = AppColors.Ink60)
                    else -> Text(stringResource(locationLabel(item.location)), style = AppType.Label12, color = AppColors.Ink60)
                }
            }
            Spacer(Modifier.size(8.dp))
            DateChip(item.expiryDate, onClick = onPickDate, warn = item.needsCheck)
        }

        AnimatedVisibility(visible = expanded) {
            Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = item.name,
                    onValueChange = onName,
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.scan_what_is_it), style = AppType.Body14) },
                    textStyle = AppType.Body14,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppColors.Accent,
                        unfocusedBorderColor = if (item.name.isBlank()) AppColors.Warn else AppColors.Divider,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                LocationChips(item.location, onLocation)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    QuantityStepper(item.quantity, onQuantity)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onRemove) {
                        Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.review_remove), tint = AppColors.Danger)
                    }
                }
            }
        }
    }
}
