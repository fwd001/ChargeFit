package com.chargefit.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPreferenceDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

// 当前缓存版本号，升级时递增
private const val CACHE_VERSION = 3

// 每辆车的独立配置
data class CarSpecificPreferences(
    val carId: Long,
    val currentPercent: Int = 20,
    val startTimeHour: Int = 0,
    val startTimeMinute: Int = 0,
    val startTimeIsToday: Boolean = true,
    val useCustomStartTime: Boolean = false,
    val endTimeHour: Int = 0,
    val endTimeMinute: Int = 0,
    val endTimeIsToday: Boolean = false
) {
    fun getStartTime(): LocalDateTime {
        val now = LocalDateTime.now()
        val todayTime = LocalDate.now().atTime(startTimeHour, startTimeMinute)
        return if (todayTime.isAfter(now)) todayTime else todayTime.plusDays(1)
    }

    fun getEndTime(): LocalDateTime {
        val now = LocalDateTime.now()
        val todayTime = LocalDate.now().atTime(endTimeHour, endTimeMinute)
        return if (todayTime.isAfter(now)) todayTime else todayTime.plusDays(1)
    }

    companion object {
        fun createDefault(carId: Long): CarSpecificPreferences {
            val now = LocalDateTime.now()
            val tomorrow = now.plusDays(1)
            return CarSpecificPreferences(
                carId = carId,
                currentPercent = 20,
                startTimeHour = now.hour,
                startTimeMinute = 0,
                startTimeIsToday = true,
                useCustomStartTime = false,
                // 结束充电默认：明天 08:15
                endTimeHour = 8,
                endTimeMinute = 15,
                endTimeIsToday = false
            )
        }
    }
}

// 全局用户偏好（不包含车辆特定配置）
data class UserPreferences(
    val selectedCarId: Long? = null,
    val cacheVersion: Int = 0
)

@Singleton
class UserPreferenceDataStore @Inject constructor(
    private val context: Context
) {
    private object PreferencesKeys {
        val SELECTED_CAR_ID = longPreferencesKey("selected_car_id")
        val CACHE_VERSION = intPreferencesKey("cache_version")

        // 车辆特定配置的key前缀
        fun carCurrentPercent(carId: Long) = intPreferencesKey("car_${carId}_current_percent")
        fun carStartTimeHour(carId: Long) = intPreferencesKey("car_${carId}_start_time_hour")
        fun carStartTimeMinute(carId: Long) = intPreferencesKey("car_${carId}_start_time_minute")
        fun carStartTimeIsToday(carId: Long) = booleanPreferencesKey("car_${carId}_start_time_is_today")
        fun carUseCustomStartTime(carId: Long) = booleanPreferencesKey("car_${carId}_use_custom_start_time")
        fun carEndTimeHour(carId: Long) = intPreferencesKey("car_${carId}_end_time_hour")
        fun carEndTimeMinute(carId: Long) = intPreferencesKey("car_${carId}_end_time_minute")
        fun carEndTimeIsToday(carId: Long) = booleanPreferencesKey("car_${carId}_end_time_is_today")
    }

    // 全局偏好流
    val preferences: Flow<UserPreferences> = context.userPreferenceDataStore.data.map { prefs ->
        val savedVersion = prefs[PreferencesKeys.CACHE_VERSION] ?: 0

        // 如果缓存版本不匹配，清除旧缓存
        if (savedVersion != CACHE_VERSION) {
            UserPreferences(selectedCarId = null, cacheVersion = CACHE_VERSION)
        } else {
            UserPreferences(
                selectedCarId = prefs[PreferencesKeys.SELECTED_CAR_ID],
                cacheVersion = savedVersion
            )
        }
    }

    // 获取特定车辆的配置
    fun getCarPreferences(carId: Long): Flow<CarSpecificPreferences> {
        return context.userPreferenceDataStore.data.map { prefs ->
            val savedVersion = prefs[PreferencesKeys.CACHE_VERSION] ?: 0
            val defaultPrefs = CarSpecificPreferences.createDefault(carId)

            // 如果缓存版本不匹配，返回默认值
            if (savedVersion != CACHE_VERSION) {
                return@map defaultPrefs
            }

            CarSpecificPreferences(
                carId = carId,
                currentPercent = prefs[PreferencesKeys.carCurrentPercent(carId)] ?: defaultPrefs.currentPercent,
                startTimeHour = prefs[PreferencesKeys.carStartTimeHour(carId)] ?: defaultPrefs.startTimeHour,
                startTimeMinute = prefs[PreferencesKeys.carStartTimeMinute(carId)] ?: defaultPrefs.startTimeMinute,
                startTimeIsToday = prefs[PreferencesKeys.carStartTimeIsToday(carId)] ?: defaultPrefs.startTimeIsToday,
                useCustomStartTime = prefs[PreferencesKeys.carUseCustomStartTime(carId)] ?: defaultPrefs.useCustomStartTime,
                endTimeHour = prefs[PreferencesKeys.carEndTimeHour(carId)] ?: defaultPrefs.endTimeHour,
                endTimeMinute = prefs[PreferencesKeys.carEndTimeMinute(carId)] ?: defaultPrefs.endTimeMinute,
                endTimeIsToday = prefs[PreferencesKeys.carEndTimeIsToday(carId)] ?: defaultPrefs.endTimeIsToday
            )
        }
    }

    suspend fun saveSelectedCar(carId: Long?) {
        context.userPreferenceDataStore.edit { prefs ->
            prefs[PreferencesKeys.CACHE_VERSION] = CACHE_VERSION
            if (carId != null) {
                prefs[PreferencesKeys.SELECTED_CAR_ID] = carId
            } else {
                prefs.remove(PreferencesKeys.SELECTED_CAR_ID)
            }
        }
    }

    suspend fun saveCurrentPercent(carId: Long, percent: Int) {
        context.userPreferenceDataStore.edit { prefs ->
            prefs[PreferencesKeys.CACHE_VERSION] = CACHE_VERSION
            prefs[PreferencesKeys.carCurrentPercent(carId)] = percent
        }
    }

    suspend fun saveStartTime(carId: Long, dateTime: LocalDateTime, useCustom: Boolean) {
        val today = LocalDate.now()
        val isToday = dateTime.toLocalDate() == today
        context.userPreferenceDataStore.edit { prefs ->
            prefs[PreferencesKeys.CACHE_VERSION] = CACHE_VERSION
            prefs[PreferencesKeys.carStartTimeHour(carId)] = dateTime.hour
            prefs[PreferencesKeys.carStartTimeMinute(carId)] = dateTime.minute
            prefs[PreferencesKeys.carStartTimeIsToday(carId)] = isToday
            prefs[PreferencesKeys.carUseCustomStartTime(carId)] = useCustom
        }
    }

    suspend fun saveEndTime(carId: Long, dateTime: LocalDateTime) {
        val today = LocalDate.now()
        val isToday = dateTime.toLocalDate() == today
        context.userPreferenceDataStore.edit { prefs ->
            prefs[PreferencesKeys.CACHE_VERSION] = CACHE_VERSION
            prefs[PreferencesKeys.carEndTimeHour(carId)] = dateTime.hour
            prefs[PreferencesKeys.carEndTimeMinute(carId)] = dateTime.minute
            prefs[PreferencesKeys.carEndTimeIsToday(carId)] = isToday
        }
    }

    // 清除所有缓存（用于版本升级时）
    suspend fun clearAllCache() {
        context.userPreferenceDataStore.edit { prefs ->
            prefs.clear()
            prefs[PreferencesKeys.CACHE_VERSION] = CACHE_VERSION
        }
    }
}
