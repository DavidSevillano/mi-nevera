package com.burixer85.minevera.scan.presentation.component

import com.burixer85.minevera.core.domain.model.KnownProduct
import com.burixer85.minevera.core.presentation.component.ProductThumb
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Icon
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.burixer85.minevera.R
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.presentation.component.DateChip
import com.burixer85.minevera.core.presentation.component.ExpiryDatePickerDialog
import com.burixer85.minevera.core.presentation.component.LocationChips
import com.burixer85.minevera.core.presentation.component.PrimaryButton
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.AppType
import com.burixer85.minevera.core.presentation.theme.bold
import com.burixer85.minevera.scan.domain.FreshProduce
import com.burixer85.minevera.scan.domain.FreshProduceCatalog
import java.time.LocalDate

private const val DEFAULT_MANUAL_DAYS = 7L

/** Name, date and place for a product added without the camera. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualEntrySheet(
    today: LocalDate,
    onAdd: (String, LocalDate, StorageLocation) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(today.plusDays(DEFAULT_MANUAL_DAYS)) }
    var location by remember { mutableStateOf(StorageLocation.FRIDGE) }
    var pickingDate by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppColors.Surface,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 16.dp)
                .testTag("manual-entry-sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.scan_manual_add), style = AppType.Title17)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text(stringResource(R.string.manual_name)) },
                textStyle = AppType.Body14,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AppColors.Accent),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.manual_expiry), style = AppType.Body14, modifier = Modifier.weight(1f))
                DateChip(date, onClick = { pickingDate = true })
            }
            LocationChips(location, onSelect = { location = it })
            PrimaryButton(
                text = stringResource(R.string.manual_add_button),
                onClick = { onAdd(name, date, location) },
                enabled = name.isNotBlank(),
            )
        }
    }
    if (pickingDate) {
        ExpiryDatePickerDialog(date, onPick = { date = it }, onDismiss = { pickingDate = false })
    }
}

/**
 * Everything that has no barcode: the user's own products first (a tap adds them), then fresh produce with an
 * estimated date, and the way to make a new product or a tapper.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoCodeSheet(
    ownProducts: List<KnownProduct>,
    onPickOwn: (KnownProduct) -> Unit,
    onPickFresh: (FreshProduce, String) -> Unit,
    onCreate: () -> Unit,
    onTapper: () -> Unit,
    onDismiss: () -> Unit,
) {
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
            Text(stringResource(R.string.no_code_title), style = AppType.Title17)
            Text(
                stringResource(R.string.no_code_body),
                style = AppType.Label12,
                color = AppColors.Ink60,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 16.dp)) {
                CreateButton("＋", stringResource(R.string.create_product), onCreate, Modifier.weight(1f))
                CreateButton("🥡", stringResource(R.string.create_tapper), onTapper, Modifier.weight(1f))
            }
            if (ownProducts.isNotEmpty()) {
                SheetSection(stringResource(R.string.no_code_mine))
                ownProducts.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                        row.forEach { product ->
                            val hint = product.usualDays?.let { pluralStringResource(R.plurals.no_code_lasts, it, it) }
                                ?: stringResource(R.string.no_code_has_date)
                            OwnTile(product, hint, { onPickOwn(product) }, Modifier.weight(1f))
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            SheetSection(stringResource(R.string.no_code_others))
            FreshProduceCatalog.items.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                    row.forEach { produce ->
                        val name = stringResource(produce.nameRes)
                        Tile(
                            produce.emoji, name,
                            pluralStringResource(R.plurals.fresh_days, produce.days, produce.days),
                            { onPickFresh(produce, name) },
                            Modifier.weight(1f),
                        )
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun SheetSection(title: String) {
    Text(title, style = AppType.Label12.bold(), color = AppColors.Ink60, modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
private fun CreateButton(icon: String, label: String, onClick: () -> Unit, modifier: Modifier) {
    Surface(onClick = onClick, shape = RoundedCornerShape(16.dp), color = AppColors.AccentSoft, modifier = modifier.heightIn(min = 52.dp)) {
        // Two lines rather than a cut label when the phone uses a large font.
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            Text(icon, style = AppType.Title17, color = AppColors.Accent)
            Spacer(Modifier.width(6.dp))
            Text(label, style = AppType.Body14.bold(), color = AppColors.Accent, textAlign = TextAlign.Center, maxLines = 2)
        }
    }
}

@Composable
private fun OwnTile(product: KnownProduct, hint: String, onClick: () -> Unit, modifier: Modifier) {
    Surface(onClick = onClick, shape = RoundedCornerShape(16.dp), color = AppColors.Background, modifier = modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
        ) {
            ProductThumb(product.emoji, product.imageUrl, size = 40.dp)
            Spacer(Modifier.height(4.dp))
            Text(product.name, style = AppType.Label12.bold(), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(hint, style = AppType.Label12, color = AppColors.Ink60, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun Tile(emoji: String, name: String, hint: String?, onClick: () -> Unit, modifier: Modifier) {
    Surface(onClick = onClick, shape = RoundedCornerShape(16.dp), color = AppColors.Background, modifier = modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
        ) {
            Text(emoji, fontSize = 28.sp)
            Spacer(Modifier.height(4.dp))
            Text(name, style = AppType.Label12.bold(), textAlign = TextAlign.Center, maxLines = 1)
            Text(hint.orEmpty(), style = AppType.Label12, color = AppColors.Ink60)
        }
    }
}

/** Products saved before: picking one skips the barcode, so only its date is left to scan. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KnownProductsSheet(
    products: List<KnownProduct>,
    onPick: (KnownProduct) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val shown = remember(products, query) {
        val text = query.trim()
        if (text.isEmpty()) products
        else products.filter { it.name.contains(text, ignoreCase = true) || it.brand?.contains(text, ignoreCase = true) == true }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppColors.Surface,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(stringResource(R.string.known_title), style = AppType.Title17)
            Text(
                stringResource(R.string.known_body),
                style = AppType.Label12,
                color = AppColors.Ink60,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.known_search), style = AppType.Body14) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = AppColors.Ink60) },
                textStyle = AppType.Body14,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AppColors.Accent,
                    unfocusedBorderColor = AppColors.Divider,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            if (shown.isEmpty()) {
                Text(
                    stringResource(R.string.known_none),
                    style = AppType.Body14,
                    color = AppColors.Ink60,
                    modifier = Modifier.padding(vertical = 24.dp).align(Alignment.CenterHorizontally),
                )
            }
            LazyColumn(Modifier.padding(top = 8.dp).heightIn(max = 420.dp)) {
                items(shown, key = { it.barcode ?: "name:" + it.name }) { product ->
                    KnownProductRow(product, onClick = { onPick(product) })
                }
            }
        }
    }
}

@Composable
private fun KnownProductRow(product: KnownProduct, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
    ) {
        ProductThumb(product.emoji, product.imageUrl, size = 44.dp)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(product.name, style = AppType.Body14.bold(), maxLines = 1, overflow = TextOverflow.Ellipsis)
            val details = listOfNotNull(product.brand, product.packageSize).joinToString(" · ")
            if (details.isNotEmpty()) {
                Text(details, style = AppType.Label12, color = AppColors.Ink60, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
