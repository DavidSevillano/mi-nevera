package com.burixer85.minevera.share.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.burixer85.minevera.core.sync.JoinResult
import com.burixer85.minevera.core.sync.ShareState
import com.burixer85.minevera.core.sync.SharedFridge
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ShareError { Offline, NotFound }

data class ShareUiState(val share: ShareState, val busy: Boolean = false, val error: ShareError? = null)

@HiltViewModel
class ShareViewModel @Inject constructor(private val shared: SharedFridge) : ViewModel() {

    private val busy = MutableStateFlow(false)
    private val error = MutableStateFlow<ShareError?>(null)

    val state: StateFlow<ShareUiState> = combine(shared.state, busy, error, ::ShareUiState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, ShareUiState(ShareState.Unavailable))

    fun onCreate() = act { shared.create() }

    fun onJoin(code: String) = act {
        if (shared.join(code) == JoinResult.NotFound) error.value = ShareError.NotFound
    }

    fun onLeave() = act { shared.leave() }

    /** One at a time; whatever goes wrong talking to the shared fridge is, for the person, a connection problem. */
    private fun act(block: suspend () -> Unit) {
        if (busy.value) return
        busy.value = true
        error.value = null
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value = ShareError.Offline
            } finally {
                busy.value = false
            }
        }
    }
}
