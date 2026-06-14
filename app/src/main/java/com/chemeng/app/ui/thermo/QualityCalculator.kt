package com.chemeng.app.ui.thermo

import com.chemeng.app.data.thermo.SaturatedPoint

data class QualityResult(
    val quality: Double,
    val temperatureC: Double,
    val v: Double,
    val h: Double,
    val s: Double,
    val pressureBar: Double
)

enum class QualityMode { ENTHALPY, FRACTION, ENTROPY }

object QualityCalculator {

    fun fromEnthalpy(point: SaturatedPoint, hGiven: Double): QualityResult {
        val x = if (point.hfg != 0.0) (hGiven - point.hf) / point.hfg else 0.0
        val clamped = x.coerceIn(0.0, 1.0)
        return build(point, clamped)
    }

    fun fromQuality(point: SaturatedPoint, xPercent: Double): QualityResult {
        val clamped = (xPercent / 100.0).coerceIn(0.0, 1.0)
        return build(point, clamped)
    }

    fun fromEntropy(point: SaturatedPoint, sGiven: Double): QualityResult {
        val x = if (point.sg - point.sf != 0.0) (sGiven - point.sf) / (point.sg - point.sf) else 0.0
        val clamped = x.coerceIn(0.0, 1.0)
        return build(point, clamped)
    }

    private fun build(point: SaturatedPoint, x: Double) = QualityResult(
        quality = x * 100,
        temperatureC = point.temperatureC,
        v = point.vf + x * (point.vg - point.vf),
        h = point.hf + x * point.hfg,
        s = point.sf + x * (point.sg - point.sf),
        pressureBar = point.pressureBar
    )
}
