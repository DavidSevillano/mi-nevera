package com.burixer85.minevera.reminders

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDateTime

class ReminderSchedulerTest {

    @Test
    fun `before the reminder hour waits until it today`() {
        assertEquals(Duration.ofHours(1), initialDelay(LocalDateTime.of(2026, 12, 18, 8, 0), 9))
    }

    @Test
    fun `exactly at the reminder hour waits a full day`() {
        assertEquals(Duration.ofHours(24), initialDelay(LocalDateTime.of(2026, 12, 18, 9, 0), 9))
    }

    @Test
    fun `after the reminder hour waits until it tomorrow`() {
        assertEquals(Duration.ofMinutes(630), initialDelay(LocalDateTime.of(2026, 12, 18, 22, 30), 9))
    }
}
