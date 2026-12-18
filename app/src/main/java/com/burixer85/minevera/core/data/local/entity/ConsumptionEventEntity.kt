package com.burixer85.minevera.core.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.burixer85.minevera.core.domain.model.ConsumptionEvent
import com.burixer85.minevera.core.domain.model.ConsumptionOutcome
import java.time.Instant
import java.time.LocalDate

/** Kept apart from food_items so the stats survive when the item itself is gone. */
@Entity(tableName = "consumption_events", indices = [Index("at")])
data class ConsumptionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemName: String,
    val quantity: Int,
    val outcome: ConsumptionOutcome,
    val expiryDate: LocalDate,
    val at: Instant,
)

fun ConsumptionEventEntity.toDomain() = ConsumptionEvent(
    itemName = itemName, quantity = quantity, outcome = outcome, expiryDate = expiryDate, at = at,
)
