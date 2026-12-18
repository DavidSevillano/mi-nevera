package com.burixer85.minevera.home.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.burixer85.minevera.R
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.AppType
import com.burixer85.minevera.core.presentation.theme.bold
import com.burixer85.minevera.core.presentation.theme.tabular
import com.burixer85.minevera.home.presentation.LocationFilter

@Composable
fun LocationFilterRow(
    selected: LocationFilter,
    counts: Map<LocationFilter, Int>,
    onSelect: (LocationFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(LocationFilter.entries) { filter ->
            val isSelected = filter == selected
            val shape = RoundedCornerShape(12.dp)
            Text(
                text = "${stringResource(filter.label())} · ${counts[filter] ?: 0}",
                style = AppType.Label12.bold().tabular(),
                color = if (isSelected) AppColors.Surface else AppColors.Ink80,
                modifier = Modifier
                    .clip(shape)
                    .background(if (isSelected) AppColors.Ink else AppColors.AccentSoft, shape)
                    .clickable(role = Role.Tab) { onSelect(filter) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

fun LocationFilter.label(): Int = when (this) {
    LocationFilter.ALL -> R.string.filter_all
    LocationFilter.FRIDGE -> R.string.location_fridge
    LocationFilter.FREEZER -> R.string.location_freezer
    LocationFilter.PANTRY -> R.string.location_pantry
}
