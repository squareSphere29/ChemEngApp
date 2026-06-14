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

    companion object {
        fun fromCsvLine(line: String): SaturatedPoint? {
            val parts = line.trim().split(",").map { it.trim() }
            if (parts.size < 8) return null
            return try {
                SaturatedPoint(
                    temperatureC = parts[0].toDouble(),
                    pressureBar = parts[1].toDouble(),
                    vf = parts[2].toDouble(),
                    vg = parts[3].toDouble(),
                    hf = parts[4].toDouble(),
                    hfg = parts[5].toDouble(),
                    sf = parts[6].toDouble(),
                    sg = parts[7].toDouble()
                )
            } catch (_: NumberFormatException) {
                null
            }
        }
    }
}