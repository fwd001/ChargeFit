package com.chargefit.ui.home

import com.chargefit.data.local.CarSpecificPreferences
import com.chargefit.data.local.UserPreferences
import com.chargefit.domain.model.Car
import com.chargefit.domain.model.CarIconType
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDateTime

class HomeUiStateTest {

    @Test
    fun `fromPreferences creates correct state with car preferences`() {
        val cars = listOf(
            Car(id = 1, name = "Car 1", batteryCapacity = 60f, isDefault = true),
            Car(id = 2, name = "Car 2", batteryCapacity = 75f, isDefault = false)
        )

        val userPrefs = UserPreferences(
            selectedCarId = 1,
            cacheVersion = 2
        )

        val carPrefs = CarSpecificPreferences(
            currentPercent = 45,
            startTimeHour = 23,
            startTimeMinute = 30,
            endTimeHour = 7,
            endTimeMinute = 0,
            endTimeDayOffset = 1,
            useCustomStartTime = true
        )

        val state = HomeUiState.fromPreferences(userPrefs, carPrefs, cars)

        assertThat(state.cars).hasSize(2)
        assertThat(state.selectedCar?.id).isEqualTo(1)
        assertThat(state.currentPercent).isEqualTo(45)
        assertThat(state.useCustomStartTime).isTrue()
        assertThat(state.isLoading).isFalse()
    }

    @Test
    fun `fromPreferences selects default car when no selectedCarId`() {
        val cars = listOf(
            Car(id = 1, name = "Car 1", batteryCapacity = 60f, isDefault = false),
            Car(id = 2, name = "Default Car", batteryCapacity = 75f, isDefault = true)
        )

        val userPrefs = UserPreferences(
            selectedCarId = null,
            cacheVersion = 2
        )

        val state = HomeUiState.fromPreferences(userPrefs, null, cars)

        assertThat(state.selectedCar?.id).isEqualTo(2)
        assertThat(state.selectedCar?.name).isEqualTo("Default Car")
    }

    @Test
    fun `fromPreferences selects first car when no default and no selection`() {
        val cars = listOf(
            Car(id = 1, name = "First Car", batteryCapacity = 60f, isDefault = false),
            Car(id = 2, name = "Second Car", batteryCapacity = 75f, isDefault = false)
        )

        val userPrefs = UserPreferences(
            selectedCarId = null,
            cacheVersion = 2
        )

        val state = HomeUiState.fromPreferences(userPrefs, null, cars)

        assertThat(state.selectedCar?.id).isEqualTo(1)
    }

    @Test
    fun `fromPreferences handles null car preferences with defaults`() {
        val cars = listOf(
            Car(id = 1, name = "Car 1", batteryCapacity = 60f, isDefault = true)
        )

        val userPrefs = UserPreferences()

        val state = HomeUiState.fromPreferences(userPrefs, null, cars)

        assertThat(state.currentPercent).isEqualTo(20) // 默认值
        assertThat(state.useCustomStartTime).isFalse()
    }

    @Test
    fun `fromPreferences detects time warning when end before start`() {
        val cars = listOf(
            Car(id = 1, name = "Car 1", batteryCapacity = 60f, isDefault = true)
        )

        val userPrefs = UserPreferences()

        val carPrefs = CarSpecificPreferences(
            currentPercent = 50,
            startTimeHour = 22,
            startTimeMinute = 0,
            endTimeHour = 20, // 早于开始时间
            endTimeMinute = 0,
            endTimeDayOffset = 0,
            useCustomStartTime = true
        )

        val state = HomeUiState.fromPreferences(userPrefs, carPrefs, cars)

        assertThat(state.showTimeWarning).isTrue()
    }

    @Test
    fun `default HomeUiState has correct initial values`() {
        val state = HomeUiState()

        assertThat(state.cars).isEmpty()
        assertThat(state.selectedCar).isNull()
        assertThat(state.currentPercent).isEqualTo(20)
        assertThat(state.useCustomStartTime).isFalse()
        assertThat(state.chargerConfig.maxCurrent).isEqualTo(32)
        assertThat(state.isLoading).isTrue()
    }

    @Test
    fun `car specific preferences getStartTime returns correct time`() {
        val prefs = CarSpecificPreferences(
            startTimeHour = 14,
            startTimeMinute = 30,
            useCustomStartTime = true
        )

        val startTime = prefs.getStartTime()

        assertThat(startTime.hour).isEqualTo(14)
        assertThat(startTime.minute).isEqualTo(30)
    }

    @Test
    fun `car specific preferences getEndTime returns correct time with day offset`() {
        val today = LocalDateTime.now().toLocalDate()

        val prefs = CarSpecificPreferences(
            endTimeHour = 8,
            endTimeMinute = 0,
            endTimeDayOffset = 1
        )

        val endTime = prefs.getEndTime()

        assertThat(endTime.hour).isEqualTo(8)
        assertThat(endTime.minute).isEqualTo(0)
        assertThat(endTime.toLocalDate()).isEqualTo(today.plusDays(1))
    }

    @Test
    fun `car specific preferences getEndTime returns today when offset is 0`() {
        val today = LocalDateTime.now().toLocalDate()

        val prefs = CarSpecificPreferences(
            endTimeHour = 20,
            endTimeMinute = 0,
            endTimeDayOffset = 0
        )

        val endTime = prefs.getEndTime()

        assertThat(endTime.toLocalDate()).isEqualTo(today)
    }
}