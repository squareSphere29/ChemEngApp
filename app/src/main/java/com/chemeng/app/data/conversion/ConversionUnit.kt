package com.chemeng.app.data.conversion

import kotlinx.serialization.Serializable

@Serializable
data class ConversionUnit(
    val name: String,
    val symbol: String,
    val factorToBase: Double,
    val offset: Double = 0.0,
    val isSi: Boolean = false
)
