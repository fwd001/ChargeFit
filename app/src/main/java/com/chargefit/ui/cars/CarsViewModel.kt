package com.chargefit.ui.cars

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chargefit.domain.model.Car
import com.chargefit.domain.model.CarIconType
import com.chargefit.domain.repository.ICarRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CarsUiState(
    val cars: List<Car> = emptyList(),
    val isLoading: Boolean = true,
    val showAddDialog: Boolean = false,
    val editingCar: Car? = null,
    val carToDelete: Car? = null
)

@HiltViewModel
class CarsViewModel @Inject constructor(
    private val carRepository: ICarRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CarsUiState())
    val uiState: StateFlow<CarsUiState> = _uiState.asStateFlow()

    init {
        loadCars()
    }

    private fun loadCars() {
        viewModelScope.launch {
            carRepository.getAllCars().collect { cars ->
                _uiState.update { it.copy(cars = cars, isLoading = false) }
            }
        }
    }

    fun showAddDialog() {
        _uiState.update { it.copy(showAddDialog = true, editingCar = null) }
    }

    fun showEditDialog(car: Car) {
        _uiState.update { it.copy(showAddDialog = true, editingCar = car) }
    }

    fun dismissDialog() {
        _uiState.update { it.copy(showAddDialog = false, editingCar = null) }
    }

    fun showDeleteConfirmation(car: Car) {
        _uiState.update { it.copy(carToDelete = car) }
    }

    fun dismissDeleteConfirmation() {
        _uiState.update { it.copy(carToDelete = null) }
    }

    fun saveCar(name: String, batteryCapacity: Float, iconType: CarIconType, isDefault: Boolean) {
        viewModelScope.launch {
            val editingCar = _uiState.value.editingCar
            if (editingCar != null) {
                // 更新现有车辆
                val updatedCar = editingCar.copy(
                    name = name,
                    batteryCapacity = batteryCapacity,
                    iconType = iconType
                )
                carRepository.updateCar(updatedCar)
                if (isDefault) {
                    carRepository.setDefaultCar(editingCar.id)
                }
            } else {
                // 添加新车辆
                val newCar = Car(
                    name = name,
                    batteryCapacity = batteryCapacity,
                    iconType = iconType,
                    isDefault = isDefault
                )
                carRepository.insertCar(newCar)
            }
            dismissDialog()
        }
    }

    fun deleteCar() {
        viewModelScope.launch {
            _uiState.value.carToDelete?.let { car ->
                carRepository.deleteCar(car)
            }
            dismissDeleteConfirmation()
        }
    }

    fun setDefaultCar(car: Car) {
        viewModelScope.launch {
            carRepository.setDefaultCar(car.id)
        }
    }
}
