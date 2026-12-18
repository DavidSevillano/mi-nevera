package com.burixer85.minevera.reminders

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.burixer85.minevera.MainActivity
import com.burixer85.minevera.R
import com.burixer85.minevera.core.domain.daysLeft
import com.burixer85.minevera.core.domain.model.FoodItem
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject

class NotificationHelper @Inject constructor(@ApplicationContext private val context: Context) {

    fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = context.getString(R.string.reminder_channel_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** "Hoy caducan 2 productos" when something expires today, otherwise "Mañana caduca …"; body lists the names. */
    @SuppressLint("MissingPermission") // checked through areNotificationsEnabled()
    fun showExpiring(items: List<FoodItem>, today: LocalDate) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        val (expiringToday, expiringTomorrow) = items.partition { daysLeft(it.expiryDate, today) <= 0 }
        val resources = context.resources
        val title = if (expiringToday.isNotEmpty()) {
            resources.getQuantityString(R.plurals.reminder_title_today, expiringToday.size, expiringToday.size)
        } else {
            resources.getQuantityString(R.plurals.reminder_title_tomorrow, expiringTomorrow.size, expiringTomorrow.size)
        }
        val body = (expiringToday + expiringTomorrow).joinToString(", ") { it.name }

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(context.getColor(R.color.ic_launcher_background))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    private companion object {
        const val CHANNEL_ID = "expiry"
        const val NOTIFICATION_ID = 1
    }
}
