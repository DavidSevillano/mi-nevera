package com.burixer85.minevera.voice.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.burixer85.minevera.core.domain.model.ConsumptionOutcome
import com.burixer85.minevera.core.domain.model.DateSource
import com.burixer85.minevera.core.domain.model.FoodItem
import com.burixer85.minevera.core.domain.model.KnownProduct
import com.burixer85.minevera.core.domain.model.NewFoodItem
import com.burixer85.minevera.core.domain.model.StorageLocation
import com.burixer85.minevera.core.domain.repository.FoodRepository
import com.burixer85.minevera.scan.data.DEFAULT_PRODUCT_EMOJI
import com.burixer85.minevera.shopping.domain.ShoppingListRepository
import com.burixer85.minevera.voice.domain.VoiceCommand
import com.burixer85.minevera.voice.domain.nameMatches
import com.burixer85.minevera.voice.domain.parseVoiceCommands
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** What the app is about to do with a spoken sentence, shown so it can be checked first. */
sealed interface VoicePlan {
    val heard: String

    /** [expiry] is null until one is chosen, when the sentence did not say it. */
    data class AddItem(
        val name: String,
        val quantity: Int,
        val expiry: LocalDate?,
        val location: StorageLocation,
        val emoji: String,
        val imageUrl: String?,
        val product: KnownProduct?,
    )

    data class Add(override val heard: String, val items: List<AddItem>) : VoicePlan {
        val ready: Boolean get() = items.isNotEmpty() && items.all { it.expiry != null && it.name.isNotBlank() }
    }

    data class Take(val item: FoodItem, val quantity: Int)

    /** The units to take out, those that expire first before the rest; [missing] were not found. */
    data class Remove(
        override val heard: String,
        val takes: List<Take>,
        val outcome: ConsumptionOutcome,
        val missing: List<String> = emptyList(),
    ) : VoicePlan

    data class NotFound(override val heard: String, val name: String) : VoicePlan
    data class NotUnderstood(override val heard: String) : VoicePlan
}

@HiltViewModel
class VoiceViewModel @Inject constructor(
    private val repo: FoodRepository,
    private val shoppingList: ShoppingListRepository,
    private val clock: Clock,
) : ViewModel() {

    private val _state = MutableStateFlow<VoicePlan?>(null)
    val state: StateFlow<VoicePlan?> = _state.asStateFlow()

    val today: LocalDate get() = LocalDate.now(clock)

    /**
     * [candidates] are the recogniser's guesses, best first; the first one that makes sense is used.
     * While a list of products to add is open, what is said goes on that list: a bare "pan" is
     * added and "quita el pan" takes it off again.
     */
    fun onHeard(candidates: List<String>) {
        val today = today
        val open = _state.value as? VoicePlan.Add
        fun read(text: String) = parseVoiceCommands(text, today).let { commands ->
            if (open != null && VoiceCommand.NotUnderstood in commands) parseVoiceCommands("añade $text", today) else commands
        }
        val (heard, commands) = candidates.asSequence()
            .map { it to read(it) }
            .firstOrNull { (_, commands) -> VoiceCommand.NotUnderstood !in commands }
            ?: (candidates.firstOrNull().orEmpty() to listOf(VoiceCommand.NotUnderstood))
        viewModelScope.launch {
            val adds = commands.filterIsInstance<VoiceCommand.Add>()
            val removes = commands.filterIsInstance<VoiceCommand.Remove>()
            _state.value = when {
                open != null -> VoicePlan.Add(
                    heard,
                    open.items.filterNot { item -> removes.any { nameMatches(it.name, item.name) } } +
                        if (adds.isEmpty()) emptyList() else planAdd(heard, adds).items,
                )
                adds.isNotEmpty() -> planAdd(heard, adds)
                removes.isNotEmpty() -> planRemove(heard, removes)
                else -> VoicePlan.NotUnderstood(heard)
            }
        }
    }

    private suspend fun planAdd(heard: String, commands: List<VoiceCommand.Add>): VoicePlan.Add {
        val known = repo.observeKnownProducts().first()
        return VoicePlan.Add(
            heard,
            commands.map { command ->
                val product = known.firstOrNull { nameMatches(command.name, it.name) }
                VoicePlan.AddItem(
                    name = product?.name ?: command.name,
                    quantity = command.quantity,
                    expiry = command.expiry,
                    location = command.location ?: product?.location ?: StorageLocation.FRIDGE,
                    emoji = product?.emoji ?: DEFAULT_PRODUCT_EMOJI,
                    imageUrl = product?.imageUrl,
                    product = product,
                )
            },
        )
    }

    private suspend fun planRemove(heard: String, commands: List<VoiceCommand.Remove>): VoicePlan {
        val items = repo.observeItems().first().sortedBy { it.expiryDate }
        val taken = mutableMapOf<Long, Int>()
        val missing = mutableListOf<String>()
        for (command in commands) {
            var left = command.quantity
            val matches = items.filter { nameMatches(command.name, it.name) && (taken[it.id] ?: 0) < it.quantity }
            if (matches.isEmpty()) missing += command.name
            for (item in matches) {
                if (left == 0) break
                val take = minOf(left, item.quantity - (taken[item.id] ?: 0))
                taken[item.id] = (taken[item.id] ?: 0) + take
                left -= take
            }
        }
        val takes = items.mapNotNull { item -> taken[item.id]?.let { VoicePlan.Take(item, it) } }
        return if (takes.isEmpty()) VoicePlan.NotFound(heard, missing.joinToString(", "))
        else VoicePlan.Remove(heard, takes, commands.first().outcome, missing)
    }

    fun onNameChange(index: Int, name: String) = editItem(index) { it.copy(name = name) }
    fun onQuantityChange(index: Int, quantity: Int) = editItem(index) { it.copy(quantity = quantity.coerceAtLeast(1)) }
    fun onDateChange(index: Int, date: LocalDate) = editItem(index) { it.copy(expiry = date) }
    fun onLocationChange(index: Int, location: StorageLocation) = editItem(index) { it.copy(location = location) }

    /** Drops a product from what is about to be added; with none left there is nothing to save. */
    fun onRemoveItem(index: Int) = _state.update { plan ->
        if (plan !is VoicePlan.Add) plan
        else plan.copy(items = plan.items.filterIndexed { i, _ -> i != index }).takeIf { it.items.isNotEmpty() }
    }

    fun onOutcomeChange(outcome: ConsumptionOutcome) =
        _state.update { if (it is VoicePlan.Remove) it.copy(outcome = outcome) else it }

    fun confirm() {
        when (val plan = _state.value) {
            is VoicePlan.Add -> {
                if (!plan.ready) return
                val items = plan.items.map {
                    NewFoodItem(
                        barcode = it.product?.barcode,
                        name = it.name.trim(),
                        brand = it.product?.brand,
                        imageUrl = it.imageUrl,
                        packageSize = it.product?.packageSize,
                        emoji = it.emoji,
                        expiryDate = it.expiry!!,
                        dateSource = DateSource.MANUAL,
                        location = it.location,
                        quantity = it.quantity,
                    )
                }
                _state.value = null
                viewModelScope.launch {
                    repo.saveShopping(items)
                    shoppingList.removeBought(items)
                }
            }
            is VoicePlan.Remove -> {
                _state.value = null
                viewModelScope.launch {
                    plan.takes.forEach { repo.consume(it.item.id, it.quantity, plan.outcome) }
                }
            }
            else -> _state.value = null
        }
    }

    fun dismiss() {
        _state.value = null
    }

    private fun editItem(index: Int, change: (VoicePlan.AddItem) -> VoicePlan.AddItem) = _state.update { plan ->
        if (plan is VoicePlan.Add) plan.copy(items = plan.items.mapIndexed { i, item -> if (i == index) change(item) else item })
        else plan
    }
}
