package com.chargefit.data.repository

import com.chargefit.data.local.CarDao
import com.chargefit.data.local.CarEntity
import com.chargefit.domain.model.Car
import com.chargefit.domain.repository.ICarRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CarRepositoryImpl @Inject constructor(
    private val carDao: CarDao
) : ICarRepository {

    override fun getAllCars(): Flow<List<Car>> {
        return carDao.getAllCars().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getDefaultCar(): Flow<Car?> {
        return carDao.getDefaultCar().map { it?.toDomain() }
    }

    override suspend fun getCarById(id: Long): Car? {
        return carDao.getCarById(id)?.toDomain()
    }

    override suspend fun insertCar(car: Car) {
        val entity = CarEntity.fromDomain(car)
        carDao.insertCar(entity)
        // 如果这是第一辆车，设为默认
        if (car.isDefault) {
            carDao.clearDefault()
            carDao.setDefault(entity.id)
        }
    }

    override suspend fun updateCar(car: Car) {
        carDao.updateCar(CarEntity.fromDomain(car))
    }

    override suspend fun deleteCar(car: Car) {
        carDao.deleteCar(CarEntity.fromDomain(car))
    }

    override suspend fun setDefaultCar(carId: Long) {
        carDao.clearDefault()
        carDao.setDefault(carId)
    }
}
