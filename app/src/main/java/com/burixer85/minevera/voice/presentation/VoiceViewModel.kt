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
import com.burixer85.minevera.voice.domain.parseVoiceCommand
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
    data class Add(
        override val heard: String,
        val name: String,
        val quantity: Int,
        val expiry: LocalDate?,
        val location: StorageLocation,
        val emoji: String,
        val imageUrl: String?,
        val product: KnownProduct?,
    ) : VoicePlan

    data class Take(val item: FoodItem, val quantity: Int)

    /** The units to take out, those that expire first before the rest. */
    data class Remove(override val heard: String, val takes: List<Take>, val outcome: ConsumptionOutcome) : VoicePlan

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

    /** [candidates] are the recogniser's guesses, best first; the first one that makes sense is used. */
    fun onHeard(candidates: List<String>) {
        val today = LocalDate.now(clock)
        val (heard, command) = candidates.asSequence()
            .map { it to parseVoiceCommand(it, today) }
            .firstOrNull { it.second != VoiceCommand.NotUnderstood }
            ?: (candidates.firstOrNull().orEmpty() to VoiceCommand.NotUnderstood)
        viewModelScope.launch {
            _state.value = when (command) {
                is VoiceCommand.Add -> planAdd(heard, command)
                is VoiceCommand.Remove -> planRemove(heard, command)
                VoiceCommand.NotUnderstood -> VoicePlan.NotUnderstood(heard)
            }
        }
    }

    private suspend fun planAdd(heard: String, command: VoiceCommand.Add): VoicePlan.Add {
        val product = repo.observeKnownProducts().first().firstOrNull { nameMatches(command.name, it.name) }
        return VoicePlan.Add(
            heard = heard,
            name = product?.name ?: command.name,
            quantity = command.quantity,
            expiry = command.expiry,
            location = command.location ?: product?.location ?: StorageLocation.FRIDGE,
            emoji = product?.emoji ?: DEFAULT_PRODUCT_EMOJI,
            imageUrl = product?.imageUrl,
            product = product,
        )
    }

    private suspend fun planRemove(heard: String, command: VoiceCommand.Remove): VoicePlan {
        var left = command.quantity
        val takes = repo.observeItems().first()
            .filter { nameMatches(command.name, it.name) }
            .sortedBy { it.expiryDate }
            .mapNotNull { item ->
                val taken = minOf(left, item.quantity)
                left -= taken
                if (taken > 0) VoicePlan.Take(item, taken) else null
            }
        return if (takes.isEmpty()) VoicePlan.NotFound(heard, command.name)
        else VoicePlan.Remove(heard, takes, command.outcome)
    }

    fun onNameChange(name: String) = editAdd { it.copy(name = name) }
    fun onQuantityChange(quantity: Int) = editAdd { it.copy(quantity = quantity.coerceAtLeast(1)) }
    fun onDateChange(date: LocalDate) = editAdd { it.copy(expiry = date) }
    fun onLocationChange(location: StorageLocation) = editAdd { it.copy(location = location) }

    fun onOutcomeChange(outcome: ConsumptionOutcome) =
        _state.update { if (it is VoicePlan.Remove) it.copy(outcome = outcome) else it }

    fun confirm() {
        when (val plan = _state.value) {
            is VoicePlan.Add -> {
                val expiry = plan.expiry ?: return
                if (plan.name.isBlank()) return
                val item = NewFoodItem(
                    barcode = plan.product?.barcode,
                    name = plan.name.trim(),
                    brand = plan.product?.brand,
                    imageUrl = plan.imageUrl,
                    packageSize = plan.product?.packageSize,
                    emoji = plan.emoji,
                    expiryDate = expiry,
                    dateSource = DateSource.MANUAL,
                    location = plan.location,
                    quantity = plan.quantity,
                )
                _state.value = null
                viewModelScope.launch {
                    repo.saveShopping(listOf(item))
                    shoppingList.removeBought(listOf(item))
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

    val today: LocalDate get() = LocalDate.now(clock)

    fun dismiss() {
        _state.value = null
    }

    private fun editAdd(change: (VoicePlan.Add) -> VoicePlan.Add) =
        _state.update { if (it is VoicePlan.Add) change(it) else it }
}
