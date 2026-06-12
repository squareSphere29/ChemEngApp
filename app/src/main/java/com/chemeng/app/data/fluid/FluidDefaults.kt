package com.chemeng.app.data.fluid

object FluidDefaults {
    val presets = listOf(
        FluidPreset("Water (20 °C)", 998.0, 1.002e-3, 20.0),
        FluidPreset("Water (60 °C)", 983.0, 0.467e-3, 60.0),
        FluidPreset("Air (20 °C, 1 atm)", 1.204, 1.825e-5, 20.0),
        FluidPreset("Air (100 °C, 1 atm)", 0.946, 2.180e-5, 100.0),
        FluidPreset("SAE 30 Oil (20 °C)", 875.0, 0.29, 20.0),
        FluidPreset("Ethanol (20 °C)", 789.0, 1.2e-3, 20.0),
        FluidPreset("Custom", 0.0, 0.0, 20.0)
    )
}
