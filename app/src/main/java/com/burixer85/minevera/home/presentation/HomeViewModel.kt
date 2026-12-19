package com.burixer85.minevera.home.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.burixer85.minevera.core.domain.Urgency
import com.burixer85.minevera.core.domain.daysLeft
import com.burixer85.minevera.core.domain.model.ConsumptionOutcome
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.FoodItem
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.domain.repository.FoodRepository
import com.burixer85.minevera.core.domain.urgencyOf
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.Normalizer
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repo: FoodRepository,
    private val clock: Clock,
) : ViewModel() {

    private val filter = MutableStateFlow(LocationFilter.ALL)
    private val query = MutableStateFlow("")

    val state: StateFlow<HomeUiState> =
        combine(repo.observeItems(), filter, query) { items, filter, query ->
            buildState(items, filter, query, LocalDate.now(clock))
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState(today = LocalDate.now(clock)),
        )

    fun onFilter(filter: LocationFilter) {
        this.filter.value = filter
    }

    fun onQuery(text: String) {
        query.value = text
    }

    fun onEatOne(id: Long) {
        viewModelScope.launch { repo.consume(id, 1, ConsumptionOutcome.EATEN) }
    }

    fun onLoadSample() {
        viewModelScope.launch { repo.saveShopping(sampleShopping(LocalDate.now(clock))) }
    }

    private fun buildState(
        items: List<FoodItem>,
        filter: LocationFilter,
        query: String,
        today: LocalDate,
    ): HomeUiState {
        val counts = LocationFilter.entries.associateWith { f -> items.count { it.matches(f) } }
        val needle = query.normalizedForSearch()
        val rows = items
            .filter { it.matches(filter) && (needle.isEmpty() || it.name.normalizedForSearch().contains(needle)) }
            .sortedWith(compareBy({ it.expiryDate }, { it.name }))
            .map { it.toRow(today) }

        return HomeUiState(
            isLoading = false,
            today = today,
            filter = filter,
            counts = counts,
            query = query,
            eatFirst = rows.filter { it.urgency.eatFirst },
            thisWeek = rows.filter { it.urgency == Urgency.THIS_WEEK },
            later = rows.filter { it.urgency == Urgency.LATER },
            isEmpty = items.isEmpty(),
            summary = items.map { urgencyOf(it.expiryDate, today) }.let { all ->
                HomeSummary(eatNow = all.count { it.eatFirst }, thisWeek = all.count { it == Urgency.THIS_WEEK })
            },
        )
    }

    private fun FoodItem.matches(filter: LocationFilter) = when (filter) {
        LocationFilter.ALL -> true
        LocationFilter.FRIDGE -> location == StorageLocation.FRIDGE
        LocationFilter.FREEZER -> location == StorageLocation.FREEZER
        LocationFilter.PANTRY -> location == StorageLocation.PANTRY
    }

    private fun FoodItem.toRow(today: LocalDate) = ItemRow(
        id = id,
        name = name,
        emoji = emoji,
        imageUrl = imageUrl,
        quantity = quantity,
        location = location,
        urgency = urgencyOf(expiryDate, today),
        daysLeft = daysLeft(expiryDate, today),
        estimated = dateSource == DateSource.ESTIMATED,
        opened = openedAt != null,
    )

    private fun String.normalizedForSearch(): String =
        Normalizer.normalize(trim().lowercase(), Normalizer.Form.NFD).replace(DIACRITICS, "")

    private companion object {
        val DIACRITICS = Regex("\\p{Mn}+")
    }
}
