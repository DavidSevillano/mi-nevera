package com.burixer85.minevera.widget

import com.burixer85.minevera.core.domain.TimeLeft
import com.burixer85.minevera.core.domain.Urgency
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.FoodItem
import com.burixer85.minevera.core.domain.model.StorageLocation
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class WidgetRowsTest {

    private val today = LocalDate.of(2026, 12, 18)

    private fun item(name: String, daysLeft: Long) = FoodItem(
        id = name.hashCode().toLong(), barcode = null, name = name, brand = null, imageUrl = null, packageSize = null,
        emoji = "🥛", expiryDate = today.plusDays(daysLeft), dateSource = DateSource.MANUAL,
        location = StorageLocation.FRIDGE, quantity = 1, addedAt = Instant.EPOCH,
    )

    @Test
    fun `the widget lists what expires first`() {
        val rows = widgetRows(
            listOf(item("Mermelada", 400), item("Leche", 0), item("Pollo", 1), item("Queso", 5), item("Pan", -2)),
            today,
            max = 4,
        )

        assertEquals(listOf("Pan", "Leche", "Pollo", "Queso"), rows.map { it.name })
        assertEquals(listOf(TimeLeft.Expired(2), TimeLeft.Today, TimeLeft.Tomorrow, TimeLeft.Days(5)), rows.map { it.timeLeft })
        assertEquals(listOf(Urgency.EXPIRED, Urgency.TODAY, Urgency.TOMORROW, Urgency.THIS_WEEK), rows.map { it.urgency })
    }

    @Test
    fun `an empty fridge gives no rows`() {
        assertEquals(emptyList<WidgetRow>(), widgetRows(emptyList(), today))
    }
}
