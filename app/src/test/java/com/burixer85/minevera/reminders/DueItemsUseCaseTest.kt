package com.burixer85.minevera.reminders

import com.burixer85.minevera.testing.FakeFoodRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class DueItemsUseCaseTest {

    private val clock = Clock.fixed(Instant.parse("2026-12-18T10:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 12, 18)

    @Test
    fun `due items include today and tomorrow but not expired or later`() = runTest {
        val repo = FakeFoodRepository(clock)
        repo.add("Caducado", today.minusDays(1))
        repo.add("Leche", today)
        repo.add("Pollo", today.plusDays(1))
        repo.add("Queso", today.plusDays(2))

        val due = DueItemsUseCase(repo, clock)()

        assertEquals(listOf("Leche", "Pollo"), due.map { it.name })
    }
}
