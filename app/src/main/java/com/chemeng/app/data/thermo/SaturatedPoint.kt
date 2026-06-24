package com.chemeng.app.data.thermo

data class SaturatedPoint(
    val temperatureC: Double,
    val pressureBar: Double,
    val vf: Double,
    val vg: Double,
    val hf: Double,
    val hfg: Double,
    val sf: Double,
    val sg: Double
) {
    val hg: Double get() = hf + hfg
}
