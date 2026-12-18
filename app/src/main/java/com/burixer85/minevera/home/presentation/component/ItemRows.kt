package com.burixer85.minevera.home.presentation.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.burixer85.minevera.R
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.presentation.component.DaysLeft
import com.burixer85.minevera.core.presentation.component.ProductThumb
import com.burixer85.minevera.core.presentation.component.card
import com.burixer85.minevera.core.presentation.component.eatFirstLabel
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.AppType
import com.burixer85.minevera.core.presentation.theme.bold
import com.burixer85.minevera.home.presentation.ItemRow
import java.time.LocalDate

@Composable
fun EatFirstCard(
    rows: List<ItemRow>,
    onEatOne: (Long) -> Unit,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().card().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.home_eat_first), style = AppType.Title17, modifier = Modifier.weight(1f))
            Text(
                pluralStringResource(R.plurals.home_products_count, rows.size, rows.size),
                style = AppType.Label12,
                color = AppColors.Ink60,
            )
        }
        rows.forEach { row ->
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onOpen(row.id) },
            ) {
                ProductThumb(row.emoji, row.imageUrl, size = 48.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        displayName(row),
                        style = AppType.Body14.bold(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        eatFirstLabel(row.urgency, row.daysLeft),
                        style = AppType.Label12.bold(),
                        color = AppColors.Danger,
                    )
                }
                Spacer(Modifier.width(8.dp))
                EatButton(onClick = { onEatOne(row.id) })
            }
        }
    }
}

@Composable
private fun EatButton(onClick: () -> Unit) {
    val description = stringResource(R.string.mark_eaten)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = AppColors.AccentSoft,
        border = BorderStroke(1.dp, AppColors.Accent.copy(alpha = 0.12f)),
        modifier = Modifier.size(48.dp),
    ) {
        Icon(
            Icons.Rounded.Check,
            contentDescription = description,
            tint = AppColors.Accent,
            modifier = Modifier.padding(12.dp),
        )
    }
}

@Composable
fun ItemListCard(
    rows: List<ItemRow>,
    today: LocalDate,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().card(radius = 20.dp, elevation = 4.dp).padding(horizontal = 16.dp, vertical = 4.dp)) {
        rows.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider(color = AppColors.Divider)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(row.id) }
                    .padding(vertical = 12.dp),
            ) {
                ProductThumb(row.emoji, row.imageUrl, size = 40.dp)
                Column(Modifier.weight(1f)) {
                    Text(displayName(row), style = AppType.Body14.bold(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val location = stringResource(locationLabel(row.location))
                    Text(
                        if (row.estimated) stringResource(R.string.estimated_suffix, location) else location,
                        style = AppType.Label12,
                        color = AppColors.Ink60,
                    )
                }
                DaysLeft(row.urgency, row.daysLeft, today)
            }
        }
    }
}

@Composable
private fun displayName(row: ItemRow): String =
    if (row.quantity > 1) stringResource(R.string.quantity_suffix, row.name, row.quantity) else row.name

fun locationLabel(location: StorageLocation): Int = when (location) {
    StorageLocation.FRIDGE -> R.string.location_fridge
    StorageLocation.FREEZER -> R.string.location_freezer
    StorageLocation.PANTRY -> R.string.location_pantry
}
