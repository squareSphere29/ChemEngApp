package com.chemeng.app.data.flow

import kotlin.math.pow
import kotlin.math.sqrt

object ValveFormulas {
    fun cvLiquid(qGpm: Double, sg: Double, deltaPPsi: Double): Double {
        if (deltaPPsi <= 0) return 0.0
        return qGpm * sqrt(sg / deltaPPsi)
    }

    fun deltaPfromK(k: Double, rho: Double, v: Double): Double {
        return k * rho * v * v / 2.0
    }

    fun cvToK(cv: Double, dMm: Double): Double {
        if (cv <= 0 || dMm <= 0) return 0.0
        val dInch = dMm / 25.4
        return 894.0 * dInch.pow(4) / (cv * cv)
    }

    fun kToCv(k: Double, dMm: Double): Double {
        if (k <= 0 || dMm <= 0) return 0.0
        val dInch = dMm / 25.4
        return 29.9 * dInch * dInch / sqrt(k)
    }

    fun reynoldsNumber(rho: Double, v: Double, dM: Double, mu: Double): Double {
        if (mu <= 0 || dM <= 0) return 0.0
        return rho * v * dM / mu
    }

    fun flowRegime(re: Double): String {
        return when {
            re <= 0 -> ""
            re < 2100 -> "LAMINAR"
            re < 4000 -> "TRANSITIONAL"
            else -> "TURBULENT"
        }
    }

    fun gasWarning(deltaPBar: Double, p1Bar: Double): String? {
        if (p1Bar <= 0) return null
        val ratio = deltaPBar / p1Bar
        return when {
            ratio > 0.5 -> "Large \u0394P/P\u2081 = ${"%.2f".format(ratio)} \u2014 compressibility significant"
            ratio > 0.1 -> "\u0394P/P\u2081 = ${"%.2f".format(ratio)} > 0.1 \u2014 density correction advised"
            else -> null
        }
    }
}

object PumpFormulas {
    fun hydraulicPower(rho: Double, g: Double, qM3s: Double, hM: Double): Double {
        return rho * g * qM3s * hM / 1000.0
    }

    fun shaftPower(pHyd: Double, eta: Double): Double {
        if (eta <= 0) return 0.0
        return pHyd / eta
    }

    fun npsha(pAtmPa: Double, pVapPa: Double, rho: Double, g: Double, z: Double, hf: Double): Double {
        return (pAtmPa - pVapPa) / (rho * g) + z - hf
    }
}

object CompressorFormulas {
    fun dischargeTemperature(t1K: Double, pr: Double, gamma: Double): Double {
        if (gamma <= 0) return 0.0
        return t1K * pr.pow((gamma - 1.0) / gamma)
    }

    fun isentropicPower(z: Double, p1Pa: Double, q1M3s: Double, gamma: Double, eta: Double, pr: Double): Double {
        if (eta <= 0 || gamma <= 1.0 || pr <= 0) return 0.0
        val exponent = (gamma - 1.0) / gamma
        return z * p1Pa * q1M3s * gamma / (eta * (gamma - 1.0)) * (pr.pow(exponent) - 1.0)
    }
}

object RestrictionFormulas {
    fun orificeCd(beta: Double, Dmm: Double): Double {
        if (beta <= 0 || beta >= 1 || Dmm <= 0) return 0.0
        return 0.5959 + 0.0312 * beta.pow(2.1) - 0.184 * beta.pow(8.0) + 91.71 * beta.pow(2.5) / Dmm.pow(1.5)
    }

    fun massFlow(Cd: Double, A2: Double, beta: Double, deltaP: Double, rho: Double): Double {
        if (beta >= 1 || A2 <= 0) return 0.0
        return Cd * A2 / sqrt(1.0 - beta.pow(4)) * sqrt(2.0 * deltaP / rho)
    }
}
