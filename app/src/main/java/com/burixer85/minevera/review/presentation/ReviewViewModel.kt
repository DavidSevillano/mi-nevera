package com.burixer85.minevera.review.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.domain.repository.FoodRepository
import com.burixer85.minevera.review.domain.LastSaveHolder
import com.burixer85.minevera.review.domain.SaveSummary
import com.burixer85.minevera.scan.domain.Confidence
import com.burixer85.minevera.scan.domain.ScannedItem
import com.burixer85.minevera.scan.domain.ShoppingSessionStore
import com.burixer85.minevera.shopping.domain.ShoppingListRepository
import com.burixer85.minevera.scan.domain.toNewFoodItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class ReviewViewModel @Inject constructor(
    private val store: ShoppingSessionStore,
    private val repo: FoodRepository,
    private val shoppingList: ShoppingListRepository,
    private val lastSave: LastSaveHolder,
    private val clock: Clock,
) : ViewModel() {

    private val saving = MutableStateFlow(false)

    val state: StateFlow<ReviewUiState> = combine(store.items, saving, ::ReviewUiState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, ReviewUiState(store.items.value))

    private val _effects = Channel<ReviewEffect>(Channel.BUFFERED)
    val effects: Flow<ReviewEffect> = _effects.receiveAsFlow()

    fun onName(tempId: Long, name: String) = edit(tempId) { it.copy(name = name) }

    fun onDate(tempId: Long, date: LocalDate) =
        edit(tempId) { it.copy(expiryDate = date, dateSource = DateSource.MANUAL, confidence = Confidence.HIGH) }

    fun onLocation(tempId: Long, location: StorageLocation) = edit(tempId) { it.copy(location = location) }

    fun onQuantity(tempId: Long, quantity: Int) = edit(tempId) { it.copy(quantity = quantity.coerceAtLeast(1)) }

    fun onImage(tempId: Long, imageUrl: String?, emoji: String) =
        edit(tempId) { it.copy(imageUrl = imageUrl, emoji = emoji) }

    fun onRemove(tempId: Long) = store.remove(tempId)

    fun onSave() {
        if (!state.value.canSave) return
        val items = store.items.value.map { it.copy(name = it.name.trim()) }
        saving.value = true
        viewModelScope.launch {
            val saved = items.map(ScannedItem::toNewFoodItem)
            repo.saveShopping(saved)
            shoppingList.removeBought(saved)
            val now = clock.instant()
            lastSave.summary = SaveSummary(
                count = items.sumOf { it.quantity },
                duration = Duration.between(store.startedAt ?: now, now),
                firstExpiring = items.minByOrNull { it.expiryDate },
            )
            store.clear()
            saving.value = false
            _effects.send(ReviewEffect.Saved)
        }
    }

    private fun edit(tempId: Long, change: (ScannedItem) -> ScannedItem) {
        store.items.value.find { it.tempId == tempId }?.let { store.update(change(it)) }
    }
}
