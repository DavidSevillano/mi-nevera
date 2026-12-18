package com.burixer85.minevera.core.domain

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/**
 * How long a product has left, in the unit people think in: days while it is close, then
 * months, then years ("quedan 5 meses" reads at a glance, "143 días" does not).
 */
sealed interface TimeLeft {
    data class Expired(val days: Long) : TimeLeft
    data object Today : TimeLeft
    data object Tomorrow : TimeLeft
    data class Days(val days: Long) : TimeLeft
    data class Months(val months: Long) : TimeLeft
    data class Years(val years: Long) : TimeLeft
}

fun timeLeft(expiry: LocalDate, today: LocalDate): TimeLeft {
    val days = daysLeft(expiry, today)
    return when {
        days < 0 -> TimeLeft.Expired(-days)
        days == 0L -> TimeLeft.Today
        days == 1L -> TimeLeft.Tomorrow
        days <= DAYS_SHOWN_AS_DAYS -> TimeLeft.Days(days)
        days < DAYS_IN_YEAR -> TimeLeft.Months((days + DAYS_IN_MONTH / 2) / DAYS_IN_MONTH)
        else -> TimeLeft.Years(days / DAYS_IN_YEAR)
    }
}

/** "10 may" for a date within the coming months, "abr 2028" once the year matters. */
fun shortDate(date: LocalDate, today: LocalDate): String =
    date.format(if (abs(daysLeft(date, today)) <= DAYS_WITHOUT_YEAR) DAY_MONTH else MONTH_YEAR)

private const val DAYS_SHOWN_AS_DAYS = 30L
private const val DAYS_IN_MONTH = 30L
private const val DAYS_IN_YEAR = 365L
private const val DAYS_WITHOUT_YEAR = 300L
private val SPANISH = Locale.forLanguageTag("es-ES")
private val DAY_MONTH = DateTimeFormatter.ofPattern("d MMM", SPANISH)
private val MONTH_YEAR = DateTimeFormatter.ofPattern("MMM yyyy", SPANISH)
