package com.burixer85.minevera.core.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class Urgency(val eatFirst: Boolean) {
    EXPIRED(eatFirst = true),
    TODAY(eatFirst = true),
    TOMORROW(eatFirst = true),
    THIS_WEEK(eatFirst = false),
    LATER(eatFirst = false),
}

fun daysLeft(expiry: LocalDate, today: LocalDate): Long = ChronoUnit.DAYS.between(today, expiry)

fun urgencyOf(expiry: LocalDate, today: LocalDate): Urgency {
    val days = daysLeft(expiry, today)
    return when {
        days < 0 -> Urgency.EXPIRED
        days == 0L -> Urgency.TODAY
        days == 1L -> Urgency.TOMORROW
        days <= 7 -> Urgency.THIS_WEEK
        else -> Urgency.LATER
    }
}
