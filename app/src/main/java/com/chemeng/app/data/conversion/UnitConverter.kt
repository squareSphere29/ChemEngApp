package com.chemeng.app.data.conversion

object UnitConverter {

    fun convert(value: Double, from: ConversionUnit, to: ConversionUnit): Double {
        val inBase = (value + from.offset) * from.factorToBase
        return (inBase / to.factorToBase) - to.offset
    }

    fun formatResult(value: Double, precision: Int): String {
        return "%.${precision}f".format(value)
    }
}
