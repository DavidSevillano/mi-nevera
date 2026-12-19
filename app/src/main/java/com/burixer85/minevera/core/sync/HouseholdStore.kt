package com.burixer85.minevera.core.sync

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** The household this phone's fridge is shared with, if any. */
class HouseholdStore @Inject constructor(private val dataStore: DataStore<Preferences>) {

    val household: Flow<Household?> = dataStore.data.map { prefs ->
        val id = prefs[ID] ?: return@map null
        Household(id, prefs[CODE].orEmpty())
    }

    suspend fun set(household: Household?) {
        dataStore.edit { prefs ->
            if (household == null) {
                prefs.remove(ID)
                prefs.remove(CODE)
            } else {
                prefs[ID] = household.id
                prefs[CODE] = household.code
            }
        }
    }

    private companion object {
        val ID = stringPreferencesKey("household_id")
        val CODE = stringPreferencesKey("household_code")
    }
}
