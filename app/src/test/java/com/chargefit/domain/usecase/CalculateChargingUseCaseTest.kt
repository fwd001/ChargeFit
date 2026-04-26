package com.chargefit.domain.usecase

import com.chargefit.domain.model.ChargerConfig
import com.chargefit.domain.model.VoltageType
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDateTime

class CalculateChargingUseCaseTest {

    private val useCase = CalculateChargingUseCase()

    // ==================== 基础功能测试 ====================

    @Test
    fun `calculate with normal parameters returns feasible result`() {
        val startTime = LocalDateTime.of(2026, 4, 26, 22, 0)
        val endTime = LocalDateTime.of(2026, 4, 27, 8, 0)
        val config = ChargerConfig(VoltageType.SINGLE_PHASE, maxCurrent = 32, currentStep = 1)

        val result = useCase(
            currentPercent = 20,
            startTime = startTime,
            endTime = endTime,
            batteryCapacity = 60f,
            config = config
        )

        assertThat(result.isFeasible).isTrue()
        assertThat(result.recommendedCurrent).isGreaterThan(0)
        assertThat(result.recommendedPowerKw).isGreaterThan(0f)
        assertThat(result.estimatedChargingMinutes).isGreaterThan(0)
    }

    @Test
    fun `calculate with end time before start time returns infeasible result`() {
        val startTime = LocalDateTime.of(2026, 4, 26, 22, 0)
        val endTime = LocalDateTime.of(2026, 4, 26, 20, 0) // 早于开始时间
        val config = ChargerConfig(VoltageType.SINGLE_PHASE, maxCurrent = 32, currentStep = 1)

        val result = useCase(
            currentPercent = 20,
            startTime = startTime,
            endTime = endTime,
            batteryCapacity = 60f,
            config = config
        )

        assertThat(result.isFeasible).isFalse()
        assertThat(result.recommendedCurrent).isEqualTo(0)
        assertThat(result.message).contains("结束时间必须晚于开始时间")
    }

    @Test
    fun `calculate with same start and end time returns infeasible result`() {
        val time = LocalDateTime.of(2026, 4, 26, 22, 0)
        val config = ChargerConfig(VoltageType.SINGLE_PHASE, maxCurrent = 32, currentStep = 1)

        val result = useCase(
            currentPercent = 20,
            startTime = time,
            endTime = time,
            batteryCapacity = 60f,
            config = config
        )

        assertThat(result.isFeasible).isFalse()
        assertThat(result.message).contains("结束时间必须晚于开始时间")
    }

    // ==================== 电流计算测试 ====================

    @Test
    fun `calculate with 100 percent battery returns zero current`() {
        val startTime = LocalDateTime.of(2026, 4, 26, 22, 0)
        val endTime = LocalDateTime.of(2026, 4, 27, 8, 0)
        val config = ChargerConfig(VoltageType.SINGLE_PHASE, maxCurrent = 32, currentStep = 1)

        val result = useCase(
            currentPercent = 100,
            startTime = startTime,
            endTime = endTime,
            batteryCapacity = 60f,
            config = config
        )

        assertThat(result.recommendedCurrent).isEqualTo(0)
        assertThat(result.estimatedChargingMinutes).isEqualTo(0)
    }

    @Test
    fun `calculate with 0 percent battery returns max current when time is short`() {
        val startTime = LocalDateTime.of(2026, 4, 26, 22, 0)
        val endTime = LocalDateTime.of(2026, 4, 26, 23, 0) // 只有1小时
        val config = ChargerConfig(VoltageType.SINGLE_PHASE, maxCurrent = 32, currentStep = 1)

        val result = useCase(
            currentPercent = 0,
            startTime = startTime,
            endTime = endTime,
            batteryCapacity = 60f,
            config = config
        )

        assertThat(result.isFeasible).isFalse() // 1小时无法充满60度电
        assertThat(result.recommendedCurrent).isEqualTo(32) // 返回最大电流
    }

    @Test
    fun `calculate respects current step configuration`() {
        val startTime = LocalDateTime.of(2026, 4, 26, 22, 0)
        val endTime = LocalDateTime.of(2026, 4, 27, 8, 0)
        val config = ChargerConfig(VoltageType.SINGLE_PHASE, maxCurrent = 32, currentStep = 5)

        val result = useCase(
            currentPercent = 20,
            startTime = startTime,
            endTime = endTime,
            batteryCapacity = 60f,
            config = config
        )

        assertThat(result.recommendedCurrent % 5).isEqualTo(0) // 应该是5的倍数
    }

    // ==================== 电压类型测试 ====================

    @Test
    fun `calculate with three phase voltage returns higher power`() {
        val startTime = LocalDateTime.of(2026, 4, 26, 22, 0)
        val endTime = LocalDateTime.of(2026, 4, 27, 8, 0)
        
        val singlePhaseConfig = ChargerConfig(VoltageType.SINGLE_PHASE, maxCurrent = 32, currentStep = 1)
        val threePhaseConfig = ChargerConfig(VoltageType.THREE_PHASE, maxCurrent = 32, currentStep = 1)

        val singlePhaseResult = useCase(
            currentPercent = 20,
            startTime = startTime,
            endTime = endTime,
            batteryCapacity = 60f,
            config = singlePhaseConfig
        )

        val threePhaseResult = useCase(
            currentPercent = 20,
            startTime = startTime,
            endTime = endTime,
            batteryCapacity = 60f,
            config = threePhaseConfig
        )

        // 三相电功率应该更高
        assertThat(threePhaseResult.recommendedPowerKw).isGreaterThan(singlePhaseResult.recommendedPowerKw)
    }

    // ==================== 边界条件测试 ====================

    @Test
    fun `calculate with very short charging time`() {
        val startTime = LocalDateTime.of(2026, 4, 26, 22, 0)
        val endTime = LocalDateTime.of(2026, 4, 26, 22, 15) // 15分钟
        val config = ChargerConfig(VoltageType.SINGLE_PHASE, maxCurrent = 32, currentStep = 1)

        val result = useCase(
            currentPercent = 50,
            startTime = startTime,
            endTime = endTime,
            batteryCapacity = 60f,
            config = config
        )

        // 15分钟充30度电是不可能的
        assertThat(result.isFeasible).isFalse()
    }

    @Test
    fun `calculate with very long charging time`() {
        val startTime = LocalDateTime.of(2026, 4, 26, 22, 0)
        val endTime = LocalDateTime.of(2026, 4, 29, 22, 0) // 3天
        val config = ChargerConfig(VoltageType.SINGLE_PHASE, maxCurrent = 32, currentStep = 1)

        val result = useCase(
            currentPercent = 20,
            startTime = startTime,
            endTime = endTime,
            batteryCapacity = 60f,
            config = config
        )

        // 时间充足，应该使用最小电流
        assertThat(result.isFeasible).isTrue()
        assertThat(result.recommendedCurrent).isAtLeast(5) // 最小5A
    }

    @Test
    fun `calculate with small battery capacity`() {
        val startTime = LocalDateTime.of(2026, 4, 26, 22, 0)
        val endTime = LocalDateTime.of(2026, 4, 27, 8, 0)
        val config = ChargerConfig(VoltageType.SINGLE_PHASE, maxCurrent = 32, currentStep = 1)

        val result = useCase(
            currentPercent = 20,
            startTime = startTime,
            endTime = endTime,
            batteryCapacity = 10f, // 小电池
            config = config
        )

        assertThat(result.isFeasible).isTrue()
        assertThat(result.recommendedCurrent).isLessThan(32) // 不需要最大电流
    }

    @Test
    fun `calculate with large battery capacity`() {
        val startTime = LocalDateTime.of(2026, 4, 26, 22, 0)
        val endTime = LocalDateTime.of(2026, 4, 27, 8, 0)
        val config = ChargerConfig(VoltageType.SINGLE_PHASE, maxCurrent = 32, currentStep = 1)

        val result = useCase(
            currentPercent = 20,
            startTime = startTime,
            endTime = endTime,
            batteryCapacity = 150f, // 大电池
            config = config
        )

        // 10小时充120度电，220V32A = 7kW，70度电，不够
        assertThat(result.isFeasible).isFalse()
    }

    // ==================== 结果格式测试 ====================

    @Test
    fun `result time format is correct`() {
        val startTime = LocalDateTime.of(2026, 4, 26, 22, 0)
        val endTime = LocalDateTime.of(2026, 4, 27, 8, 0)
        val config = ChargerConfig(VoltageType.SINGLE_PHASE, maxCurrent = 32, currentStep = 1)

        val result = useCase(
            currentPercent = 20,
            startTime = startTime,
            endTime = endTime,
            batteryCapacity = 60f,
            config = config
        )

        // 验证时间格式 HH:mm
        assertThat(result.estimatedFullChargeTime).matches("\\d{2}:\\d{2}")
    }

    @Test
    fun `result message contains current and power info when feasible`() {
        val startTime = LocalDateTime.of(2026, 4, 26, 22, 0)
        val endTime = LocalDateTime.of(2026, 4, 27, 8, 0)
        val config = ChargerConfig(VoltageType.SINGLE_PHASE, maxCurrent = 32, currentStep = 1)

        val result = useCase(
            currentPercent = 20,
            startTime = startTime,
            endTime = endTime,
            batteryCapacity = 60f,
            config = config
        )

        assertThat(result.message).contains("A")
        assertThat(result.message).contains("kW")
    }
}