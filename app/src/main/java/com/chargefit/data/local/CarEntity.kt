package com.chargefit.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.chargefit.domain.model.Car
import com.chargefit.domain.model.CarIconType

@Entity(tableName = "cars")
data class CarEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val batteryCapacity: Float,
    val iconType: String,
    val isDefault: Boolean,
    val createdAt: Long
) {
    fun toDomain(): Car = Car(
        id = id,
        name = name,
        batteryCapacity = batteryCapacity,
        iconType = CarIconType.valueOf(iconType),
        isDefault = isDefault,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(car: Car): CarEntity = CarEntity(
            id = car.id,
            name = car.name,
            batteryCapacity = car.batteryCapacity,
            iconType = car.iconType.name,
            isDefault = car.isDefault,
            createdAt = car.createdAt
        )
    }
}
