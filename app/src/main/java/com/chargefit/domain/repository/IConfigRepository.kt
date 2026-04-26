package com.chargefit.domain.repository

import com.chargefit.domain.model.ChargerConfig
import com.chargefit.data.local.UserPreferences
import com.chargefit.data.local.CarSpecificPreferences
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

interface IConfigRepository {
    fun getChargerConfig(): Flow<ChargerConfig>
    suspend fun updateChargerConfig(config: ChargerConfig)

    // 全局用户偏好
    fun getUserPreferences(): Flow<UserPreferences>
    suspend fun saveSelectedCar(carId: Long?)

    // 车辆特定配置
    fun getCarPreferences(carId: Long): Flow<CarSpecificPreferences>
    suspend fun saveCurrentPercent(carId: Long, percent: Int)
    suspend fun saveStartTime(carId: Long, dateTime: LocalDateTime, useCustom: Boolean)
    suspend fun saveEndTime(carId: Long, dateTime: LocalDateTime)
}
