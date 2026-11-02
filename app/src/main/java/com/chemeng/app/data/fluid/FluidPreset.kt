package com.chemeng.app.data.fluid

import kotlinx.serialization.Serializable

@Serializable
data class FluidPreset(
    val name: String,
    val density: Double,
    val viscosity: Double,
    val temperatureC: Double,
    val isGas: Boolean = false,
    val gamma: Double? = null,
    val zFactor: Double? = null
)
