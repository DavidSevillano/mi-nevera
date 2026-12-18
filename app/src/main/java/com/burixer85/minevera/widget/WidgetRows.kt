package com.burixer85.minevera.widget

import com.burixer85.minevera.core.domain.TimeLeft
import com.burixer85.minevera.core.domain.Urgency
import com.burixer85.minevera.core.domain.model.FoodItem
import com.burixer85.minevera.core.domain.timeLeft
import com.burixer85.minevera.core.domain.urgencyOf
import java.time.LocalDate

/** One product on the home-screen widget. */
data class WidgetRow(val name: String, val timeLeft: TimeLeft, val urgency: Urgency)

/** What expires first, oldest first, at most [max] of them. */
fun widgetRows(items: List<FoodItem>, today: LocalDate, max: Int = MAX_ROWS): List<WidgetRow> =
    items.sortedBy { it.expiryDate }
        .take(max)
        .map { WidgetRow(it.name, timeLeft(it.expiryDate, today), urgencyOf(it.expiryDate, today)) }

private const val MAX_ROWS = 4
