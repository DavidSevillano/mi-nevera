package com.burixer85.minevera.core.presentation.component

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.burixer85.minevera.R
import com.burixer85.minevera.core.domain.Urgency
import com.burixer85.minevera.core.presentation.theme.AppColors
import com.burixer85.minevera.core.presentation.theme.AppType
import com.burixer85.minevera.core.presentation.theme.tabular
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

fun urgencyColor(urgency: Urgency): Color = when (urgency) {
    Urgency.EXPIRED, Urgency.TODAY, Urgency.TOMORROW -> AppColors.Danger
    Urgency.THIS_WEEK -> AppColors.Warn
    Urgency.LATER -> AppColors.Ok
}

/** "Caduca hoy", "Caduca mañana" or "Caducado hace N días" for items that must be eaten now. */
@Composable
fun eatFirstLabel(urgency: Urgency, daysLeft: Long): String = when (urgency) {
    Urgency.TODAY -> stringResource(R.string.expires_today)
    Urgency.TOMORROW -> stringResource(R.string.expires_tomorrow)
    else -> {
        val days = (-daysLeft).toInt()
        pluralStringResource(R.plurals.expired_days_ago, days, days)
    }
}

/**
 * The number of days is the value people scan for, so it is the big element and the unit is
 * secondary. Past two months the date itself says more than a large day count.
 */
@Composable
fun DaysLeft(urgency: Urgency, daysLeft: Long, today: LocalDate, modifier: Modifier = Modifier) {
    val color = urgencyColor(urgency)
    Column(modifier = modifier, horizontalAlignment = Alignment.End) {
        if (daysLeft > 60) {
            Text(
                text = today.plusDays(daysLeft).format(MONTH_YEAR),
                style = AppType.Label12.tabular(),
                color = color,
            )
        } else {
            Text(text = daysLeft.toString(), style = AppType.Title17.tabular(), color = color)
            Text(
                text = pluralStringResource(R.plurals.days_unit, daysLeft.toInt(), daysLeft.toInt()),
                style = AppType.Label12,
                color = color,
            )
        }
    }
}

private val MONTH_YEAR = DateTimeFormatter.ofPattern("MMM yyyy", Locale.forLanguageTag("es-ES"))
