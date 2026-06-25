package com.chemeng.app.data.conversion

object UnitConverter {

    fun convert(value: Double, from: ConversionUnit, to: ConversionUnit): Double {
        if (to.factorToBase == 0.0) return 0.0
        val inBase = (value + from.offset) * from.factorToBase
        return (inBase / to.factorToBase) - to.offset
    }
}
