package com.burixer85.minevera.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class TimeLeftTest {

    private val today = LocalDate.of(2026, 12, 18)

    private fun left(days: Long) = timeLeft(today.plusDays(days), today)

    @Test
    fun `close dates are counted in days`() {
        assertEquals(TimeLeft.Expired(2), left(-2))
        assertEquals(TimeLeft.Today, left(0))
        assertEquals(TimeLeft.Tomorrow, left(1))
        assertEquals(TimeLeft.Days(5), left(5))
        assertEquals(TimeLeft.Days(30), left(30))
    }

    @Test
    fun `further dates are counted in rounded months`() {
        assertEquals(TimeLeft.Months(1), left(31))
        assertEquals(TimeLeft.Months(5), left(143))
        assertEquals(TimeLeft.Months(12), left(364))
    }

    @Test
    fun `a year or more is counted in whole years`() {
        assertEquals(TimeLeft.Years(1), left(365))
        assertEquals(TimeLeft.Years(2), left(970))
    }

    @Test
    fun `the date is short when it is near and has the year when it is far`() {
        assertEquals("10 may", shortDate(LocalDate.of(2027, 5, 10), today))
        assertEquals("16 dic", shortDate(LocalDate.of(2026, 12, 16), today))
        assertEquals("abr 2028", shortDate(LocalDate.of(2028, 4, 2), today))
    }
}
