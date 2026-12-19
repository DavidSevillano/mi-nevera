package com.burixer85.minevera.core.presentation.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.burixer85.minevera.R
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.AppType
import com.burixer85.minevera.core.presentation.theme.bold
import com.burixer85.minevera.core.presentation.theme.tabular
import com.burixer85.minevera.home.presentation.component.locationLabel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SPANISH = Locale.forLanguageTag("es-ES")
private val SHORT_DATE = DateTimeFormatter.ofPattern("d MMM yyyy", SPANISH)

fun LocalDate.shortLabel(): String = format(SHORT_DATE)

/** Rounded chip showing a date; amber when the app is not sure the date was read right. */
@Composable
fun DateChip(date: LocalDate, onClick: () -> Unit, modifier: Modifier = Modifier, warn: Boolean = false) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (warn) AppColors.WarnBg else AppColors.AccentSoft,
        border = BorderStroke(1.dp, if (warn) AppColors.Warn.copy(alpha = 0.25f) else AppColors.Accent.copy(alpha = 0.12f)),
        modifier = modifier,
    ) {
        Text(
            date.shortLabel(),
            style = AppType.Label12.bold().tabular(),
            color = if (warn) AppColors.Warn else AppColors.Ink,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
    }
}

@Composable
fun LocationChips(selected: StorageLocation, onSelect: (StorageLocation) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StorageLocation.entries.forEach { location ->
            val isSelected = location == selected
            Surface(
                onClick = { onSelect(location) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) AppColors.Ink else AppColors.AccentSoft,
            ) {
                Text(
                    stringResource(locationLabel(location)),
                    style = AppType.Label12.bold(),
                    color = if (isSelected) AppColors.Surface else AppColors.Ink80,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
fun QuantityStepper(
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    min: Int = 1,
    max: Int = 99,
    lessLabel: String = stringResource(R.string.quantity_less),
    moreLabel: String = stringResource(R.string.quantity_more),
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        StepButton(Icons.Rounded.Remove, lessLabel, enabled = value > min) { onChange(value - 1) }
        Text(
            value.toString(),
            style = AppType.Title17.tabular(),
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 32.dp),
        )
        StepButton(Icons.Rounded.Add, moreLabel, enabled = value < max) { onChange(value + 1) }
    }
}

@Composable
private fun StepButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = AppColors.AccentSoft,
        modifier = Modifier.size(40.dp),
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = if (enabled) AppColors.Accent else AppColors.Ink60.copy(alpha = 0.3f),
            modifier = Modifier.padding(8.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpiryDatePickerDialog(initial: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let {
                    onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                }
                onDismiss()
            }) { Text(stringResource(R.string.action_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    ) {
        DatePicker(state = state)
    }
}
