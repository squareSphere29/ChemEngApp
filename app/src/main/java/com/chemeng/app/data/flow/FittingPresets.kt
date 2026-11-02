package com.chemeng.app.data.flow

data class FittingPreset(
    val name: String,
    val baseK: Double
)

object FittingPresets {
    val fittings = listOf(
        FittingPreset("90° Elbow (Std, threaded)", 1.5),
        FittingPreset("90° Elbow (Std, fl/weld)", 0.75),
        FittingPreset("90° Elbow (Long radius)", 0.45),
        FittingPreset("45° Elbow (threaded)", 0.5),
        FittingPreset("45° Elbow (fl/weld)", 0.35),
        FittingPreset("180° Return Bend", 1.5),
        FittingPreset("Tee (Run, threaded)", 1.0),
        FittingPreset("Tee (Run, fl/weld)", 0.4),
        FittingPreset("Tee (Branch, threaded)", 1.5),
        FittingPreset("Tee (Branch, fl/weld)", 1.0),
        FittingPreset("Pipe Entrance (sharp)", 0.5),
        FittingPreset("Pipe Entrance (rounded)", 0.05),
        FittingPreset("Pipe Exit", 1.0),
        FittingPreset("Sudden contraction (d/D=0.5)", 0.3),
        FittingPreset("Sudden contraction (d/D=0.8)", 0.15),
        FittingPreset("Sudden expansion (d/D=0.5)", 0.55),
        FittingPreset("Sudden expansion (d/D=0.8)", 0.15)
    )
}
