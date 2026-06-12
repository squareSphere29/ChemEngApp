package com.chemeng.app.data.conversion

import kotlinx.serialization.Serializable

@Serializable
data class UnitCategory(
    val name: String,
    val baseUnit: String,
    val units: List<ConversionUnit>
)
