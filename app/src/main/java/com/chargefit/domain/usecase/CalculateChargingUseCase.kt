package com.chargefit.domain.usecase

import com.chargefit.domain.model.ChargingResult
import com.chargefit.domain.model.ChargerConfig
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import javax.inject.Inject

class CalculateChargingUseCase @Inject constructor() {

    operator fun invoke(
        currentPercent: Int,
        startTime: LocalDateTime,
        endTime: LocalDateTime,
        batteryCapacity: Float,
        config: ChargerConfig
    ): ChargingResult {
        // 计算需要补充的电量 (kWh)
        val needKwh = batteryCapacity * (100 - currentPercent) / 100f

        // 计算剩余时间（分钟）
        val remainingMinutes = ChronoUnit.MINUTES.between(startTime, endTime).toInt()

        if (remainingMinutes <= 0) {
            return ChargingResult(
                recommendedCurrent = 0,
                recommendedPowerKw = 0f,
                estimatedChargingMinutes = 0,
                estimatedFullChargeTime = "--:--",
                isFeasible = false,
                requiredCurrent = 0,
                requiredPowerKw = 0f,
                message = "结束时间必须晚于开始时间"
            )
        }

        // 计算满足目标时间所需的最小功率和电流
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

        // 计算推荐功率 (kW)
        val recommendedPowerKw = config.voltage * recommendedCurrent / 1000f

        // 计算实际充电时长
        // 用 ceil 避免因为截断导致时间偏乐观
        val rawChargingMinutes = ceil((needKwh / recommendedPowerKw * 60).toDouble()).toInt()

        // 计算预计充满时间（不允许比结束时间晚超过 15 分钟）
        val latestAllowedTime = endTime.plusMinutes(15)
        val rawFullChargeTime = startTime.plusMinutes(rawChargingMinutes.toLong())
        val fullChargeTime = if (rawFullChargeTime.isAfter(latestAllowedTime)) {
            latestAllowedTime
        } else {
            rawFullChargeTime
        }
        val actualChargingMinutes = ChronoUnit.MINUTES.between(startTime, fullChargeTime).toInt().coerceAtLeast(0)
        val formatter = DateTimeFormatter.ofPattern("HH:mm")

        // 构建提示信息，包含电流和功率
        val message = buildMessage(
            isFeasible = isFeasible,
            recommendedCurrent = recommendedCurrent,
            recommendedPowerKw = recommendedPowerKw,
            steppedRequiredCurrent = steppedRequiredCurrent,
            requiredPowerKw = requiredPowerKw,
            maxCurrent = config.maxCurrent,
            fullChargeTime = fullChargeTime.format(formatter)
        )

        return ChargingResult(
            recommendedCurrent = recommendedCurrent,
            recommendedPowerKw = recommendedPowerKw,
            estimatedChargingMinutes = actualChargingMinutes,
            estimatedFullChargeTime = fullChargeTime.format(formatter),
            isFeasible = isFeasible,
            requiredCurrent = steppedRequiredCurrent,
            requiredPowerKw = requiredPowerKw,
            message = message
        )
    }

    private fun buildMessage(
        isFeasible: Boolean,
        recommendedCurrent: Int,
        recommendedPowerKw: Float,
        steppedRequiredCurrent: Int,
        requiredPowerKw: Float,
        maxCurrent: Int,
        fullChargeTime: String
    ): String {
        val recommendedPowerStr = String.format("%.1f", recommendedPowerKw)
        val requiredPowerStr = String.format("%.1f", requiredPowerKw)

        return when {
            !isFeasible -> {
                "所需电流 ${steppedRequiredCurrent}A (${requiredPowerStr}kW) 超出最大电流 ${maxCurrent}A，无法在目标时间内充满"
            }
            recommendedCurrent < steppedRequiredCurrent -> {
                "建议使用 ${recommendedCurrent}A (${recommendedPowerStr}kW)，将在 ${fullChargeTime} 左右充满"
            }
            else -> {
                "使用 ${recommendedCurrent}A (${recommendedPowerStr}kW) 即可在目标时间前充满"
            }
        }
    }

    private fun roundToStep(value: Int, step: Int): Int {
        if (step <= 1) return value.coerceAtLeast(5)
        return ((value + step / 2) / step) * step
    }
}
