package com.chemeng.app.data.fluid

object FluidDefaults {
    val presets = listOf(
        FluidPreset("Water (20 °C)", 998.0, 1.002e-3, 20.0),
        FluidPreset("Water (60 °C)", 983.0, 0.467e-3, 60.0),
        FluidPreset("Air (20 °C, 1 atm)", 1.204, 1.825e-5, 20.0, isGas = true, gamma = 1.4, zFactor = 1.0),
        FluidPreset("Air (100 °C, 1 atm)", 0.946, 2.180e-5, 100.0, isGas = true, gamma = 1.4, zFactor = 1.0),
        FluidPreset("Methane (CH₄, 20 °C)", 0.717, 1.10e-5, 20.0, isGas = true, gamma = 1.31, zFactor = 0.998),
        FluidPreset("Nitrogen (N₂, 20 °C)", 1.165, 1.76e-5, 20.0, isGas = true, gamma = 1.4, zFactor = 1.0),
        FluidPreset("Oxygen (O₂, 20 °C)", 1.331, 2.07e-5, 20.0, isGas = true, gamma = 1.4, zFactor = 0.999),
        FluidPreset("Hydrogen (H₂, 20 °C)", 0.0838, 8.96e-6, 20.0, isGas = true, gamma = 1.41, zFactor = 1.0),
        FluidPreset("Carbon Dioxide (CO₂, 20 °C)", 1.842, 1.49e-5, 20.0, isGas = true, gamma = 1.29, zFactor = 0.994),
        FluidPreset("Natural Gas (20 °C)", 0.72, 1.18e-5, 20.0, isGas = true, gamma = 1.27, zFactor = 0.997),
        FluidPreset("Custom", 0.0, 0.0, 20.0, isGas = true),
        FluidPreset("SAE 30 Oil (20 °C)", 875.0, 0.29, 20.0),
        FluidPreset("Ethanol (20 °C)", 789.0, 1.2e-3, 20.0),
        FluidPreset("Custom", 0.0, 0.0, 20.0)
    )

    val liquidPresets get() = presets.filter { !it.isGas }
    val gasPresets get() = presets.filter { it.isGas }
}
