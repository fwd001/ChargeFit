package com.chargefit.domain.repository

import com.chargefit.domain.model.Car
import kotlinx.coroutines.flow.Flow

interface ICarRepository {
    fun getAllCars(): Flow<List<Car>>
    fun getDefaultCar(): Flow<Car?>
    suspend fun getCarById(id: Long): Car?
    suspend fun insertCar(car: Car)
    suspend fun updateCar(car: Car)
    suspend fun deleteCar(car: Car)
    suspend fun setDefaultCar(carId: Long)
}
