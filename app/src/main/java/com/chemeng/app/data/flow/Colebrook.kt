package com.chemeng.app.data.flow

import kotlin.math.log10
import kotlin.math.sqrt

object Colebrook {

    fun frictionFactor(Re: Double, roughnessMm: Double, diameterMm: Double): Double {
        if (Re <= 0 || diameterMm <= 0) return 0.0
        val rr = roughnessMm / diameterMm
        return when {
            Re < 2100 -> 64.0 / Re
            Re < 4000 -> {
                val fLam = 64.0 / Re
                val fTurb = colebrookIter(Re, rr)
                fLam + (Re - 2100) / 1900.0 * (fTurb - fLam)
            }
            else -> colebrookIter(Re, rr)
        }
    }

    private fun colebrookIter(Re: Double, rr: Double): Double {
        var f = 0.02
        repeat(100) {
            val sqrtF = 1.0 / sqrt(f)
            val lhs = -2.0 * log10(rr / 3.7 + 2.51 / (Re * sqrtF))
            val fNew = 1.0 / (lhs * lhs)
            if (kotlin.math.abs(fNew - f) < 1e-8) return fNew
            f = fNew
        }
        return f
    }
}
