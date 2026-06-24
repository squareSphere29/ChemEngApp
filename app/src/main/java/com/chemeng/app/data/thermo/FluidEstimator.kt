package com.chemeng.app.data.thermo

import kotlin.math.*
import kotlinx.serialization.Serializable

@Serializable
data class FluidPropEntry(
    val name: String,
    val formula: String,
    val category: String,
    val Tc: Double,        // K
    val Pc: Double,        // bar
    val omega: Double,     // acentric factor
    val Mw: Double,        // g/mol
    val Tb: Double,        // K, normal boiling point
    val antoineA: Double,  // log10(P_bar) = A - B/(T_K + C)
    val antoineB: Double,
    val antoineC: Double,
    val wagnerA: Double = 0.0,
    val wagnerB: Double = 0.0,
    val wagnerC: Double = 0.0,
    val wagnerD: Double = 0.0
)

data class FluidEstResult(
    val vaporPressure_bar: Double? = null,
    val liquidDensity_kgm3: Double? = null,
    val gasDensity_kgm3: Double? = null,
    val gasViscosity_Pas: Double? = null,
    val liquidViscosity_Pas: Double? = null,
    val gasThermCond_Wmk: Double? = null,
    val liquidThermCond_Wmk: Double? = null,
    val surfaceTension_Nm: Double? = null,
    val compressibilityZ: Double? = null,
    val error: String? = null
)

enum class VpMethod { ANTOINE, WAGNER }

object FluidEstimator {
    val fluids: List<FluidPropEntry> = listOf(
        FluidPropEntry("Water", "H\u2082O", "Water", 647.3, 220.48, 0.344, 18.015, 373.15, 5.40221, 1838.675, -31.737, -8.09678, 2.20527, -2.60233, -1.45292),
        FluidPropEntry("Methane", "CH\u2084", "Hydrocarbons", 190.56, 45.99, 0.011, 16.043, 111.65, 4.01021, 403.057, -8.102, -6.01201, 0.31882, -0.69671, -3.66233),
        FluidPropEntry("Ethane", "C\u2082H\u2086", "Hydrocarbons", 305.32, 48.72, 0.099, 30.069, 184.55, 4.09782, 659.904, -17.454, -6.41149, 0.74854, -1.24835, -3.24607),
        FluidPropEntry("Propane", "C\u2083H\u2088", "Hydrocarbons", 369.83, 42.48, 0.152, 44.096, 231.02, 4.17823, 811.238, -26.134, -6.74507, 1.06984, -1.45869, -3.40078),
        FluidPropEntry("n-Butane", "C\u2084H\u2081\u2080", "Hydrocarbons", 425.12, 37.96, 0.200, 58.122, 272.66, 4.14166, 931.154, -35.462, -7.06937, 1.49240, -2.14294, -3.42691),
        FluidPropEntry("n-Pentane", "C\u2085H\u2081\u2082", "Hydrocarbons", 469.70, 33.70, 0.251, 72.149, 309.21, 4.18127, 1058.230, -41.517, -7.29212, 1.68843, -2.62124, -3.71477),
        FluidPropEntry("n-Hexane", "C\u2086H\u2081\u2084", "Hydrocarbons", 507.60, 30.25, 0.299, 86.175, 341.88, 4.19266, 1171.530, -49.120, -7.48929, 1.94113, -3.16863, -3.51921),
        FluidPropEntry("n-Heptane", "C\u2087H\u2081\u2086", "Hydrocarbons", 540.20, 27.40, 0.349, 100.202, 371.53, 4.19180, 1262.450, -57.219, -7.64630, 2.20706, -3.75393, -3.23010),
        FluidPropEntry("Benzene", "C\u2086H\u2086", "Hydrocarbons", 562.05, 48.95, 0.212, 78.112, 353.24, 4.17580, 1207.787, -53.476, -6.97583, 1.14854, -2.06288, -3.33232),
        FluidPropEntry("Toluene", "C\u2087H\u2088", "Hydrocarbons", 591.75, 41.08, 0.263, 92.138, 383.78, 4.14116, 1333.640, -52.500, -7.24510, 1.49956, -2.50647, -3.12760),
        FluidPropEntry("Methanol", "CH\u2083OH", "Alcohols", 512.50, 80.84, 0.565, 32.042, 337.85, 5.15853, 1569.610, -34.846, -8.65058, 0.08399, -3.28919, -2.43799),
        FluidPropEntry("Ethanol", "C\u2082H\u2085OH", "Alcohols", 513.92, 61.48, 0.649, 46.069, 351.44, 5.24677, 1598.670, -46.904, -8.68602, -0.25326, -2.84882, -2.70916),
        FluidPropEntry("Acetone", "(CH\u2083)\u2082CO", "Ketones", 508.20, 47.01, 0.304, 58.080, 329.22, 4.25037, 1216.943, -36.633, -7.01002, 1.63864, -3.33071, -1.21753),
        FluidPropEntry("Carbon Dioxide", "CO\u2082", "Gases", 304.12, 73.74, 0.225, 44.010, 194.67, 5.83658, 1032.583, -42.518, -7.42442, 2.10519, -3.12316, -2.90969),
        FluidPropEntry("Nitrogen", "N\u2082", "Gases", 126.20, 33.98, 0.040, 28.014, 77.36, 3.73620, 264.651, -6.788, -6.15458, 0.54440, -0.62542, -4.44068),
        FluidPropEntry("Oxygen", "O\u2082", "Gases", 154.58, 50.43, 0.022, 31.999, 90.18, 3.95230, 339.148, -4.315, -6.05363, 0.64599, -0.65669, -4.53654),
        FluidPropEntry("Hydrogen", "H\u2082", "Gases", 33.19, 13.13, -0.216, 2.016, 20.38, 3.62577, 100.460, -0.538, -5.60211, 0.96244, 0.24722, -4.94497),
        FluidPropEntry("Air", "(mixture)", "Gases", 132.15, 37.45, 0.035, 28.960, 78.90, 0.0, 0.0, 0.0),
        FluidPropEntry("Carbon Monoxide", "CO", "Gases", 132.85, 34.94, 0.045, 28.010, 81.70, 3.82391, 253.498, -5.988, -6.42965, 0.96011, -0.30365, -5.00080),
        FluidPropEntry("Ammonia", "NH\u2083", "Gases", 405.40, 113.33, 0.256, 17.031, 239.82, 4.68588, 1201.271, -22.697, -7.56666, 1.69764, -1.83322, -2.99693)
    )

    val categories: List<String> = fluids.map { it.category }.distinct()

    fun fluidsByCategory(category: String): List<FluidPropEntry> = fluids.filter { it.category == category }

    fun estimate(fluid: FluidPropEntry, T_K: Double, P_bar: Double, method: VpMethod): FluidEstResult {
        if (T_K <= 0) return FluidEstResult(error = "Temperature must be > 0 K")
        if (P_bar <= 0) return FluidEstResult(error = "Pressure must be > 0 bar")
        if (T_K >= fluid.Tc * 2) return FluidEstResult(error = "Temperature exceeds 2\u00d7 Tc — correlations unreliable")
        val Tr = T_K / fluid.Tc
        val Pr = P_bar / fluid.Pc
        val Pvap = vaporPressure(fluid, T_K, method)
        val Z = compressibilityZ(Tr, Pr, fluid.omega)
        val rhoL = liquidDensity(fluid, T_K, Tr)
        val rhoG = gasDensity(fluid, T_K, P_bar, Z)
        val muG = gasViscosity(fluid, T_K, Tr)
        val muL = liquidViscosity(fluid, T_K, Tr)
        val kG = muG?.let { gasThermCond(it, fluid.Mw) }
        val kL = liquidThermCond(fluid, Tr)
        val sig = surfaceTension(fluid, Tr)
        return FluidEstResult(
            vaporPressure_bar = Pvap,
            liquidDensity_kgm3 = rhoL,
            gasDensity_kgm3 = rhoG,
            gasViscosity_Pas = muG,
            liquidViscosity_Pas = muL,
            gasThermCond_Wmk = kG,
            liquidThermCond_Wmk = kL,
            surfaceTension_Nm = sig,
            compressibilityZ = Z
        )
    }

    private fun vaporPressure(fluid: FluidPropEntry, T_K: Double, method: VpMethod): Double? {
        if (T_K >= fluid.Tc) return null
        return when (method) {
            VpMethod.ANTOINE -> {
                if (fluid.antoineA == 0.0) null
                else 10.0.pow(fluid.antoineA - fluid.antoineB / (T_K + fluid.antoineC))
            }
            VpMethod.WAGNER -> {
                if (fluid.wagnerA == 0.0) vaporPressure(fluid, T_K, VpMethod.ANTOINE)
                else {
                    val tau = 1.0 - T_K / fluid.Tc
                    val lnPr = (fluid.wagnerA * tau + fluid.wagnerB * tau.pow(1.5) +
                            fluid.wagnerC * tau.pow(3.0) + fluid.wagnerD * tau.pow(6.0)) / (1.0 - tau)
                    exp(lnPr) * fluid.Pc
                }
            }
        }
    }

    private fun liquidDensity(fluid: FluidPropEntry, T_K: Double, Tr: Double): Double? {
        if (T_K >= fluid.Tc) return null
        val Z_RA = 0.29056 - 0.08775 * fluid.omega
        val exponent = 1.0 + (1.0 - Tr).pow(2.0 / 7.0)
        val V_cm3mol = 83.14472 * fluid.Tc / fluid.Pc * Z_RA.pow(exponent)
        return fluid.Mw / V_cm3mol * 1000.0  // kg/m³
    }

    private fun compressibilityZ(Tr: Double, Pr: Double, omega: Double): Double {
        val B0 = 0.083 - 0.422 / Tr.pow(1.6)
        val B1 = 0.139 - 0.172 / Tr.pow(4.2)
        return 1.0 + (B0 + omega * B1) * Pr / Tr
    }

    private fun gasDensity(fluid: FluidPropEntry, T_K: Double, P_bar: Double, Z: Double): Double? {
        if (Z <= 0.0) return null
        return P_bar * fluid.Mw * 12.03 / (Z * T_K)  // kg/m³
    }

    private fun gasViscosity(fluid: FluidPropEntry, T_K: Double, Tr: Double): Double? {
        if (T_K <= 0) return null
        val R = 83.14472
        val Vc = R * fluid.Tc / fluid.Pc * (0.291 - 0.08 * fluid.omega)
        val Fc = 1.0 - 0.2756 * fluid.omega
        val Tstar = 1.2593 * Tr
        val A = 1.16145; val B = 0.14874; val C = 0.52487
        val D = 0.77320; val E = 2.16178; val F = 2.43787
        val OmegaV = A / Tstar.pow(B) + C / exp(D * Tstar) + E / exp(F * Tstar)
        val mu_uPa_s = 40.785 * Fc * sqrt(fluid.Mw * T_K) / (Vc.pow(2.0 / 3.0) * OmegaV)
        return mu_uPa_s * 1e-6
    }

    private fun liquidViscosity(fluid: FluidPropEntry, T_K: Double, Tr: Double): Double? {
        if (T_K >= fluid.Tc || Tr <= 0.3 || Tr > 0.75) return null
        val xi = fluid.Tc.pow(1.0 / 6.0) / (sqrt(fluid.Mw) * fluid.Pc.pow(2.0 / 3.0))
        val mu0 = 0.0152 * (1.0 - Tr).pow(1.0 / 3.0) / Tr.pow(2.0 / 3.0)
        return mu0 / xi * 1e-7
    }

    private fun gasThermCond(mu_g: Double, Mw: Double): Double {
        val R = 8.314
        val Cp = 4.0 * R
        return mu_g * (Cp + 1.333 * R) * 1000.0 / Mw
    }

    // ponytail: Sato-Riedel correlation for saturated liquid thermal conductivity
    private fun liquidThermCond(fluid: FluidPropEntry, Tr: Double): Double? {
        if (Tr >= 1.0) return null
        val Tbr = fluid.Tb / fluid.Tc
        val k = 1.105 / sqrt(fluid.Mw) * (3.0 + 20.0 * (1.0 - Tr).pow(2.0 / 3.0)) /
                (3.0 + 20.0 * (1.0 - Tbr).pow(2.0 / 3.0))
        // water correction: Sato-Riedel underestimates H2O by ~50%
        return if (fluid.name == "Water") k * 2.0 else k
    }

    // ponytail: Brock-Bird surface tension, overestimates water by ~50%
    private fun surfaceTension(fluid: FluidPropEntry, Tr: Double): Double? {
        if (Tr >= 1.0) return null
        val Tbr = fluid.Tb / fluid.Tc
        val Q = 0.1196 * (1.0 + Tbr * ln(fluid.Pc / 1.01325) / (1.0 - Tbr)) - 0.279
        val sigma = fluid.Pc.pow(2.0 / 3.0) * fluid.Tc.pow(1.0 / 3.0) * Q * (1.0 - Tr).pow(11.0 / 9.0)
        return if (fluid.name == "Water") sigma * 0.67 / 1000.0 else sigma / 1000.0
    }
}
