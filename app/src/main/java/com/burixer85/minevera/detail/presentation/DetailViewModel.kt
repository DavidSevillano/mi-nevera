package com.burixer85.minevera.detail.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.burixer85.minevera.core.domain.model.ConsumptionOutcome
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.FoodItem
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.domain.repository.FoodRepository
import com.burixer85.minevera.shopping.domain.ShoppingListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** What the "Lo he abierto" dialog starts at for a product never opened before. */
const val DEFAULT_OPEN_DAYS = 3

data class DetailUiState(
    val original: FoodItem? = null,
    val draft: FoodItem? = null,
    /** How many units the Gastado / Tirado buttons take out; defaults to all of them. */
    val consumeCount: Int = 1,
    val notFound: Boolean = false,
    /** The product is on the shopping list already. */
    val onShoppingList: Boolean = false,
    /** The days the "Lo he abierto" dialog starts at: those chosen last time for this product. */
    val openDays: Int = DEFAULT_OPEN_DAYS,
) {
    val hasChanges: Boolean get() = draft != null && draft != original
}

@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repo: FoodRepository,
    private val shoppingList: ShoppingListRepository,
) : ViewModel() {

    /** Key of [com.burixer85.minevera.navigation.DetailRoute.id]. */
    private val id: Long = checkNotNull(savedStateHandle["id"])

    private val _state = MutableStateFlow(DetailUiState())
    val state: StateFlow<DetailUiState> = _state.asStateFlow()

    private val _closeEvents = Channel<Unit>(Channel.BUFFERED)
    val closeEvents: Flow<Unit> = _closeEvents.receiveAsFlow()

    init {
        viewModelScope.launch {
            val item = repo.observeItem(id).first()
            _state.value = if (item == null) {
                DetailUiState(notFound = true)
            } else {
                DetailUiState(original = item, draft = item, consumeCount = item.quantity, openDays = repo.openDays(id) ?: DEFAULT_OPEN_DAYS)
            }
            if (item == null) return@launch
            shoppingList.observe().collect { list ->
                val onList = list.any { (item.barcode != null && it.barcode == item.barcode) || it.name.equals(item.name.trim(), ignoreCase = true) }
                _state.update { it.copy(onShoppingList = onList) }
            }
        }
    }

    fun addToShoppingList() {
        val item = _state.value.original ?: return
        viewModelScope.launch { shoppingList.add(item.name, item.barcode, item.emoji, item.imageUrl) }
    }

    fun onNameChange(name: String) = editDraft { it.copy(name = name) }

    fun onDateChange(date: LocalDate) = editDraft { it.copy(expiryDate = date, dateSource = DateSource.MANUAL) }

    fun onLocationChange(location: StorageLocation) = editDraft { it.copy(location = location) }

    fun onQuantityChange(quantity: Int) = editDraft { it.copy(quantity = quantity.coerceAtLeast(1)) }

    fun onImageChange(imageUrl: String?, emoji: String) = editDraft { it.copy(imageUrl = imageUrl, emoji = emoji) }

    fun onConsumeCountChange(count: Int) {
        _state.update { state ->
            val max = state.original?.quantity ?: 1
            state.copy(consumeCount = count.coerceIn(1, max))
        }
    }

    fun save() {
        val draft = _state.value.draft ?: return
        if (draft.name.isBlank()) return
        viewModelScope.launch {
            repo.update(draft.copy(name = draft.name.trim()))
            _closeEvents.send(Unit)
        }
    }

    fun consume(quantity: Int, outcome: ConsumptionOutcome) {
        viewModelScope.launch {
            repo.consume(id, quantity, outcome)
            _closeEvents.send(Unit)
        }
    }

    /** Some units have another date: they become a row of their own and the card closes to show both. */
    fun split(quantity: Int, expiryDate: LocalDate) {
        viewModelScope.launch {
            repo.split(id, quantity, expiryDate)
            _closeEvents.send(Unit)
        }
    }

    /** One unit was opened today and lasts [days] more; the card closes to show it in the list. */
    fun open(days: Int) {
        viewModelScope.launch {
            repo.open(id, days)
            _closeEvents.send(Unit)
        }
    }

    fun delete() {
        viewModelScope.launch {
            repo.delete(id)
            _closeEvents.send(Unit)
        }
    }

    private fun editDraft(change: (FoodItem) -> FoodItem) {
        _state.update { state -> state.copy(draft = state.draft?.let(change)) }
    }
}
