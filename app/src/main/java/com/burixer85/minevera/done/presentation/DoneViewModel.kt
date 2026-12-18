package com.burixer85.minevera.done.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.burixer85.minevera.core.domain.model.MonthlyStats
import com.burixer85.minevera.core.domain.repository.FoodRepository
import com.burixer85.minevera.review.domain.LastSaveHolder
import com.burixer85.minevera.scan.domain.ScannedItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import javax.inject.Inject

data class DoneUiState(
    val count: Int,
    val durationText: String,
    val firstExpiring: ScannedItem?,
    val reminderDayText: String?,
    val stats: MonthlyStats,
)

@HiltViewModel
class DoneViewModel @Inject constructor(
    lastSave: LastSaveHolder,
    repo: FoodRepository,
    clock: Clock,
) : ViewModel() {

    private val summaryState: DoneUiState = run {
        val summary = lastSave.summary
        val today = LocalDate.now(clock)
        DoneUiState(
            count = summary?.count ?: 0,
            durationText = formatDuration(summary?.duration ?: Duration.ZERO),
            firstExpiring = summary?.firstExpiring,
            reminderDayText = summary?.firstExpiring?.let { reminderDayText(it.expiryDate, today) },
            stats = MonthlyStats(saved = 0, thrown = 0),
        )
    }

    val state: StateFlow<DoneUiState> = repo.observeMonthlyStats(YearMonth.now(clock))
        .map { summaryState.copy(stats = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), summaryState)
}

private val SPANISH = Locale.forLanguageTag("es-ES")
private val WEEKDAY = DateTimeFormatter.ofPattern("EEEE", SPANISH)
private val DAY_MONTH = DateTimeFormatter.ofPattern("d MMM", SPANISH)

/** "1 min 40 s", "40 s" or "2 min". */
fun formatDuration(duration: Duration): String {
    val minutes = duration.toMinutes()
    val seconds = duration.seconds % 60
    return when {
        minutes == 0L -> "$seconds s"
        seconds == 0L -> "$minutes min"
        else -> "$minutes min $seconds s"
    }
}

/**
 * When the expiry reminder fires: the day before [expiry]. "hoy" if that is today, the weekday
 * within the coming week ("el lunes"), the date further out, and null once it is too late.
 */
fun reminderDayText(expiry: LocalDate, today: LocalDate): String? {
    val reminder = expiry.minusDays(1)
    val days = ChronoUnit.DAYS.between(today, reminder)
    return when {
        days < 0 -> null
        days == 0L -> "hoy"
        days < 7 -> "el ${reminder.format(WEEKDAY)}"
        else -> "el ${reminder.format(DAY_MONTH)}"
    }
}
