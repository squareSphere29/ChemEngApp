package com.chemeng.app.data.flow

import kotlin.math.pow
import kotlin.math.sqrt

object ValveFormulas {
    fun cvLiquid(qGpm: Double, sg: Double, deltaPPsi: Double): Double {
        if (deltaPPsi <= 0) return 0.0
        return qGpm * sqrt(sg / deltaPPsi)
    }

    fun cvGas(qScfh: Double, sg: Double, tDegR: Double, deltaPPsi: Double, p2Psi: Double): Double {
        if (deltaPPsi <= 0 || p2Psi <= 0) return 0.0
        return qScfh * sqrt(sg * tDegR / (deltaPPsi * p2Psi)) / 1360.0
    }

    fun cvSteam(wLbH: Double, deltaPPsi: Double, p2Psi: Double): Double {
        if (deltaPPsi <= 0 || p2Psi <= 0) return 0.0
        return wLbH / (2.1 * sqrt(deltaPPsi * p2Psi))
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
