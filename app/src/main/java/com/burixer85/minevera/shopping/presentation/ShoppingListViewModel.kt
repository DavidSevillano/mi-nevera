package com.burixer85.minevera.shopping.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.burixer85.minevera.shopping.domain.ShoppingItem
import com.burixer85.minevera.shopping.domain.ShoppingListRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ShoppingListUiState(
    val items: List<ShoppingItem> = emptyList(),
    /** What is being typed in the box to add something. */
    val draft: String = "",
) {
    val checkedCount: Int get() = items.count { it.checked }
    val pending: Int get() = items.size - checkedCount
}

@HiltViewModel
class ShoppingListViewModel @Inject constructor(
    private val list: ShoppingListRepository,
) : ViewModel() {

    private val draft = MutableStateFlow("")

    val state: StateFlow<ShoppingListUiState> = combine(list.observe(), draft) { items, typed ->
        ShoppingListUiState(items, typed)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ShoppingListUiState())

    fun onDraftChange(text: String) {
        draft.value = text
    }

    fun onAdd() {
        val name = draft.value
        draft.value = ""
        viewModelScope.launch { list.add(name) }
    }

    fun onToggle(item: ShoppingItem) {
        viewModelScope.launch { list.setChecked(item.key, !item.checked) }
    }

    fun onClearChecked() {
        viewModelScope.launch { list.removeChecked() }
    }
}
