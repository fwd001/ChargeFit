package com.chargefit.data.repository

import com.chargefit.data.local.CarSpecificPreferences
import com.chargefit.data.local.ChargerConfigDataStore
import com.chargefit.data.local.UserPreferenceDataStore
import com.chargefit.data.local.UserPreferences
import com.chargefit.domain.model.ChargerConfig
import com.chargefit.domain.repository.IConfigRepository
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConfigRepositoryImpl @Inject constructor(
    private val chargerConfigDataStore: ChargerConfigDataStore,
    private val userPreferenceDataStore: UserPreferenceDataStore
) : IConfigRepository {

    override fun getChargerConfig(): Flow<ChargerConfig> {
        return chargerConfigDataStore.config
    }

    override suspend fun updateChargerConfig(config: ChargerConfig) {
        chargerConfigDataStore.updateConfig(config)
    }

    override fun getUserPreferences(): Flow<UserPreferences> {
        return userPreferenceDataStore.preferences
    }

    override suspend fun saveSelectedCar(carId: Long?) {
        userPreferenceDataStore.saveSelectedCar(carId)
    }

    // 车辆特定配置
    override fun getCarPreferences(carId: Long): Flow<CarSpecificPreferences> {
        return userPreferenceDataStore.getCarPreferences(carId)
    }

    override suspend fun saveCurrentPercent(carId: Long, percent: Int) {
        userPreferenceDataStore.saveCurrentPercent(carId, percent)
    }

    override suspend fun saveStartTime(carId: Long, dateTime: LocalDateTime, useCustom: Boolean) {
        userPreferenceDataStore.saveStartTime(carId, dateTime, useCustom)
    }

    override suspend fun saveEndTime(carId: Long, dateTime: LocalDateTime) {
        userPreferenceDataStore.saveEndTime(carId, dateTime)
    }
}
