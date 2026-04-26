package com.chargefit.domain.model

data class ChargerConfig(
    val voltage: Int = 220,
    val maxCurrent: Int = 32,
    val currentStep: Int = 1
)
