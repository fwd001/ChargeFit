package com.chargefit.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ModelTest {

    // ==================== Car Model Tests ====================

    @Test
    fun `car default values are correct`() {
        val car = Car(
            name = "Test Car",
            batteryCapacity = 60f
        )

        assertThat(car.id).isEqualTo(0)
        assertThat(car.iconType).isEqualTo(CarIconType.GENERIC)
        assertThat(car.isDefault).isFalse()
        assertThat(car.createdAt).isGreaterThan(0)
    }

    @Test
    fun `car with all values set correctly`() {
        val car = Car(
            id = 1,
            name = "Tesla Model 3",
            batteryCapacity = 75f,
            iconType = CarIconType.TESLA,
            isDefault = true,
            createdAt = 1234567890
        )

        assertThat(car.id).isEqualTo(1)
        assertThat(car.name).isEqualTo("Tesla Model 3")
        assertThat(car.batteryCapacity).isEqualTo(75f)
        assertThat(car.iconType).isEqualTo(CarIconType.TESLA)
        assertThat(car.isDefault).isTrue()
        assertThat(car.createdAt).isEqualTo(1234567890)
    }

    @Test
    fun `car icon type has correct values`() {
        assertThat(CarIconType.values()).hasLength(2)
        assertThat(CarIconType.TESLA).isNotNull()
        assertThat(CarIconType.GENERIC).isNotNull()
    }

    // ==================== ChargerConfig Tests ====================

    @Test
    fun `charger config default values are correct`() {
        val config = ChargerConfig()

        assertThat(config.voltageType).isEqualTo(VoltageType.SINGLE_PHASE)
        assertThat(config.maxCurrent).isEqualTo(32)
        assertThat(config.currentStep).isEqualTo(1)
        assertThat(config.voltage).isEqualTo(220)
    }

    @Test
    fun `charger config with three phase voltage`() {
        val config = ChargerConfig(
            voltageType = VoltageType.THREE_PHASE,
            maxCurrent = 16,
            currentStep = 2
        )

        assertThat(config.voltageType).isEqualTo(VoltageType.THREE_PHASE)
        assertThat(config.voltage).isEqualTo(380)
        assertThat(config.maxCurrent).isEqualTo(16)
        assertThat(config.currentStep).isEqualTo(2)
    }

    @Test
    fun `voltage type has correct display info`() {
        assertThat(VoltageType.SINGLE_PHASE.voltage).isEqualTo(220)
        assertThat(VoltageType.SINGLE_PHASE.displayName).isEqualTo("220V")
        assertThat(VoltageType.SINGLE_PHASE.description).isEqualTo("单相电（家用）")

        assertThat(VoltageType.THREE_PHASE.voltage).isEqualTo(380)
        assertThat(VoltageType.THREE_PHASE.displayName).isEqualTo("380V")
        assertThat(VoltageType.THREE_PHASE.description).isEqualTo("三相电（商用/别墅）")
    }

    // ==================== ChargingResult Tests ====================

    @Test
    fun `charging result with feasible scenario`() {
        val result = ChargingResult(
            recommendedCurrent = 16,
            recommendedPowerKw = 3.5f,
            estimatedChargingMinutes = 480,
            estimatedFullChargeTime = "06:00",
            isFeasible = true,
            requiredCurrent = 15,
            requiredPowerKw = 3.3f,
            message = "使用 16A (3.5kW) 即可在目标时间前充满"
        )

        assertThat(result.isFeasible).isTrue()
        assertThat(result.recommendedCurrent).isEqualTo(16)
        assertThat(result.recommendedPowerKw).isEqualTo(3.5f)
        assertThat(result.estimatedChargingMinutes).isEqualTo(480)
        assertThat(result.estimatedFullChargeTime).isEqualTo("06:00")
    }

    @Test
    fun `charging result with infeasible scenario`() {
        val result = ChargingResult(
            recommendedCurrent = 32,
            recommendedPowerKw = 7.0f,
            estimatedChargingMinutes = 0,
            estimatedFullChargeTime = "--:--",
            isFeasible = false,
            requiredCurrent = 50,
            requiredPowerKw = 11.0f,
            message = "所需电流 50A (11.0kW) 超出最大电流 32A"
        )

        assertThat(result.isFeasible).isFalse()
        assertThat(result.recommendedCurrent).isEqualTo(32)
        assertThat(result.estimatedFullChargeTime).isEqualTo("--:--")
    }

    @Test
    fun `charging result with empty values`() {
        val result = ChargingResult(
            recommendedCurrent = 0,
            recommendedPowerKw = 0f,
            estimatedChargingMinutes = 0,
            estimatedFullChargeTime = "--:--",
            isFeasible = false,
            requiredCurrent = 0,
            requiredPowerKw = 0f,
            message = "请选择车辆以查看充电建议"
        )

        assertThat(result.recommendedCurrent).isEqualTo(0)
        assertThat(result.recommendedPowerKw).isEqualTo(0f)
        assertThat(result.isFeasible).isFalse()
    }
}