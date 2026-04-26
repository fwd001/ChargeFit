package com.chargefit.domain.usecase

import com.chargefit.domain.model.ChargingResult
import com.chargefit.domain.model.ChargerConfig
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

class CalculateChargingUseCase @Inject constructor() {

    operator fun invoke(
        currentPercent: Int,
        targetTime: LocalTime,
        batteryCapacity: Float,
        config: ChargerConfig
    ): ChargingResult {
        val currentTime = LocalDateTime.now()
        val now = currentTime.toLocalTime()

        // 计算需要补充的电量 (kWh)
        val needKwh = batteryCapacity * (100 - currentPercent) / 100f

        // 计算剩余时间（分钟）
        val remainingMinutes = calculateRemainingMinutes(now, targetTime)

        if (remainingMinutes <= 0) {
            return ChargingResult(
                recommendedCurrent = 0,
                estimatedChargingMinutes = 0,
                estimatedFullChargeTime = "--:--",
                isFeasible = false,
                requiredCurrent = 0,
                message = "目标时间已过，请选择未来的时间"
            )
        }

        // 计算满足目标时间所需的最小电流
        val requiredPowerKw = needKwh / (remainingMinutes / 60f)
        val requiredCurrent = (requiredPowerKw * 1000 / config.voltage).toInt()

        // 应用电流步进
        val steppedRequiredCurrent = roundToStep(requiredCurrent, config.currentStep)

        // 判断是否可行
        val isFeasible = steppedRequiredCurrent <= config.maxCurrent

        // 推荐电流（取步进后的值，但不能超过最大电流）
        val recommendedCurrent = if (isFeasible) {
            steppedRequiredCurrent
        } else {
            config.maxCurrent
        }

        // 计算实际充电时长
        val recommendedPowerKw = config.voltage * recommendedCurrent / 1000f
        val actualChargingMinutes = (needKwh / recommendedPowerKw * 60).toInt()

        // 计算预计充满时间
        val fullChargeTime = now.plusMinutes(actualChargingMinutes.toLong())
        val formatter = DateTimeFormatter.ofPattern("HH:mm")

        val message = when {
            !isFeasible -> "所需电流 ${steppedRequiredCurrent}A 超出最大电流 ${config.maxCurrent}A，无法在目标时间内充满"
            recommendedCurrent < steppedRequiredCurrent -> "建议使用 ${recommendedCurrent}A，将在 ${fullChargeTime.format(formatter)} 左右充满"
            else -> "使用 ${recommendedCurrent}A 即可在目标时间前充满"
        }

        return ChargingResult(
            recommendedCurrent = recommendedCurrent,
            estimatedChargingMinutes = actualChargingMinutes,
            estimatedFullChargeTime = fullChargeTime.format(formatter),
            isFeasible = isFeasible,
            requiredCurrent = steppedRequiredCurrent,
            message = message
        )
    }

    private fun calculateRemainingMinutes(current: LocalTime, target: LocalTime): Int {
        var minutes = target.toSecondOfDay() / 60 - current.toSecondOfDay() / 60
        if (minutes < 0) {
            minutes += 24 * 60 // 假设是第二天
        }
        return minutes
    }

    private fun roundToStep(value: Int, step: Int): Int {
        if (step <= 1) return value.coerceAtLeast(5)
        return ((value + step / 2) / step) * step
    }
}
