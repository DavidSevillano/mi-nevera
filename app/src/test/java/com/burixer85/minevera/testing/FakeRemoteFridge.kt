package com.burixer85.minevera.testing

import com.burixer85.minevera.core.sync.RemoteChange
import com.burixer85.minevera.core.sync.RemoteFridge
import com.burixer85.minevera.core.sync.RemoteItem
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import java.io.IOException
import kotlinx.coroutines.flow.update

/** A shared fridge in memory: records what this phone hands over and lets a test play the other phone. */
class FakeRemoteFridge : RemoteFridge {

    val puts = MutableStateFlow<List<RemoteItem>>(emptyList())
    val removals = MutableStateFlow<List<String>>(emptyList())
    private val incoming = MutableSharedFlow<List<RemoteChange>>(replay = 16)

    /** When set, the next put is recorded and then waits for it: a slow connection while the item changes here. */
    var putGate: CompletableDeferred<Unit>? = null

    /** How many times listening fails, as when the connection drops. */
    var failures = 0

    override fun changes(householdId: String): Flow<List<RemoteChange>> = flow {
        if (failures > 0) {
            failures--
            throw IOException("connection lost")
        }
        emitAll(incoming)
    }

    override suspend fun put(householdId: String, item: RemoteItem) {
        val gate = putGate?.also { putGate = null }
        puts.update { it + item }
        gate?.await()
    }

    override suspend fun remove(householdId: String, syncId: String) {
        removals.update { it + syncId }
    }

    suspend fun otherPhone(vararg changes: RemoteChange) = incoming.emit(changes.toList())
}
