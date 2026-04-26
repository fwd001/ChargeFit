package com.chargefit.data.repository

import com.chargefit.data.local.ChargerConfigDataStore
import com.chargefit.domain.model.ChargerConfig
import com.chargefit.domain.repository.IConfigRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConfigRepositoryImpl @Inject constructor(
    private val dataStore: ChargerConfigDataStore
) : IConfigRepository {

    override fun getChargerConfig(): Flow<ChargerConfig> {
        return dataStore.config
    }

    override suspend fun updateChargerConfig(config: ChargerConfig) {
        dataStore.updateConfig(config)
    }
}
