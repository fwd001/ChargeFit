package com.chargefit.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chargefit.domain.model.Car
import com.chargefit.domain.model.ChargerConfig
import com.chargefit.domain.model.ChargingResult
import com.chargefit.domain.repository.ICarRepository
import com.chargefit.domain.repository.IConfigRepository
import com.chargefit.domain.usecase.CalculateChargingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalTime
import javax.inject.Inject

data class HomeUiState(
    val cars: List<Car> = emptyList(),
    val selectedCar: Car? = null,
    val currentPercent: Int = 20,
    val targetTime: LocalTime = LocalTime.now().plusHours(2),
    val chargerConfig: ChargerConfig = ChargerConfig(),
    val chargingResult: ChargingResult? = null,
    val isLoading: Boolean = true
)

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
            // 加载车辆列表
            carRepository.getAllCars().collect { cars ->
                _uiState.update { state ->
                    val selectedCar = state.selectedCar ?: cars.find { it.isDefault } ?: cars.firstOrNull()
                    state.copy(cars = cars, selectedCar = selectedCar, isLoading = false)
                }
                recalculate()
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
        recalculate()
    }

    fun updateCurrentPercent(percent: Int) {
        _uiState.update { it.copy(currentPercent = percent) }
        recalculate()
    }

    fun updateTargetTime(time: LocalTime) {
        _uiState.update { it.copy(targetTime = time) }
        recalculate()
    }

    private fun recalculate() {
        val state = _uiState.value
        val car = state.selectedCar ?: return

        val result = calculateChargingUseCase(
            currentPercent = state.currentPercent,
            targetTime = state.targetTime,
            batteryCapacity = car.batteryCapacity,
            config = state.chargerConfig
        )

        _uiState.update { it.copy(chargingResult = result) }
    }
}
