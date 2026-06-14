package com.chemeng.app.data.flow

data class FittingPreset(
    val name: String,
    val baseK: Double,
    val isSizeDependent: Boolean = false,
    val k2inch: Double = baseK,
    val k4inch: Double = baseK,
    val k6inch: Double = baseK
) {
    fun kForSize(nominalInch: Double): Double = when {
        !isSizeDependent || nominalInch <= 2.0 -> k2inch
        nominalInch <= 4.0 -> k4inch
        else -> k6inch
    }
}

object FittingPresets {
    val fittings = listOf(
        FittingPreset("90° Elbow (Std, threaded)", 1.5, true, 1.5, 1.2, 1.0),
        FittingPreset("90° Elbow (Std, fl/weld)", 0.75, true, 0.75, 0.45, 0.35),
        FittingPreset("90° Elbow (Long radius)", 0.45, true, 0.45, 0.35, 0.30),
        FittingPreset("45° Elbow (threaded)", 0.5, true, 0.5, 0.4, 0.35),
        FittingPreset("45° Elbow (fl/weld)", 0.35, true, 0.35, 0.30, 0.25),
        FittingPreset("180° Return Bend", 1.5, true, 1.5, 1.2, 1.0),
        FittingPreset("Tee (Run, threaded)", 1.0, true, 1.0, 0.8, 0.7),
        FittingPreset("Tee (Run, fl/weld)", 0.4, true, 0.4, 0.35, 0.30),
        FittingPreset("Tee (Branch, threaded)", 1.5, true, 1.5, 1.2, 1.0),
        FittingPreset("Tee (Branch, fl/weld)", 1.0, true, 1.0, 0.8, 0.65),
        FittingPreset("Gate Valve (full open)", 0.15),
        FittingPreset("Gate Valve (¾ open)", 1.0),
        FittingPreset("Gate Valve (½ open)", 5.0),
        FittingPreset("Globe Valve (full open)", 10.0),
        FittingPreset("Globe Valve (½ open)", 20.0),
        FittingPreset("Angle Valve (full open)", 5.0),
        FittingPreset("Ball Valve (full open)", 0.05),
        FittingPreset("Butterfly Valve (full open)", 0.3, true, 0.3, 0.5, 0.7),
        FittingPreset("Butterfly Valve (60° open)", 3.0, true, 3.0, 4.0, 5.0),
        FittingPreset("Plug Valve (full open)", 0.3),
        FittingPreset("Diaphragm Valve (full open)", 2.0),
        FittingPreset("Swing Check Valve", 2.0, true, 2.0, 2.5, 2.8),
        FittingPreset("Tilted Disc Check Valve", 0.6),
        FittingPreset("Wafer Check Valve", 1.0),
        FittingPreset("Foot Valve (poppet)", 3.0),
        FittingPreset("Foot Valve (hinged)", 2.0),
        FittingPreset("Y-Strainer (full)", 2.0),
        FittingPreset("Pipe Entrance (sharp)", 0.5),
        FittingPreset("Pipe Entrance (rounded)", 0.05),
        FittingPreset("Pipe Exit", 1.0),
        FittingPreset("Sudden contraction (d/D=0.5)", 0.3),
        FittingPreset("Sudden contraction (d/D=0.8)", 0.15),
        FittingPreset("Sudden expansion (d/D=0.5)", 0.55),
        FittingPreset("Sudden expansion (d/D=0.8)", 0.15)
    )
}
