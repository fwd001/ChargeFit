package com.chargefit.domain.model

enum class CarIconType {
    TESLA,
    GENERIC
}

data class Car(
    val id: Long = 0,
    val name: String,
    val batteryCapacity: Float,
    val iconType: CarIconType = CarIconType.GENERIC,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
