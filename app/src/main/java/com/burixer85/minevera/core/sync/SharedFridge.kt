package com.burixer85.minevera.core.sync

import android.util.Log
import androidx.room.withTransaction
import com.burixer85.minevera.core.data.local.AppDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

sealed interface ShareState {
    /** This build has no Firebase project: the app is for one phone. */
    data object Unavailable : ShareState
    data object Off : ShareState
    data class On(val code: String) : ShareState
}

enum class JoinResult { Joined, NotFound }

/** Sharing this phone's fridge with a household: creating one, joining one with its code, leaving it. */
@Singleton
class SharedFridge @Inject constructor(
    private val keys: FirebaseKeys,
    private val service: HouseholdService,
    private val store: HouseholdStore,
    private val db: AppDatabase,
    private val sync: FridgeSync,
) {

    val state: Flow<ShareState> =
        if (!keys.isComplete) flowOf(ShareState.Unavailable)
        else store.household.map { it?.let { household -> ShareState.On(household.code) } ?: ShareState.Off }

    /** Keeps the fridge in step with the household for as long as [scope] lives and the phone is in one. */
    fun start(scope: CoroutineScope) {
        if (!keys.isComplete) return
        scope.launch {
            store.household.map { it?.id }.distinctUntilChanged().collectLatest { id ->
                if (id != null) keepInStep(id)
            }
        }
    }

    /** Listening stops when the connection drops for good or the server says no; it starts again a bit later. */
    private suspend fun keepInStep(householdId: String) {
        while (true) {
            try {
                sync.run(householdId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("SharedFridge", "Sync stopped, trying again", e)
            }
            delay(RETRY_MS)
        }
    }

    suspend fun create() = share(service.create())

    suspend fun join(code: String): JoinResult {
        val household = service.join(normalizeShareCode(code)) ?: return JoinResult.NotFound
        share(household)
        return JoinResult.Joined
    }

    /** The fridge stays on this phone as it is; it just stops following the household's. */
    suspend fun leave() {
        val household = store.household.first() ?: return
        service.leave(household.id)
        store.set(null)
    }

    /** Everything already in this fridge goes into the shared one; deletions from before do not matter there. */
    private suspend fun share(household: Household) {
        db.withTransaction {
            db.foodItemDao().markAllPending()
            db.deletedItemDao().clear()
        }
        store.set(household)
    }

    private companion object {
        const val RETRY_MS = 30_000L
    }
}
