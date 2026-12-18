package com.burixer85.minevera.reminders

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.Clock
import java.time.LocalDate

@HiltWorker
class ExpiryReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val dueItems: DueItemsUseCase,
    private val notifications: NotificationHelper,
    private val clock: Clock,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val items = dueItems()
        if (items.isNotEmpty()) notifications.showExpiring(items, LocalDate.now(clock))
        return Result.success()
    }
}
