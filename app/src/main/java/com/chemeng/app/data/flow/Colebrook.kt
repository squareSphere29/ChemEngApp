package com.chemeng.app.data.flow

import kotlin.math.log10
import kotlin.math.sqrt
import kotlin.math.pow

object Colebrook {

    fun frictionFactor(Re: Double, roughnessMm: Double, diameterMm: Double, useExplicit: Boolean = false): Double {
        if (Re <= 0 || diameterMm <= 0) return 0.0
        val rr = roughnessMm / diameterMm
        return when {
            Re < 2100 -> 64.0 / Re
            Re < 4000 -> {
                val fLam = 64.0 / Re
                val fTurb = if (useExplicit) serghide(Re, rr) else colebrookIter(Re, rr)
                fLam + (Re - 2100) / 1900.0 * (fTurb - fLam)
            }
            else -> if (useExplicit) serghide(Re, rr) else colebrookIter(Re, rr)
        }
    }

    private fun colebrookIter(Re: Double, rr: Double, maxIter: Int = 100, tol: Double = 1e-8): Double {
        var f = 0.02
        repeat(maxIter) {
            val sqrtF = 1.0 / sqrt(f)
            val lhs = -2.0 * log10(rr / 3.7 + 2.51 / (Re * sqrtF))
            val fNew = 1.0 / (lhs * lhs)
            if (kotlin.math.abs(fNew - f) < tol) return fNew
            f = fNew
        }
        return f
    }

    private fun serghide(Re: Double, rr: Double): Double {
        val a = -2.0 * log10(rr / 3.7 + 12.0 / Re)
        val b = -2.0 * log10(rr / 3.7 + 2.51 * a / Re)
        val c = -2.0 * log10(rr / 3.7 + 2.51 * b / Re)
        return 1.0 / (a - (b - a).pow(2) / (c - 2.0 * b + a)).pow(2)
    }
}
