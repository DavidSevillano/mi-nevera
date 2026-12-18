package com.burixer85.minevera.core.presentation.component

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.burixer85.minevera.R
import com.burixer85.minevera.core.domain.TimeLeft
import com.burixer85.minevera.core.domain.Urgency
import com.burixer85.minevera.core.presentation.theme.AppColors

/** Traffic light: red for what must be eaten now, amber for this week, green for what keeps. */
@Composable
@ReadOnlyComposable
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

/** "Quedan 5 días", "Quedan 5 meses", "Más de 1 año"… */
@Composable
fun timeLeftLabel(left: TimeLeft): String = when (left) {
    is TimeLeft.Expired -> pluralStringResource(R.plurals.expired_days_ago, left.days.toInt(), left.days.toInt())
    TimeLeft.Today -> stringResource(R.string.expires_today)
    TimeLeft.Tomorrow -> stringResource(R.string.expires_tomorrow)
    is TimeLeft.Days -> pluralStringResource(R.plurals.time_left_days, left.days.toInt(), left.days.toInt())
    is TimeLeft.Months -> pluralStringResource(R.plurals.time_left_months, left.months.toInt(), left.months.toInt())
    is TimeLeft.Years -> pluralStringResource(R.plurals.time_left_years, left.years.toInt(), left.years.toInt())
}

/** [timeLeftLabel] outside the app's screens, e.g. on the home-screen widget. */
fun Resources.timeLeftText(left: TimeLeft): String = when (left) {
    is TimeLeft.Expired -> getQuantityString(R.plurals.expired_days_ago, left.days.toInt(), left.days.toInt())
    TimeLeft.Today -> getString(R.string.expires_today)
    TimeLeft.Tomorrow -> getString(R.string.expires_tomorrow)
    is TimeLeft.Days -> getQuantityString(R.plurals.time_left_days, left.days.toInt(), left.days.toInt())
    is TimeLeft.Months -> getQuantityString(R.plurals.time_left_months, left.months.toInt(), left.months.toInt())
    is TimeLeft.Years -> getQuantityString(R.plurals.time_left_years, left.years.toInt(), left.years.toInt())
}
