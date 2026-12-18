package com.burixer85.minevera.done.presentation

import com.burixer85.minevera.core.domain.model.ConsumptionOutcome
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.MonthlyStats
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.review.domain.LastSaveHolder
import com.burixer85.minevera.review.domain.SaveSummary
import com.burixer85.minevera.scan.domain.Confidence
import com.burixer85.minevera.scan.domain.ScannedItem
import com.burixer85.minevera.testing.FakeFoodRepository
import com.burixer85.minevera.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class DoneViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    // Friday 18 December 2026
    private val clock = Clock.fixed(Instant.parse("2026-12-18T10:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 12, 18)

    private fun chicken(expiry: LocalDate) = ScannedItem(
        tempId = 1, barcode = null, name = "Pechuga de pollo", brand = null, imageUrl = null, packageSize = null,
        emoji = "🍗", expiryDate = expiry, dateSource = DateSource.SCANNED, confidence = Confidence.HIGH,
        location = StorageLocation.FRIDGE, quantity = 1,
    )

    private fun viewModel(summary: SaveSummary?, repo: FakeFoodRepository) =
        DoneViewModel(LastSaveHolder().apply { this.summary = summary }, repo, clock)

    @Test
    fun `duration over a minute shows minutes and seconds`() {
        assertEquals("1 min 40 s", formatDuration(Duration.ofSeconds(100)))
        assertEquals("40 s", formatDuration(Duration.ofSeconds(40)))
        assertEquals("2 min", formatDuration(Duration.ofSeconds(120)))
    }

    @Test
    fun `reminder is the day before expiry`() {
        assertEquals("el lunes", reminderDayText(LocalDate.of(2026, 12, 22), today))
        assertEquals("hoy", reminderDayText(today.plusDays(1), today))
        assertNull(reminderDayText(today, today))
    }

    @Test
    fun `state carries the summary and this month's stats`() = runTest {
        val repo = FakeFoodRepository(clock)
        repo.add("Leche", today, quantity = 3)
        repo.consume(repo.items.value.single().id, 2, ConsumptionOutcome.EATEN)
        val vm = viewModel(SaveSummary(6, Duration.ofSeconds(100), chicken(LocalDate.of(2026, 12, 22))), repo)

        val state = vm.state.first { it.count > 0 }

        assertEquals(6, state.count)
        assertEquals("1 min 40 s", state.durationText)
        assertEquals("el lunes", state.reminderDayText)
        assertEquals("Pechuga de pollo", state.firstExpiring!!.name)
        assertEquals(MonthlyStats(saved = 2, thrown = 0), state.stats)
    }
}
