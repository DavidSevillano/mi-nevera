package com.burixer85.minevera.scan.presentation.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.burixer85.minevera.R
import com.burixer85.minevera.core.domain.model.KnownProduct
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.presentation.component.EditableProductThumb
import com.burixer85.minevera.core.presentation.component.LocationChips
import com.burixer85.minevera.core.presentation.component.PrimaryButton
import com.burixer85.minevera.core.presentation.component.QuantityStepper
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.AppType
import com.burixer85.minevera.core.presentation.theme.bold
import com.burixer85.minevera.scan.data.DEFAULT_PRODUCT_EMOJI

/** Shows the picture picker for a product; the screen passes the real one, tests a stand-in. */
typealias ImagePickerSlot = @Composable (
    productName: String,
    emoji: String,
    hasPhoto: Boolean,
    onPick: (imageUrl: String?, emoji: String) -> Unit,
    onDismiss: () -> Unit,
) -> Unit

/**
 * Makes a product that has no barcode (eggs, meat from the butcher…) and keeps it for next time. A [tapper] is home
 * cooking: it never has a printed date, so it only asks what is inside, where it goes and how long it lasts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateProductSheet(
    tapper: Boolean,
    imagePicker: ImagePickerSlot,
    onCreate: (KnownProduct) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf(if (tapper) TAPPER_EMOJI else DEFAULT_PRODUCT_EMOJI) }
    var imageUrl by remember { mutableStateOf<String?>(null) }
    var location by remember { mutableStateOf(StorageLocation.FRIDGE) }
    var hasDate by remember { mutableStateOf(!tapper) }
    var days by remember { mutableStateOf(if (tapper) tapperDays(StorageLocation.FRIDGE) else DEFAULT_DAYS) }
    // A tapper's days follow its place until the user sets them.
    var daysChanged by remember { mutableStateOf(false) }
    var pickingImage by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppColors.Surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Text(
                stringResource(if (tapper) R.string.create_tapper_title else R.string.create_product),
                style = AppType.Title17,
            )
            Text(
                stringResource(R.string.create_saved_hint),
                style = AppType.Label12,
                color = AppColors.Ink60,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                EditableProductThumb(emoji, imageUrl, onClick = { pickingImage = true }, size = 56.dp)
                Spacer(Modifier.size(12.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text(stringResource(if (tapper) R.string.create_tapper_name else R.string.create_name)) },
                    placeholder = if (tapper) ({ Text(stringResource(R.string.create_tapper_example)) }) else null,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppColors.Accent,
                        unfocusedBorderColor = AppColors.Divider,
                    ),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(16.dp))
            LocationChips(location, onSelect = {
                location = it
                if (tapper && !daysChanged) days = tapperDays(it)
            })

            Spacer(Modifier.height(16.dp))
            if (!tapper) {
                Text(stringResource(R.string.create_date_question), style = AppType.Body14.bold())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    Choice(stringResource(R.string.create_has_date), hasDate, { hasDate = true }, Modifier.weight(1f))
                    Choice(stringResource(R.string.create_no_date), !hasDate, { hasDate = false }, Modifier.weight(1f))
                }
            }
            if (!hasDate) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
                    Text(stringResource(R.string.create_lasts), style = AppType.Body14, modifier = Modifier.weight(1f))
                    QuantityStepper(
                        days,
                        { days = it; daysChanged = true },
                        max = MAX_DAYS,
                        lessLabel = stringResource(R.string.detail_open_less),
                        moreLabel = stringResource(R.string.detail_open_more),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(pluralStringResource(R.plurals.detail_open_days, days), style = AppType.Body14)
                }
            }

            PrimaryButton(
                text = stringResource(R.string.create_save),
                onClick = {
                    onCreate(
                        KnownProduct(
                            barcode = null, name = name.trim(), brand = null, imageUrl = imageUrl, packageSize = null,
                            emoji = emoji, location = location, usualDays = days.takeUnless { hasDate },
                        ),
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.padding(top = 24.dp),
            )
        }
    }

    if (pickingImage) {
        imagePicker(
            name, emoji, imageUrl != null,
            { url, picked -> imageUrl = url; emoji = picked; pickingImage = false },
            { pickingImage = false },
        )
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) AppColors.Ink else AppColors.AccentSoft,
        border = if (selected) null else BorderStroke(1.dp, AppColors.Accent.copy(alpha = 0.12f)),
        modifier = modifier,
    ) {
        Text(
            label,
            style = AppType.Label12.bold(),
            color = if (selected) AppColors.Surface else AppColors.Ink80,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
        )
    }
}

private const val TAPPER_EMOJI = "🥡"
private const val DEFAULT_DAYS = 3
private const val MAX_DAYS = 365

/** How long home cooking keeps: a few days in the fridge, about three months frozen, a day out. */
private fun tapperDays(location: StorageLocation): Int = when (location) {
    StorageLocation.FRIDGE -> 4
    StorageLocation.FREEZER -> 90
    StorageLocation.PANTRY -> 1
}
