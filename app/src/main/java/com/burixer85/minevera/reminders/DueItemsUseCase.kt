package com.burixer85.minevera.reminders

import com.burixer85.minevera.core.domain.daysLeft
import com.burixer85.minevera.core.domain.model.FoodItem
import com.burixer85.minevera.core.domain.repository.FoodRepository
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Products that expire today or tomorrow: what the daily reminder talks about. */
class DueItemsUseCase @Inject constructor(
    private val repo: FoodRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(): List<FoodItem> {
        val today = LocalDate.now(clock)
        return repo.observeItems().first().filter { daysLeft(it.expiryDate, today) in 0..1 }
    }
}
