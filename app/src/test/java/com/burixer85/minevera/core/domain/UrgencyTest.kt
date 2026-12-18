package com.burixer85.minevera.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class UrgencyTest {

    private val today = LocalDate.of(2026, 12, 18)

    @Test
    fun `yesterday is expired`() {
        assertEquals(Urgency.EXPIRED, urgencyOf(LocalDate.of(2026, 12, 17), today))
    }

    @Test
    fun `today and tomorrow get their own urgency`() {
        assertEquals(Urgency.TODAY, urgencyOf(today, today))
        assertEquals(Urgency.TOMORROW, urgencyOf(today.plusDays(1), today))
    }

    @Test
    fun `two to seven days is this week`() {
        assertEquals(Urgency.THIS_WEEK, urgencyOf(today.plusDays(2), today))
        assertEquals(Urgency.THIS_WEEK, urgencyOf(today.plusDays(7), today))
    }

    @Test
    fun `eight days or more is later`() {
        assertEquals(Urgency.LATER, urgencyOf(today.plusDays(8), today))
    }

    @Test
    fun `eat first covers expired, today and tomorrow`() {
        assertEquals(
            listOf(Urgency.EXPIRED, Urgency.TODAY, Urgency.TOMORROW),
            Urgency.entries.filter { it.eatFirst },
        )
    }

    @Test
    fun `days left is negative once expired`() {
        assertEquals(-3L, daysLeft(LocalDate.of(2026, 12, 15), today))
        assertEquals(10L, daysLeft(LocalDate.of(2026, 12, 28), today))
    }
}
