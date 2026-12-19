package com.burixer85.minevera.core.sync.firestore

import com.google.android.gms.tasks.Task
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.io.IOException

/**
 * Waits for an answer that needs the server: without a connection it fails instead of waiting forever. A write
 * answers with nothing (null), which is a success, so only running out of time counts as no connection.
 */
internal suspend fun <T> Task<T>.awaitOnline(timeoutMs: Long = 15_000): T =
    try {
        withTimeout(timeoutMs) { await() }
    } catch (e: TimeoutCancellationException) {
        throw IOException("No connection", e)
    }
