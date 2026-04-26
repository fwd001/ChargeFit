package com.chargefit.domain.model

data class ChargingResult(
    val recommendedCurrent: Int,
    val recommendedPowerKw: Float,
    val estimatedChargingMinutes: Int,
    val estimatedFullChargeTime: String,
    val isFeasible: Boolean,
    val requiredCurrent: Int,
    val requiredPowerKw: Float,
    val message: String
)
