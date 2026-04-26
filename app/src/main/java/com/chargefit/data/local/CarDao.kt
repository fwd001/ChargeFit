package com.chargefit.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CarDao {
    @Query("SELECT * FROM cars ORDER BY createdAt DESC")
    fun getAllCars(): Flow<List<CarEntity>>

    @Query("SELECT * FROM cars WHERE isDefault = 1 LIMIT 1")
    fun getDefaultCar(): Flow<CarEntity?>

    @Query("SELECT * FROM cars WHERE id = :id")
    suspend fun getCarById(id: Long): CarEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCar(car: CarEntity)

    @Update
    suspend fun updateCar(car: CarEntity)

    @Delete
    suspend fun deleteCar(car: CarEntity)

    @Query("UPDATE cars SET isDefault = 0")
    suspend fun clearDefault()

    @Query("UPDATE cars SET isDefault = 1 WHERE id = :carId")
    suspend fun setDefault(carId: Long)
}
