package com.chargefit.domain.model

data class ChargingResult(
    val recommendedCurrent: Int,
    val estimatedChargingMinutes: Int,
    val estimatedFullChargeTime: String,
    val isFeasible: Boolean,
    val requiredCurrent: Int,
    val message: String
)
