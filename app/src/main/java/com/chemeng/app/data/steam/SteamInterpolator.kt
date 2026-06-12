package com.chemeng.app.data.steam

object SteamInterpolator {

    fun findByTemperature(points: List<SaturatedPoint>, tempC: Double): SaturatedPoint? {
        if (points.isEmpty()) return null
        val sorted = points.sortedBy { it.temperatureC }
        if (tempC <= sorted.first().temperatureC) return sorted.first()
        if (tempC >= sorted.last().temperatureC) return sorted.last()
        return interpolate(sorted, tempC, SaturatedPoint::temperatureC)
    }

    fun findByPressure(points: List<SaturatedPoint>, pressureBar: Double): SaturatedPoint? {
        if (points.isEmpty()) return null
        val sorted = points.sortedBy { it.pressureBar }
        if (pressureBar <= sorted.first().pressureBar) return sorted.first()
        if (pressureBar >= sorted.last().pressureBar) return sorted.last()
        return interpolate(sorted, pressureBar, SaturatedPoint::pressureBar)
    }

    private fun interpolate(
        sorted: List<SaturatedPoint>,
        target: Double,
        selector: (SaturatedPoint) -> Double
    ): SaturatedPoint? {
        for (i in 0 until sorted.size - 1) {
            val lower = sorted[i]
            val upper = sorted[i + 1]
            val tLower = selector(lower)
            val tUpper = selector(upper)
            if (target in tLower..tUpper) {
                val fraction = if (tUpper == tLower) 0.0 else (target - tLower) / (tUpper - tLower)
                return SaturatedPoint(
                    temperatureC = lerp(lower.temperatureC, upper.temperatureC, fraction),
                    pressureBar = lerp(lower.pressureBar, upper.pressureBar, fraction),
                    vf = lerp(lower.vf, upper.vf, fraction),
                    vg = lerp(lower.vg, upper.vg, fraction),
                    hf = lerp(lower.hf, upper.hf, fraction),
                    hfg = lerp(lower.hfg, upper.hfg, fraction),
                    sf = lerp(lower.sf, upper.sf, fraction),
                    sg = lerp(lower.sg, upper.sg, fraction)
                )
            }
        }
        return null
    }

    private fun lerp(a: Double, b: Double, t: Double): Double = a + (b - a) * t
}
