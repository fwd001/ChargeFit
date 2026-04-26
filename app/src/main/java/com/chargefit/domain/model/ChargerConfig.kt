package com.chargefit.domain.model

enum class VoltageType(val voltage: Int, val displayName: String, val description: String) {
    SINGLE_PHASE(220, "220V", "单相电（家用）"),
    THREE_PHASE(380, "380V", "三相电（商用/别墅）")
}

data class ChargerConfig(
    val voltageType: VoltageType = VoltageType.SINGLE_PHASE,
    val maxCurrent: Int = 32,
    val currentStep: Int = 1
) {
    val voltage: Int get() = voltageType.voltage
}
