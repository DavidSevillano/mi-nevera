package com.burixer85.minevera.detail.presentation

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.burixer85.minevera.R
import com.burixer85.minevera.core.domain.shortDate
import com.burixer85.minevera.core.domain.daysLeft
import com.burixer85.minevera.core.domain.model.ConsumptionOutcome
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.domain.urgencyOf
import com.burixer85.minevera.core.presentation.component.DateChip
import com.burixer85.minevera.core.presentation.component.ExpiryDatePickerDialog
import com.burixer85.minevera.core.presentation.component.LocationChips
import com.burixer85.minevera.core.presentation.component.PrimaryButton
import com.burixer85.minevera.core.presentation.component.EditableProductThumb
import com.burixer85.minevera.image.presentation.ProductImagePicker
import com.burixer85.minevera.core.presentation.component.QuantityStepper
import com.burixer85.minevera.core.presentation.component.card
import com.burixer85.minevera.core.presentation.component.urgencyColor
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.AppType
import com.burixer85.minevera.core.presentation.theme.bold
import java.time.Clock
import java.time.LocalDate

@Composable
fun DetailRoute(onClose: () -> Unit, clock: Clock, viewModel: DetailViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.closeEvents.collect { onClose() } }
    LaunchedEffect(state.notFound) { if (state.notFound) onClose() }
    var changingImage by rememberSaveable { mutableStateOf(false) }
    DetailScreen(
        state = state,
        today = LocalDate.now(clock),
        onBack = onClose,
        onNameChange = viewModel::onNameChange,
        onDateChange = viewModel::onDateChange,
        onLocationChange = viewModel::onLocationChange,
        onQuantityChange = viewModel::onQuantityChange,
        onConsumeCountChange = viewModel::onConsumeCountChange,
        onSave = viewModel::save,
        onConsume = viewModel::consume,
        onDelete = viewModel::delete,
        onSplit = viewModel::split,
        onAddToShoppingList = viewModel::addToShoppingList,
        onOpen = viewModel::open,
        onChangeImage = { changingImage = true },
    )
    val item = state.draft
    if (changingImage && item != null) {
        ProductImagePicker(
            productName = item.name,
            emoji = item.emoji,
            hasPhoto = item.imageUrl != null,
            onPick = { imageUrl, emoji ->
                viewModel.onImageChange(imageUrl, emoji)
                changingImage = false
            },
            onDismiss = { changingImage = false },
        )
    }
}

@Composable
fun DetailScreen(
    state: DetailUiState,
    today: LocalDate,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onLocationChange: (StorageLocation) -> Unit,
    onQuantityChange: (Int) -> Unit,
    onConsumeCountChange: (Int) -> Unit,
    onSave: () -> Unit,
    onConsume: (Int, ConsumptionOutcome) -> Unit,
    onDelete: () -> Unit,
    onChangeImage: () -> Unit,
    onSplit: (Int, LocalDate) -> Unit,
    onAddToShoppingList: () -> Unit,
    onOpen: (Int) -> Unit,
) {
    val item = state.draft ?: return
    var openDays by remember { mutableStateOf<Int?>(null) }
    var pickingDate by remember { mutableStateOf(false) }
    var splitCount by remember { mutableStateOf<Int?>(null) }
    var pickingSplitDate by remember { mutableStateOf(false) }
    var confirmingDelete by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(AppColors.Background)) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.action_back), tint = AppColors.Ink)
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { confirmingDelete = true }) {
                    Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.detail_delete), tint = AppColors.Ink60)
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                EditableProductThumb(item.emoji, item.imageUrl, onClick = onChangeImage, size = 72.dp)
                Spacer(Modifier.size(16.dp))
                Column(Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = item.name,
                        onValueChange = onNameChange,
                        singleLine = true,
                        textStyle = AppType.Title17,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = AppColors.Surface,
                            unfocusedContainerColor = AppColors.Surface,
                            focusedBorderColor = AppColors.Accent,
                            unfocusedBorderColor = AppColors.Divider,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    listOfNotNull(item.brand, item.packageSize).takeIf { it.isNotEmpty() }?.let {
                        Text(
                            it.joinToString(" · "),
                            style = AppType.Label12,
                            color = AppColors.Ink60,
                            modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                        )
                    }
                }
            }

            Section(title = stringResource(R.string.detail_expiry)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            expiryStatus(item.expiryDate, today),
                            style = AppType.Body14.bold(),
                            color = urgencyColor(urgencyOf(item.expiryDate, today)),
                        )
                        Text(stringResource(sourceLabel(item.dateSource)), style = AppType.Label12, color = AppColors.Ink60)
                    }
                    DateChip(item.expiryDate, onClick = { pickingDate = true })
                }
                val openedAt = (state.original ?: item).openedAt
                if (openedAt != null) {
                    Text(
                        stringResource(R.string.detail_opened_on, shortDate(openedAt, today)),
                        style = AppType.Body14.bold(),
                        color = AppColors.Ink80,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                } else {
                    TextButton(onClick = { openDays = state.openDays }, modifier = Modifier.padding(top = 8.dp)) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = AppColors.Accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.detail_open), style = AppType.Body14.bold(), color = AppColors.Accent)
                    }
                }
            }

            Section(title = stringResource(R.string.detail_where)) {
                LocationChips(item.location, onLocationChange)
            }

            Section(title = stringResource(R.string.detail_quantity)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.detail_units), style = AppType.Body14, modifier = Modifier.weight(1f))
                    QuantityStepper(item.quantity, onQuantityChange)
                }
                if ((state.original ?: item).quantity > 1) {
                    TextButton(onClick = { splitCount = 1 }, modifier = Modifier.padding(top = 8.dp)) {
                        Icon(Icons.Rounded.EditCalendar, contentDescription = null, tint = AppColors.Accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.detail_split), style = AppType.Body14.bold(), color = AppColors.Accent)
                    }
                }
            }

            if (state.hasChanges) {
                PrimaryButton(
                    text = stringResource(R.string.detail_save),
                    onClick = onSave,
                    enabled = item.name.isNotBlank(),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp),
                )
            }

            val original = state.original ?: item
            Section(title = stringResource(R.string.detail_what_happened)) {
                if (original.quantity > 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 16.dp),
                    ) {
                        Text(stringResource(R.string.detail_how_many), style = AppType.Body14, modifier = Modifier.weight(1f))
                        QuantityStepper(
                            value = state.consumeCount,
                            onChange = onConsumeCountChange,
                            max = original.quantity,
                            modifier = Modifier.testTag("consume-count"),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PrimaryButton(
                        text = stringResource(R.string.detail_eaten),
                        onClick = { onConsume(state.consumeCount, ConsumptionOutcome.EATEN) },
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = { onConsume(state.consumeCount, ConsumptionOutcome.THROWN) },
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AppColors.Danger),
                        border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.Danger.copy(alpha = 0.3f)),
                        modifier = Modifier.weight(1f).height(56.dp),
                    ) {
                        Text(stringResource(R.string.detail_thrown), style = AppType.Title17)
                    }
                }
                Text(
                    pluralStringResource(R.plurals.detail_consume_hint, state.consumeCount, state.consumeCount),
                    style = AppType.Label12,
                    color = AppColors.Ink60,
                    modifier = Modifier.padding(top = 12.dp),
                )
                if (state.onShoppingList) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 16.dp, start = 12.dp)) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = AppColors.Ok, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.detail_on_shopping_list), style = AppType.Body14.bold(), color = AppColors.Ok)
                    }
                } else {
                    TextButton(onClick = onAddToShoppingList, modifier = Modifier.padding(top = 8.dp)) {
                        Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, tint = AppColors.Accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.detail_add_to_shopping_list), style = AppType.Body14.bold(), color = AppColors.Accent)
                    }
                }
            }
        }
    }

    if (pickingDate) {
        ExpiryDatePickerDialog(item.expiryDate, onPick = onDateChange, onDismiss = { pickingDate = false })
    }
    openDays?.let { days ->
        AlertDialog(
            onDismissRequest = { openDays = null },
            title = { Text(stringResource(R.string.detail_open_title), style = AppType.Title17) },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        QuantityStepper(
                            days, { openDays = it }, max = MAX_OPEN_DAYS,
                            lessLabel = stringResource(R.string.detail_open_less),
                            moreLabel = stringResource(R.string.detail_open_more),
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(pluralStringResource(R.plurals.detail_open_days, days), style = AppType.Body14)
                    }
                    Text(
                        stringResource(R.string.detail_open_hint),
                        style = AppType.Label12,
                        color = AppColors.Ink60,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { openDays = null; onOpen(days) }) { Text(stringResource(R.string.detail_open_save)) }
            },
            dismissButton = {
                TextButton(onClick = { openDays = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    splitCount?.let { count ->
        val units = (state.original ?: item).quantity
        AlertDialog(
            onDismissRequest = { splitCount = null },
            title = { Text(stringResource(R.string.detail_split), style = AppType.Title17) },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.detail_split_how_many), style = AppType.Body14, modifier = Modifier.weight(1f))
                    QuantityStepper(count, { splitCount = it }, max = units - 1)
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingSplitDate = true }) { Text(stringResource(R.string.detail_split_pick_date)) }
            },
            dismissButton = {
                TextButton(onClick = { splitCount = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
        if (pickingSplitDate) {
            ExpiryDatePickerDialog(
                item.expiryDate,
                onPick = { date -> splitCount = null; onSplit(count, date) },
                onDismiss = { pickingSplitDate = false },
            )
        }
    }
    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            title = { Text(stringResource(R.string.detail_delete_title), style = AppType.Title17) },
            text = { Text(stringResource(R.string.detail_delete_body), style = AppType.Body14) },
            confirmButton = {
                TextButton(onClick = { confirmingDelete = false; onDelete() }) {
                    Text(stringResource(R.string.detail_delete), color = AppColors.Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDelete = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

private const val MAX_OPEN_DAYS = 365

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp)) {
        Text(title, style = AppType.Title17, modifier = Modifier.padding(bottom = 8.dp))
        Column(Modifier.fillMaxWidth().card(radius = 20.dp, elevation = 4.dp).padding(16.dp)) { content() }
    }
}

@Composable
private fun expiryStatus(expiry: LocalDate, today: LocalDate): String {
    val days = daysLeft(expiry, today).toInt()
    return when {
        days < 0 -> pluralStringResource(R.plurals.expired_days_ago, -days, -days)
        days == 0 -> stringResource(R.string.expires_today)
        days == 1 -> stringResource(R.string.expires_tomorrow)
        else -> pluralStringResource(R.plurals.expires_in_days, days, days)
    }
}

private fun sourceLabel(source: DateSource): Int = when (source) {
    DateSource.SCANNED -> R.string.date_source_scanned
    DateSource.MANUAL -> R.string.date_source_manual
    DateSource.ESTIMATED -> R.string.date_source_estimated
}
