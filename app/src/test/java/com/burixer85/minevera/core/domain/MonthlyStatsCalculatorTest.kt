package com.burixer85.minevera.core.domain

import com.burixer85.minevera.core.domain.model.ConsumptionEvent
import com.burixer85.minevera.core.domain.model.ConsumptionOutcome.EATEN
import com.burixer85.minevera.core.domain.model.ConsumptionOutcome.THROWN
import com.burixer85.minevera.core.domain.model.MonthlyStats
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class MonthlyStatsCalculatorTest {

    private val december = YearMonth.of(2026, 12)

    private fun at(day: Int, month: Int = 12): Instant =
        LocalDate.of(2026, month, day).atTime(12, 0).toInstant(ZoneOffset.UTC)

    @Test
    fun `eaten on or before expiry counts as saved`() {
        val events = listOf(
            ConsumptionEvent("Yogur", 1, EATEN, expiryDate = LocalDate.of(2026, 12, 10), at = at(9)),
            ConsumptionEvent("Leche", 1, EATEN, expiryDate = LocalDate.of(2026, 12, 10), at = at(10)),
        )

        assertEquals(MonthlyStats(saved = 2, thrown = 0), monthlyStats(events, december, ZoneOffset.UTC))
    }

    @Test
    fun `eaten after expiry is neither saved nor thrown`() {
        val events = listOf(
            ConsumptionEvent("Queso", 1, EATEN, expiryDate = LocalDate.of(2026, 12, 10), at = at(12)),
        )

        assertEquals(MonthlyStats(saved = 0, thrown = 0), monthlyStats(events, december, ZoneOffset.UTC))
    }

    @Test
    fun `thrown units are counted`() {
        val events = listOf(
            ConsumptionEvent("Pollo", 3, THROWN, expiryDate = LocalDate.of(2026, 12, 10), at = at(12)),
        )

        assertEquals(MonthlyStats(saved = 0, thrown = 3), monthlyStats(events, december, ZoneOffset.UTC))
    }

    @Test
    fun `events from other months are ignored`() {
        val events = listOf(
            ConsumptionEvent("Pan", 2, EATEN, expiryDate = LocalDate.of(2026, 11, 30), at = at(20, month = 11)),
            ConsumptionEvent("Pan", 2, EATEN, expiryDate = LocalDate.of(2026, 12, 30), at = at(5)),
            ConsumptionEvent("Pan", 3, THROWN, expiryDate = LocalDate.of(2026, 12, 1), at = at(2)),
        )

        assertEquals(MonthlyStats(saved = 2, thrown = 3), monthlyStats(events, december, ZoneOffset.UTC))
    }
}
