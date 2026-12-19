package com.burixer85.minevera.home.presentation.component

import com.burixer85.minevera.home.presentation.HomeSummary
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import com.burixer85.minevera.core.domain.shortDate
import com.burixer85.minevera.core.domain.timeLeft
import com.burixer85.minevera.core.presentation.component.timeLeftLabel
import com.burixer85.minevera.core.presentation.component.urgencyColor
import com.burixer85.minevera.core.presentation.component.ProductThumb
import com.burixer85.minevera.core.presentation.component.card
import com.burixer85.minevera.core.presentation.component.eatFirstLabel
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.AppType
import com.burixer85.minevera.core.presentation.theme.bold
import com.burixer85.minevera.core.presentation.theme.tabular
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
            TrafficDot(AppColors.Danger)
            Spacer(Modifier.width(8.dp))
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
                    WithOpenedTag(row.opened) {
                        Text(
                            eatFirstLabel(row.urgency, row.daysLeft),
                            style = AppType.Label12.bold(),
                            color = AppColors.Danger,
                        )
                    }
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
                    val left = timeLeftLabel(timeLeft(today.plusDays(row.daysLeft), today))
                    WithOpenedTag(row.opened) {
                        Text(
                            if (row.estimated) stringResource(R.string.estimated_suffix, left) else left,
                            style = AppType.Body14.bold(),
                            color = urgencyColor(row.urgency),
                        )
                    }
                }
                Text(
                    shortDate(today.plusDays(row.daysLeft), today),
                    style = AppType.Label12.tabular(),
                    color = AppColors.Ink60,
                )
            }
        }
    }
}

/**
 * [timeLeft] followed by an "Abierto" tag on an opened pack; the tag moves under it, whole, when a large font leaves
 * no room beside it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WithOpenedTag(opened: Boolean, timeLeft: @Composable () -> Unit) {
    if (!opened) return timeLeft()
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        timeLeft()
        OpenedTag()
    }
}

/** Marks a pack that has been opened, so its shorter date makes sense at a glance. */
@Composable
private fun OpenedTag(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.item_opened),
        style = AppType.Label12.bold(),
        color = AppColors.Accent,
        maxLines = 1,
        softWrap = false,
        modifier = modifier.background(AppColors.AccentSoft, RoundedCornerShape(8.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun displayName(row: ItemRow): String =
    if (row.quantity > 1) stringResource(R.string.quantity_suffix, row.name, row.quantity) else row.name

fun locationLabel(location: StorageLocation): Int = when (location) {
    StorageLocation.FRIDGE -> R.string.location_fridge
    StorageLocation.FREEZER -> R.string.location_freezer
    StorageLocation.PANTRY -> R.string.location_pantry
}

/** The traffic-light colour of a section: red, amber or green. */
@Composable
fun TrafficDot(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(12.dp).background(color, CircleShape))
}

/** One sentence at the top that says whether anything needs eating soon, in the colour of the most urgent. */
@Composable
fun SummaryBanner(summary: HomeSummary, modifier: Modifier = Modifier) {
    val (text, color, background, icon) = when {
        summary.eatNow > 0 -> Banner(
            pluralStringResource(R.plurals.home_summary_now, summary.eatNow, summary.eatNow),
            AppColors.Danger, AppColors.DangerBg, Icons.Rounded.ErrorOutline,
        )
        summary.thisWeek > 0 -> Banner(
            pluralStringResource(R.plurals.home_summary_week, summary.thisWeek, summary.thisWeek),
            AppColors.Warn, AppColors.WarnBg, Icons.Rounded.Schedule,
        )
        else -> Banner(stringResource(R.string.home_summary_none), AppColors.Ok, AppColors.OkBg, Icons.Rounded.CheckCircle)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .background(background, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Text(text, style = AppType.Body14.bold(), color = color)
    }
}

private data class Banner(val text: String, val color: Color, val background: Color, val icon: ImageVector)
