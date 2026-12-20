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
 * Nothing reaches the database until the user saves the review, but every change is written to
 * [SessionFile] so the session comes back if Android closes the app in the middle of the shopping.
 */
@Singleton
class ShoppingSessionStore @Inject constructor(
    private val clock: Clock,
    private val file: SessionFile,
) {

    private val saved = file.read()

    private val _items = MutableStateFlow(saved?.items.orEmpty())
    val items: StateFlow<List<ScannedItem>> = _items.asStateFlow()

    var startedAt: Instant? = saved?.startedAt
        private set

    private var nextId = saved?.nextId ?: 1L

    fun start() {
        _items.value = emptyList()
        startedAt = clock.instant()
        persist()
    }

    /** Goes on with products left from last time; the time spent counts from now. */
    fun resume() {
        startedAt = clock.instant()
        persist()
    }

    fun add(item: ScannedItem) {
        _items.update { it + item.copy(tempId = nextId++) }
        persist()
    }

    fun incrementLast() {
        _items.update { items ->
            if (items.isEmpty()) items
            else items.dropLast(1) + items.last().let { it.copy(quantity = it.quantity + 1) }
        }
        persist()
    }

    /** Takes back a unit added by mistake; the product itself stays, with at least one unit. */
    fun decrementLast() {
        _items.update { items ->
            if (items.isEmpty() || items.last().quantity <= 1) items
            else items.dropLast(1) + items.last().let { it.copy(quantity = it.quantity - 1) }
        }
        persist()
    }

    fun update(item: ScannedItem) {
        _items.update { items -> items.map { if (it.tempId == item.tempId) item else it } }
        persist()
    }

    fun remove(tempId: Long) {
        _items.update { items -> items.filterNot { it.tempId == tempId } }
        persist()
    }

    fun clear() {
        _items.value = emptyList()
        startedAt = null
        file.write(null)
    }

    private fun persist() = file.write(SavedSession(startedAt, nextId, _items.value))
}
