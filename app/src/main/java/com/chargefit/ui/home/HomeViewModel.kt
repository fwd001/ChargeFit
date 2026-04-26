package com.chargefit.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chargefit.data.local.CarSpecificPreferences
import com.chargefit.data.local.UserPreferences
import com.chargefit.domain.model.Car
import com.chargefit.domain.model.ChargerConfig
import com.chargefit.domain.model.ChargingResult
import com.chargefit.domain.repository.ICarRepository
import com.chargefit.domain.repository.IConfigRepository
import com.chargefit.domain.usecase.CalculateChargingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import javax.inject.Inject

data class HomeUiState(
    val cars: List<Car> = emptyList(),
    val selectedCar: Car? = null,
    val currentPercent: Int = 20,
    val startTime: LocalDateTime = LocalDateTime.now(),
    val useCustomStartTime: Boolean = false,
    val endTime: LocalDateTime = LocalDateTime.now().plusDays(1),
    val chargerConfig: ChargerConfig = ChargerConfig(),
    val chargingResult: ChargingResult? = null,
    val showTimeWarning: Boolean = false,
    val isLoading: Boolean = true
) {
    companion object {
        fun fromPreferences(
            userPrefs: UserPreferences,
            carPrefs: CarSpecificPreferences?,
            cars: List<Car>
        ): HomeUiState {
            val selectedCar = userPrefs.selectedCarId?.let { carId ->
                cars.find { it.id == carId }
            } ?: cars.find { it.isDefault } ?: cars.firstOrNull()

            // 使用车辆特定配置，如果没有则使用默认值
            val startTime = carPrefs?.getStartTime() ?: LocalDateTime.now()
            val endTime = carPrefs?.getEndTime() ?: LocalDateTime.now().plusDays(1)
            val currentPercent = carPrefs?.currentPercent ?: 20
            val useCustomStartTime = carPrefs?.useCustomStartTime ?: false

            return HomeUiState(
                cars = cars,
                selectedCar = selectedCar,
                currentPercent = currentPercent,
                startTime = startTime,
                useCustomStartTime = useCustomStartTime,
                endTime = endTime,
                showTimeWarning = endTime.isBefore(startTime) || endTime.isEqual(startTime),
                isLoading = false
            )
        }
    }
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val carRepository: ICarRepository,
    private val configRepository: IConfigRepository,
    private val calculateChargingUseCase: CalculateChargingUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            // 先加载车辆和全局偏好
            combine(
                carRepository.getAllCars(),
                configRepository.getUserPreferences()
            ) { cars, userPrefs ->
                Pair(cars, userPrefs)
            }.collect { (cars, userPrefs) ->
                if (cars.isNotEmpty()) {
                    val selectedCar = userPrefs.selectedCarId?.let { carId ->
                        cars.find { it.id == carId }
                    } ?: cars.find { it.isDefault } ?: cars.firstOrNull()

                    // 加载选中车辆的特定配置
                    selectedCar?.let { car ->
                        configRepository.getCarPreferences(car.id).collect { carPrefs ->
                            val state = HomeUiState.fromPreferences(userPrefs, carPrefs, cars)
                            _uiState.value = state.copy(chargerConfig = _uiState.value.chargerConfig)
                            recalculate()
                        }
                    } ?: run {
                        _uiState.update { it.copy(cars = cars, isLoading = false) }
                    }
                } else {
                    _uiState.update { it.copy(cars = emptyList(), isLoading = false) }
                }
            }
        }

        viewModelScope.launch {
            // 加载充电器配置
            configRepository.getChargerConfig().collect { config ->
                _uiState.update { it.copy(chargerConfig = config) }
                recalculate()
            }
        }
    }

    fun selectCar(car: Car) {
        _uiState.update { it.copy(selectedCar = car) }
        viewModelScope.launch {
            configRepository.saveSelectedCar(car.id)
            // 加载新选中车辆的配置
            configRepository.getCarPreferences(car.id).collect { carPrefs ->
                _uiState.update { currentState ->
                    currentState.copy(
                        currentPercent = carPrefs.currentPercent,
                        startTime = carPrefs.getStartTime(),
                        useCustomStartTime = carPrefs.useCustomStartTime,
                        endTime = carPrefs.getEndTime()
                    )
                }
                recalculate()
            }
        }
    }

    fun updateCurrentPercent(percent: Int) {
        _uiState.update { it.copy(currentPercent = percent) }
        viewModelScope.launch {
            _uiState.value.selectedCar?.let { car ->
                configRepository.saveCurrentPercent(car.id, percent)
            }
        }
        recalculate()
    }

    fun updateEndTime(dateTime: LocalDateTime) {
        val startTime = _uiState.value.startTime
        val showWarning = dateTime.isBefore(startTime) || dateTime.isEqual(startTime)
        _uiState.update { it.copy(endTime = dateTime, showTimeWarning = showWarning) }
        viewModelScope.launch {
            _uiState.value.selectedCar?.let { car ->
                configRepository.saveEndTime(car.id, dateTime)
            }
        }
        recalculate()
    }

    fun updateStartTime(dateTime: LocalDateTime) {
        _uiState.update { it.copy(startTime = dateTime, useCustomStartTime = true) }
        viewModelScope.launch {
            _uiState.value.selectedCar?.let { car ->
                configRepository.saveStartTime(car.id, dateTime, true)
            }
        }
        recalculate()
    }

    fun setUseCustomStartTime(useCustom: Boolean) {
        val newStartTime = if (!useCustom) LocalDateTime.now() else _uiState.value.startTime
        _uiState.update {
            it.copy(
                useCustomStartTime = useCustom,
                startTime = newStartTime
            )
        }
        viewModelScope.launch {
            _uiState.value.selectedCar?.let { car ->
                configRepository.saveStartTime(car.id, newStartTime, useCustom)
            }
        }
        recalculate()
    }

    private fun recalculate() {
        val state = _uiState.value
        val car = state.selectedCar

        val now = LocalDateTime.now()

        // 计算开始时间：如果自定义，使用选择的时间；否则使用现在
        val startDateTime = if (state.useCustomStartTime) {
            state.startTime
        } else {
            now
        }

        // 直接使用用户选择的结束时间（包含日期）
        val endDateTime = state.endTime

        // 检查时间是否有效
        val showWarning = endDateTime.isBefore(startDateTime) || endDateTime.isEqual(startDateTime)

        // 如果没有选择车辆，显示占位结果
        val result = if (car != null) {
            calculateChargingUseCase(
                currentPercent = state.currentPercent,
                startTime = startDateTime,
                endTime = endDateTime,
                batteryCapacity = car.batteryCapacity,
                config = state.chargerConfig
            )
        } else {
            // 创建空结果，显示横杠
            ChargingResult(
                recommendedCurrent = 0,
                recommendedPowerKw = 0.0f,
                estimatedChargingMinutes = 0,
                estimatedFullChargeTime = "--:--",
                message = "请选择车辆以查看充电建议",
                isFeasible = false,
                requiredCurrent = 0,
                requiredPowerKw = 0.0f
            )
        }

        _uiState.update { it.copy(chargingResult = result, showTimeWarning = showWarning) }
    }
}
