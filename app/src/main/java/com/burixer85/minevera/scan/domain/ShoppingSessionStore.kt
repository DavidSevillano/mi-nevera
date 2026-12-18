package com.burixer85.minevera.scan.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Holds the products of the shopping session in progress, shared by the scan and review screens.
 * It lives in memory only: nothing reaches the database until the user saves the review.
 */
@Singleton
class ShoppingSessionStore @Inject constructor(private val clock: Clock) {

    private val _items = MutableStateFlow<List<ScannedItem>>(emptyList())
    val items: StateFlow<List<ScannedItem>> = _items.asStateFlow()

    var startedAt: Instant? = null
        private set

    private var nextId = 1L

    fun start() {
        _items.value = emptyList()
        startedAt = clock.instant()
    }

    fun add(item: ScannedItem) {
        _items.update { it + item.copy(tempId = nextId++) }
    }

    fun incrementLast() {
        _items.update { items ->
            if (items.isEmpty()) items
            else items.dropLast(1) + items.last().let { it.copy(quantity = it.quantity + 1) }
        }
    }

    fun update(item: ScannedItem) {
        _items.update { items -> items.map { if (it.tempId == item.tempId) item else it } }
    }

    fun remove(tempId: Long) {
        _items.update { items -> items.filterNot { it.tempId == tempId } }
    }

    fun clear() {
        _items.value = emptyList()
        startedAt = null
    }
}
