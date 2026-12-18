package com.burixer85.minevera.reminders

import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject

/** Time from [now] until the next [hour]:00; a full day when it is exactly that time. */
fun initialDelay(now: LocalDateTime, hour: Int): Duration {
    var next = now.toLocalDate().atTime(hour, 0)
    if (!next.isAfter(now)) next = next.plusDays(1)
    return Duration.between(now, next)
}

class ReminderScheduler @Inject constructor(
    private val workManager: WorkManager,
    private val settings: ReminderSettings,
    private val clock: Clock,
) {
    /** (Re)schedules the daily reminder at the saved hour; called on app start and when the hour changes. */
    suspend fun schedule() {
        val delay = initialDelay(LocalDateTime.now(clock), settings.hour.first())
        val request = PeriodicWorkRequestBuilder<ExpiryReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
            .build()
        workManager.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    private companion object {
        const val WORK_NAME = "expiry-reminder"
    }
}
