package com.burixer85.minevera.core.domain

import com.burixer85.minevera.core.domain.model.ConsumptionEvent
import com.burixer85.minevera.core.domain.model.ConsumptionOutcome
import com.burixer85.minevera.core.domain.model.MonthlyStats
import java.time.YearMonth
import java.time.ZoneId

/**
 * Units eaten on or before their expiry date count as saved; thrown units count as thrown.
 * Units eaten after expiring count as neither.
 */
fun monthlyStats(events: List<ConsumptionEvent>, month: YearMonth, zone: ZoneId): MonthlyStats {
    var saved = 0
    var thrown = 0
    for (event in events) {
        val day = event.at.atZone(zone).toLocalDate()
        if (YearMonth.from(day) != month) continue
        when (event.outcome) {
            ConsumptionOutcome.EATEN -> if (!day.isAfter(event.expiryDate)) saved += event.quantity
            ConsumptionOutcome.THROWN -> thrown += event.quantity
        }
    }
    return MonthlyStats(saved = saved, thrown = thrown)
}
