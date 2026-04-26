package com.chargefit.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.chargefit.domain.model.ChargerConfig
import com.chargefit.domain.model.VoltageType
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
        val VOLTAGE_TYPE = intPreferencesKey("voltage_type")
        val MAX_CURRENT = intPreferencesKey("max_current")
        val CURRENT_STEP = intPreferencesKey("current_step")
    }

    val config: Flow<ChargerConfig> = context.dataStore.data.map { preferences ->
        val voltageTypeOrdinal = preferences[PreferencesKeys.VOLTAGE_TYPE] ?: 0
        ChargerConfig(
            voltageType = VoltageType.entries.getOrElse(voltageTypeOrdinal) { VoltageType.SINGLE_PHASE },
            maxCurrent = preferences[PreferencesKeys.MAX_CURRENT] ?: 32,
            currentStep = preferences[PreferencesKeys.CURRENT_STEP] ?: 1
        )
    }

    suspend fun updateConfig(config: ChargerConfig) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.VOLTAGE_TYPE] = config.voltageType.ordinal
            preferences[PreferencesKeys.MAX_CURRENT] = config.maxCurrent
            preferences[PreferencesKeys.CURRENT_STEP] = config.currentStep
        }
    }
}
