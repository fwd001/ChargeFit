package com.chargefit.domain.repository

import com.chargefit.domain.model.ChargerConfig
import kotlinx.coroutines.flow.Flow

interface IConfigRepository {
    fun getChargerConfig(): Flow<ChargerConfig>
    suspend fun updateChargerConfig(config: ChargerConfig)
}
