package com.burixer85.minevera.reminders

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Hour of the day (0–23) at which the daily expiry reminder fires. */
class ReminderSettings @Inject constructor(private val dataStore: DataStore<Preferences>) {

    val hour: Flow<Int> = dataStore.data.map { it[HOUR] ?: DEFAULT_HOUR }

    suspend fun setHour(hour: Int) {
        dataStore.edit { it[HOUR] = hour.coerceIn(0, 23) }
    }

    companion object {
        const val DEFAULT_HOUR = 9
        private val HOUR = intPreferencesKey("reminder_hour")
    }
}
