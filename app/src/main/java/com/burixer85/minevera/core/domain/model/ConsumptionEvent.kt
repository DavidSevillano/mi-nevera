package com.burixer85.minevera.core.domain.model

import java.time.Instant
import java.time.LocalDate

enum class ConsumptionOutcome { EATEN, THROWN }

/** A record of units leaving the fridge, kept so monthly stats survive the item's removal. */
data class ConsumptionEvent(
    val itemName: String,
    val quantity: Int,
    val outcome: ConsumptionOutcome,
    val expiryDate: LocalDate,
    val at: Instant,
)

data class MonthlyStats(val saved: Int, val thrown: Int)
