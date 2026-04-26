package com.chargefit.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.chargefit.domain.model.ChargerConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "charger_config")

@Singleton
class ChargerConfigDataStore @Inject constructor(
    private val context: Context
) {
    private object PreferencesKeys {
        val VOLTAGE = intPreferencesKey("voltage")
        val MAX_CURRENT = intPreferencesKey("max_current")
        val CURRENT_STEP = intPreferencesKey("current_step")
    }

    val config: Flow<ChargerConfig> = context.dataStore.data.map { preferences ->
        ChargerConfig(
            voltage = preferences[PreferencesKeys.VOLTAGE] ?: 220,
            maxCurrent = preferences[PreferencesKeys.MAX_CURRENT] ?: 32,
            currentStep = preferences[PreferencesKeys.CURRENT_STEP] ?: 1
        )
    }

    suspend fun updateConfig(config: ChargerConfig) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.VOLTAGE] = config.voltage
            preferences[PreferencesKeys.MAX_CURRENT] = config.maxCurrent
            preferences[PreferencesKeys.CURRENT_STEP] = config.currentStep
        }
    }
}
