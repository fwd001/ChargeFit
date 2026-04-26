package com.chargefit.data.repository

import com.chargefit.data.local.CarDao
import com.chargefit.data.local.CarEntity
import com.chargefit.domain.model.Car
import com.chargefit.domain.model.CarIconType
import com.google.common.truth.Truth.assertThat
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Test

class CarRepositoryTest {

    private lateinit var repository: CarRepositoryImpl
    private lateinit var carDao: CarDao

    @Before
    fun setup() {
        carDao = mockk(relaxed = true)
        repository = CarRepositoryImpl(carDao)
    }

    @Test
    fun `getAllCars returns mapped domain models`() = runBlocking {
        val entities = listOf(
            CarEntity(id = 1, name = "Tesla", batteryCapacity = 75f, iconType = "TESLA", isDefault = true, createdAt = 1000),
            CarEntity(id = 2, name = "BYD", batteryCapacity = 60f, iconType = "GENERIC", isDefault = false, createdAt = 2000)
        )

        every { carDao.getAllCars() } returns flowOf(entities)

        val result = repository.getAllCars().first()

        assertThat(result).hasSize(2)
        assertThat(result[0].name).isEqualTo("Tesla")
        assertThat(result[0].iconType).isEqualTo(CarIconType.TESLA)
        assertThat(result[1].name).isEqualTo("BYD")
    }

    @Test
    fun `getDefaultCar returns default car`() = runBlocking {
        val defaultEntity = CarEntity(id = 1, name = "Default", batteryCapacity = 60f, isDefault = true, createdAt = 1000)

        every { carDao.getDefaultCar() } returns flowOf(defaultEntity)

        val result = repository.getDefaultCar().first()

        assertThat(result).isNotNull()
        assertThat(result?.isDefault).isTrue()
    }

    @Test
    fun `getDefaultCar returns null when no default`() = runBlocking {
        every { carDao.getDefaultCar() } returns flowOf(null)

        val result = repository.getDefaultCar().first()

        assertThat(result).isNull()
    }

    @Test
    fun `getCarById returns correct car`() = runBlocking {
        val entity = CarEntity(id = 1, name = "Test", batteryCapacity = 60f, createdAt = 1000)

        coEvery { carDao.getCarById(1) } returns entity

        val result = repository.getCarById(1)

        assertThat(result).isNotNull()
        assertThat(result?.id).isEqualTo(1)
        assertThat(result?.name).isEqualTo("Test")
    }

    @Test
    fun `insertCar inserts entity and sets default if needed`() = runBlocking {
        val car = Car(name = "New Car", batteryCapacity = 70f, isDefault = true)

        coEvery { carDao.insertCar(any()) } returns 1L
        coEvery { carDao.clearDefault() } returns Unit
        coEvery { carDao.setDefault(any()) } returns Unit

        repository.insertCar(car)

        coVerify { carDao.insertCar(any()) }
        coVerify { carDao.clearDefault() }
        coVerify { carDao.setDefault(1) }
    }

    @Test
    fun `updateCar updates entity`() = runBlocking {
        val car = Car(id = 1, name = "Updated", batteryCapacity = 80f)

        coEvery { carDao.updateCar(any()) } returns Unit

        repository.updateCar(car)

        coVerify { carDao.updateCar(any()) }
    }

    @Test
    fun `deleteCar deletes entity`() = runBlocking {
        val car = Car(id = 1, name = "To Delete", batteryCapacity = 60f)

        coEvery { carDao.deleteCar(any()) } returns Unit

        repository.deleteCar(car)

        coVerify { carDao.deleteCar(any()) }
    }

    @Test
    fun `setDefaultCar clears and sets new default`() = runBlocking {
        coEvery { carDao.clearDefault() } returns Unit
        coEvery { carDao.setDefault(2) } returns Unit

        repository.setDefaultCar(2)

        coVerify { carDao.clearDefault() }
        coVerify { carDao.setDefault(2) }
    }

    @Test
    fun `car entity to domain conversion is correct`() {
        val entity = CarEntity(
            id = 1,
            name = "Tesla Model 3",
            batteryCapacity = 75f,
            iconType = "TESLA",
            isDefault = true,
            createdAt = 1234567890
        )

        val domain = entity.toDomain()

        assertThat(domain.id).isEqualTo(1)
        assertThat(domain.name).isEqualTo("Tesla Model 3")
        assertThat(domain.batteryCapacity).isEqualTo(75f)
        assertThat(domain.iconType).isEqualTo(CarIconType.TESLA)
        assertThat(domain.isDefault).isTrue()
        assertThat(domain.createdAt).isEqualTo(1234567890)
    }

    @Test
    fun `car entity from domain conversion is correct`() {
        val domain = Car(
            id = 1,
            name = "Tesla Model 3",
            batteryCapacity = 75f,
            iconType = CarIconType.TESLA,
            isDefault = true,
            createdAt = 1234567890
        )

        val entity = CarEntity.fromDomain(domain)

        assertThat(entity.id).isEqualTo(1)
        assertThat(entity.name).isEqualTo("Tesla Model 3")
        assertThat(entity.batteryCapacity).isEqualTo(75f)
        assertThat(entity.iconType).isEqualTo("TESLA")
        assertThat(entity.isDefault).isTrue()
    }

    @Test
    fun `unknown icon type defaults to generic`() {
        val entity = CarEntity(
            id = 1,
            name = "Test",
            batteryCapacity = 60f,
            iconType = "UNKNOWN",
            createdAt = 1000
        )

        val domain = entity.toDomain()

        assertThat(domain.iconType).isEqualTo(CarIconType.GENERIC)
    }
}