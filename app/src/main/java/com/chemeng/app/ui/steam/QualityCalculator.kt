package com.chemeng.app.ui.steam

import com.chemeng.app.data.steam.SaturatedPoint

data class QualityResult(
    val quality: Double,
    val temperatureC: Double,
    val v: Double,
    val h: Double,
    val s: Double,
    val pressureBar: Double
)

object QualityCalculator {

    fun fromEnthalpy(point: SaturatedPoint, hGiven: Double): QualityResult {
        val x = if (point.hfg != 0.0) (hGiven - point.hf) / point.hfg else 0.0
        val clamped = x.coerceIn(0.0, 1.0)
        return QualityResult(
            quality = clamped * 100,
            temperatureC = point.temperatureC,
            v = point.vf + clamped * (point.vg - point.vf),
            h = point.hf + clamped * point.hfg,
            s = point.sf + clamped * (point.sg - point.sf),
            pressureBar = point.pressureBar
        )
    }

    fun fromEntropy(point: SaturatedPoint, sGiven: Double): QualityResult {
        val x = if (point.sg - point.sf != 0.0) (sGiven - point.sf) / (point.sg - point.sf) else 0.0
        val clamped = x.coerceIn(0.0, 1.0)
        return QualityResult(
            quality = clamped * 100,
            temperatureC = point.temperatureC,
            v = point.vf + clamped * (point.vg - point.vf),
            h = point.hf + clamped * point.hfg,
            s = point.sf + clamped * (point.sg - point.sf),
            pressureBar = point.pressureBar
        )
    }
}
