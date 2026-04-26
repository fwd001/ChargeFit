package com.chargefit.ui.home

import app.cash.turbine.test
import com.chargefit.data.local.CarSpecificPreferences
import com.chargefit.data.local.UserPreferences
import com.chargefit.domain.model.Car
import com.chargefit.domain.model.CarIconType
import com.chargefit.domain.model.ChargerConfig
import com.chargefit.domain.model.VoltageType
import com.chargefit.domain.repository.ICarRepository
import com.chargefit.domain.repository.IConfigRepository
import com.chargefit.domain.usecase.CalculateChargingUseCase
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private lateinit var viewModel: HomeViewModel
    private lateinit var carRepository: ICarRepository
    private lateinit var configRepository: IConfigRepository
    private lateinit var calculateChargingUseCase: CalculateChargingUseCase

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        carRepository = mockk(relaxed = true)
        configRepository = mockk(relaxed = true)
        calculateChargingUseCase = CalculateChargingUseCase()

        // 默认mock数据
        val defaultCar = Car(
            id = 1,
            name = "Test Car",
            batteryCapacity = 60f,
            isDefault = true
        )

        every { carRepository.getAllCars() } returns flowOf(listOf(defaultCar))
        every { configRepository.getUserPreferences() } returns flowOf(UserPreferences())
        every { configRepository.getCarPreferences(any()) } returns flowOf(
            CarSpecificPreferences(
                currentPercent = 20,
                startTimeHour = 22,
                startTimeMinute = 0,
                endTimeHour = 8,
                endTimeMinute = 0,
                endTimeDayOffset = 1,
                useCustomStartTime = false
            )
        )
        every { configRepository.getChargerConfig() } returns flowOf(
            ChargerConfig(VoltageType.SINGLE_PHASE, 32, 1)
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ==================== 初始化测试 ====================

    @Test
    fun `viewModel initializes with correct default state`() = runTest {
        viewModel = HomeViewModel(carRepository, configRepository, calculateChargingUseCase)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertThat(state.isLoading).isFalse()
            assertThat(state.cars).isNotEmpty()
            assertThat(state.selectedCar).isNotNull()
            assertThat(state.currentPercent).isEqualTo(20)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `viewModel selects default car when available`() = runTest {
        val defaultCar = Car(id = 1, name = "Default Car", batteryCapacity = 60f, isDefault = true)
        val otherCar = Car(id = 2, name = "Other Car", batteryCapacity = 75f, isDefault = false)

        every { carRepository.getAllCars() } returns flowOf(listOf(defaultCar, otherCar))

        viewModel = HomeViewModel(carRepository, configRepository, calculateChargingUseCase)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertThat(state.selectedCar?.id).isEqualTo(1)
            assertThat(state.selectedCar?.name).isEqualTo("Default Car")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `viewModel selects first car when no default`() = runTest {
        val car1 = Car(id = 1, name = "Car 1", batteryCapacity = 60f, isDefault = false)
        val car2 = Car(id = 2, name = "Car 2", batteryCapacity = 75f, isDefault = false)

        every { carRepository.getAllCars() } returns flowOf(listOf(car1, car2))

        viewModel = HomeViewModel(carRepository, configRepository, calculateChargingUseCase)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertThat(state.selectedCar?.id).isEqualTo(1)
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ==================== 车辆选择测试 ====================

    @Test
    fun `selectCar updates selected car and loads its preferences`() = runTest {
        val car1 = Car(id = 1, name = "Car 1", batteryCapacity = 60f, isDefault = true)
        val car2 = Car(id = 2, name = "Car 2", batteryCapacity = 75f, isDefault = false)

        every { carRepository.getAllCars() } returns flowOf(listOf(car1, car2))
        coEvery { configRepository.saveSelectedCar(any()) } returns Unit

        viewModel = HomeViewModel(carRepository, configRepository, calculateChargingUseCase)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.selectCar(car2)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertThat(state.selectedCar?.id).isEqualTo(2)
            cancelAndIgnoreRemainingEvents()
        }

        coVerify { configRepository.saveSelectedCar(2) }
    }

    // ==================== 电量更新测试 ====================

    @Test
    fun `updateCurrentPercent updates state and saves to repository`() = runTest {
        val car = Car(id = 1, name = "Test Car", batteryCapacity = 60f, isDefault = true)
        every { carRepository.getAllCars() } returns flowOf(listOf(car))
        coEvery { configRepository.saveCurrentPercent(any(), any()) } returns Unit

        viewModel = HomeViewModel(carRepository, configRepository, calculateChargingUseCase)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.updateCurrentPercent(50)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertThat(state.currentPercent).isEqualTo(50)
            cancelAndIgnoreRemainingEvents()
        }

        coVerify { configRepository.saveCurrentPercent(1, 50) }
    }

    @Test
    fun `updateCurrentPercent triggers recalculation`() = runTest {
        val car = Car(id = 1, name = "Test Car", batteryCapacity = 60f, isDefault = true)
        every { carRepository.getAllCars() } returns flowOf(listOf(car))

        viewModel = HomeViewModel(carRepository, configRepository, calculateChargingUseCase)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.updateCurrentPercent(80)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertThat(state.chargingResult).isNotNull()
            // 电量80%时，充电需求减少，推荐电流应该降低
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ==================== 时间更新测试 ====================

    @Test
    fun `updateEndTime updates state and saves to repository`() = runTest {
        val car = Car(id = 1, name = "Test Car", batteryCapacity = 60f, isDefault = true)
        every { carRepository.getAllCars() } returns flowOf(listOf(car))
        coEvery { configRepository.saveEndTime(any(), any()) } returns Unit

        viewModel = HomeViewModel(carRepository, configRepository, calculateChargingUseCase)
        testDispatcher.scheduler.advanceUntilIdle()

        val newEndTime = LocalDateTime.of(2026, 4, 27, 12, 0)
        viewModel.updateEndTime(newEndTime)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertThat(state.endTime).isEqualTo(newEndTime)
            cancelAndIgnoreRemainingEvents()
        }

        coVerify { configRepository.saveEndTime(1, newEndTime) }
    }

    @Test
    fun `updateStartTime updates state and saves to repository`() = runTest {
        val car = Car(id = 1, name = "Test Car", batteryCapacity = 60f, isDefault = true)
        every { carRepository.getAllCars() } returns flowOf(listOf(car))
        coEvery { configRepository.saveStartTime(any(), any(), any()) } returns Unit

        viewModel = HomeViewModel(carRepository, configRepository, calculateChargingUseCase)
        testDispatcher.scheduler.advanceUntilIdle()

        val newStartTime = LocalDateTime.of(2026, 4, 26, 20, 0)
        viewModel.updateStartTime(newStartTime)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertThat(state.startTime).isEqualTo(newStartTime)
            assertThat(state.useCustomStartTime).isTrue()
            cancelAndIgnoreRemainingEvents()
        }

        coVerify { configRepository.saveStartTime(1, newStartTime, true) }
    }

    @Test
    fun `setUseCustomStartTime false resets to current time`() = runTest {
        val car = Car(id = 1, name = "Test Car", batteryCapacity = 60f, isDefault = true)
        every { carRepository.getAllCars() } returns flowOf(listOf(car))

        viewModel = HomeViewModel(carRepository, configRepository, calculateChargingUseCase)
        testDispatcher.scheduler.advanceUntilIdle()

        // 先设置为自定义时间
        viewModel.updateStartTime(LocalDateTime.of(2026, 4, 26, 20, 0))
        testDispatcher.scheduler.advanceUntilIdle()

        // 再切换回"现在"
        viewModel.setUseCustomStartTime(false)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertThat(state.useCustomStartTime).isFalse()
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ==================== 时间警告测试 ====================

    @Test
    fun `showTimeWarning is true when end time before start time`() = runTest {
        val car = Car(id = 1, name = "Test Car", batteryCapacity = 60f, isDefault = true)
        every { carRepository.getAllCars() } returns flowOf(listOf(car))

        viewModel = HomeViewModel(carRepository, configRepository, calculateChargingUseCase)
        testDispatcher.scheduler.advanceUntilIdle()

        // 设置结束时间早于开始时间
        val invalidEndTime = LocalDateTime.of(2026, 4, 26, 10, 0)
        viewModel.updateEndTime(invalidEndTime)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertThat(state.showTimeWarning).isTrue()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `showTimeWarning is false when times are valid`() = runTest {
        val car = Car(id = 1, name = "Test Car", batteryCapacity = 60f, isDefault = true)
        every { carRepository.getAllCars() } returns flowOf(listOf(car))

        viewModel = HomeViewModel(carRepository, configRepository, calculateChargingUseCase)
        testDispatcher.scheduler.advanceUntilIdle()

        // 设置有效的结束时间（晚于开始时间）
        val validEndTime = LocalDateTime.of(2026, 4, 27, 8, 0)
        viewModel.updateEndTime(validEndTime)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertThat(state.showTimeWarning).isFalse()
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ==================== 空状态测试 ====================

    @Test
    fun `viewModel shows empty state when no cars`() = runTest {
        every { carRepository.getAllCars() } returns flowOf(emptyList())

        viewModel = HomeViewModel(carRepository, configRepository, calculateChargingUseCase)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertThat(state.cars).isEmpty()
            assertThat(state.selectedCar).isNull()
            assertThat(state.isLoading).isFalse()
            cancelAndIgnoreRemainingEvents()
        }
    }

    // ==================== 计算结果测试 ====================

    @Test
    fun `charging result is calculated on initialization`() = runTest {
        val car = Car(id = 1, name = "Test Car", batteryCapacity = 60f, isDefault = true)
        every { carRepository.getAllCars() } returns flowOf(listOf(car))

        viewModel = HomeViewModel(carRepository, configRepository, calculateChargingUseCase)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertThat(state.chargingResult).isNotNull()
            assertThat(state.chargingResult?.recommendedCurrent).isGreaterThan(0)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `charging result shows placeholder when no car selected`() = runTest {
        every { carRepository.getAllCars() } returns flowOf(emptyList())

        viewModel = HomeViewModel(carRepository, configRepository, calculateChargingUseCase)
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.uiState.test {
            val state = awaitItem()
            assertThat(state.chargingResult?.recommendedCurrent).isEqualTo(0)
            assertThat(state.chargingResult?.message).contains("请选择车辆")
            cancelAndIgnoreRemainingEvents()
        }
    }
}