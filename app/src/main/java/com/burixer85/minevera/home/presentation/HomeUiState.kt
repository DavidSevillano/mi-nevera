package com.burixer85.minevera.home.presentation

import com.burixer85.minevera.core.domain.Urgency
import com.burixer85.minevera.core.domain.model.StorageLocation
import java.time.LocalDate

data class ItemRow(
    val id: Long,
    val name: String,
    val emoji: String,
    val imageUrl: String?,
    val quantity: Int,
    val location: StorageLocation,
    val urgency: Urgency,
    val daysLeft: Long,
    val estimated: Boolean,
    val opened: Boolean = false,
)

enum class LocationFilter { ALL, FRIDGE, FREEZER, PANTRY }

data class HomeUiState(
    val isLoading: Boolean = true,
    val today: LocalDate,
    val filter: LocationFilter = LocationFilter.ALL,
    val counts: Map<LocationFilter, Int> = LocationFilter.entries.associateWith { 0 },
    val query: String = "",
    val eatFirst: List<ItemRow> = emptyList(),
    val thisWeek: List<ItemRow> = emptyList(),
    val later: List<ItemRow> = emptyList(),
    val isEmpty: Boolean = false,
    val summary: HomeSummary = HomeSummary(),
)

/** What the banner at the top says, over the whole fridge whatever the filter: how many products to eat now and this week. */
data class HomeSummary(val eatNow: Int = 0, val thisWeek: Int = 0)
