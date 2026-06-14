package com.chemeng.app.data.steam

import kotlin.math.abs
import kotlin.math.sqrt

object IAPWSIF97 {
    private const val R = 0.461526
    private const val P_STAR = 1.0
    private const val T_STAR = 540.0

    // Region 1 constants
    private const val R1_P_STAR = 16.53
    private const val R1_T_STAR = 1386.0
    private const val R1_PI_OFF = 7.1
    private const val R1_TAU_OFF = 1.222

    // Region 4 saturation coefficients (IAPWS-IF97 Revised Release 2014)
    private val n4 = doubleArrayOf(
        0.11670521452767e4, -0.72421316703206e6, -0.17073846940092e2,
        0.12020824702470e5, -0.32325550322333e7, 0.14915108613530e2,
        -0.48232657361591e4, 0.40511340542057e6, -0.23855557567849,
        0.65017534844798e3
    )

    fun saturationPressure(T_K: Double): Double {
        if (T_K < 273.15 || T_K > 647.096) return Double.NaN
        val theta = T_K + n4[8] / (T_K - n4[9])
        val A = theta * theta + n4[0] * theta + n4[1]
        val B = n4[2] * theta * theta + n4[3] * theta + n4[4]
        val C = n4[5] * theta * theta + n4[6] * theta + n4[7]
        val beta = (2.0 * C) / (-B + sqrt(B * B - 4.0 * A * C))
        val beta4 = beta * beta * beta * beta
        return beta4 * P_STAR
    }

    fun saturationTemperature(p_MPa: Double): Double {
        if (p_MPa <= 0 || p_MPa > 22.064) return Double.NaN
        val beta = sqrt(sqrt(p_MPa / P_STAR))
        val E = beta * beta + n4[2] * beta + n4[5]
        val F = n4[0] * beta * beta + n4[3] * beta + n4[6]
        val G = n4[1] * beta * beta + n4[4] * beta + n4[7]
        val D = 2.0 * G / (-F - sqrt(F * F - 4.0 * E * G))
        val T = (n4[9] + D - sqrt((n4[9] + D) * (n4[9] + D) - 4.0 * (n4[8] + n4[9] * D))) / 2.0
        return T
    }

    // ── Region 2 (superheated steam) ──

    private val Io = intArrayOf(1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 4, 4, 4, 5, 6, 6, 6, 7, 7, 7, 8, 8, 9, 10, 10, 10, 16, 16, 18, 20, 20, 20, 21, 22, 23, 24, 24, 24)
    private val Jo = intArrayOf(0, 1, 2, 3, 6, 1, 2, 4, 7, 36, 0, 1, 3, 6, 35, 1, 2, 3, 7, 3, 16, 35, 0, 11, 25, 8, 36, 13, 4, 10, 14, 29, 50, 57, 20, 35, 48, 21, 53, 39, 26, 40, 58)
    private val no = doubleArrayOf(
        -1.7731742473213e-3, -1.7834862292358e-2, -4.5996013696365e-2,
        -5.7581259083432e-2, -5.0325278727930e-2, -3.3032641670203e-5,
        -1.8948987516315e-4, -3.9392777243355e-3, -4.3797295650573e-2,
        -2.6674547914087e-5, 2.0481737692309e-8, 4.3870667284435e-7,
        -3.2277677238570e-5, -1.5033924542148e-3, -4.0668253562649e-2,
        -7.8847309559367e-10, 1.2790717852285e-8, 4.8225372718507e-7,
        2.2922076337661e-6, -1.6714766451061e-11, -2.1171472321355e-3,
        -2.3895741934104e1, -5.9059564324270e-18, -1.2621808899101e-6,
        -3.8946842435739e-2, 1.1256211360459e-11, -8.2311340897998,
        1.9809712802088e-8, 1.0406965210174e-19, -1.0234747095929e-13,
        -1.0018179379511e-9, -8.0882908646985e-11, 1.0693031879409e-1,
        -3.3662250574171e-1, 8.9185845355421e-25, 3.0629316876232e-13,
        -4.2002467698208e-6, -5.9056029685639e-26, 3.7826947613457e-6,
        -1.2768608934681e-15, 7.3087610595061e-29, 5.5414715350778e-17,
        -9.4369707241210e-7
    )

    private val jo = intArrayOf(0, 1, -5, -4, -3, -2, -1, 2, 3)
    private val no_ideal = doubleArrayOf(
        -9.6927686500217, 1.0086655968018e1, -5.6087911283020e-3,
        7.1452738081455e-2, -4.0710498223928e-1, 1.4240819171444e0,
        -4.3839511319450e0, -2.8408632460772e-1, 2.1268463753307e-2
    )

    // ── Region 1 (compressed liquid) coefficients ──
    // Form: γ(π,τ) = Σ n_i · (7.1−π)^I_i · (τ−1.222)^J_i,  π = p/16.53, τ = 1386/T
    private val R1_I = intArrayOf(
        0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 3, 3, 3, 4, 4, 4, 5, 8, 8, 21, 23, 29, 30, 31, 32
    )
    private val R1_J = intArrayOf(
        -2, -1, 0, 1, 2, 3, 4, 5, -9, -7, -1, 0, 1, 3, -3, 0, 1, 3, 17, -4, 0, 6, -5, -2, 10, -8, -11, -6, -29, -31, -38, -39, -40, -41
    )
    private val R1_n = doubleArrayOf(
        0.14632971213167, -0.84548187169114, -3.756360367204,
        3.3855169168385, -0.95791963387872, 0.15772038513228,
        -0.016616417199501, 0.00081214629983568, -0.00028319080123804,
        0.00060706301565874, 0.018990068218419, 0.032529748770505,
        0.021841717175414, 0.00005283835796993, -0.00047184321073267,
        -0.00030001780793026, 0.000047661393906987, -4.4141845330846e-06,
        -7.2694996297594e-16, 0.000031679644845054, 2.8270797985312e-06,
        8.5205128120103e-10, -0.0000022425281908, -6.5171222895601e-07,
        -1.4341729937924e-13, 4.0516996860117e-07, -1.2734301741641e-09,
        -1.7424871230634e-10, 6.8762131295531e-19, -1.4478307828521e-20,
        -2.6335781662795e-23, -1.1947622640071e-23, -1.8228094581404e-24,
        -9.3537087292458e-26
    )

    data class SteamProperties(
        val v: Double,
        val h: Double,
        val s: Double
    )

    data class SaturationProperties(
        val temperatureC: Double,
        val pressureBar: Double,
        val vf: Double,
        val vg: Double,
        val hf: Double,
        val hfg: Double,
        val sf: Double,
        val sg: Double
    ) {
        val hg: Double get() = hf + hfg
        fun toSaturatedPoint() = SaturatedPoint(temperatureC, pressureBar, vf, vg, hf, hfg, sf, sg)
    }

    /** Compute Region 1 (compressed liquid) properties.
     *  Validity: 273.15 ≤ T ≤ 623.15 K, p_sat ≤ p ≤ 100 MPa */
    fun computeRegion1(T_K: Double, p_MPa: Double): SteamProperties? {
        if (T_K < 273.15 || T_K > 623.15 || p_MPa <= 0 || p_MPa > 100) return null
        val pi = p_MPa / R1_P_STAR
        val tau = R1_T_STAR / T_K
        val pishift = pi - 7.1
        val taushift = tau - 1.222

        val g = sumPoly(pishift, taushift, R1_I, R1_J, R1_n)
        val gp = sumPolyDerivP(pishift, taushift, R1_I, R1_J, R1_n)
        val gt = sumPolyDerivT(pishift, taushift, R1_I, R1_J, R1_n)

        val v = gp * R * T_K / (R1_P_STAR * 1e3)
        val h = tau * gt * R * T_K
        val s = R * (tau * gt - g)
        return SteamProperties(v = v, h = h, s = s)
    }

    /** Compute Region 2 (superheated steam / saturated vapor) properties.
     *  Validity:
     *    273.15 ≤ T ≤ 1073.15 K, 0 < p ≤ 100 MPa
     *    1073.15 < T ≤ 2273.15 K, 0 < p ≤ 50 MPa  */
    fun computeRegion2(T_K: Double, p_MPa: Double): SteamProperties? {
        val maxP = if (T_K <= 1073.15) 100.0 else 50.0
        if (T_K < 273.15 || T_K > 2273.15 || p_MPa <= 0 || p_MPa > maxP) return null
        val pi = p_MPa / P_STAR
        val tau = T_STAR / T_K

        val go = ln(pi) + sumIdeal(tau)
        val got = sumIdealDeriv(tau)

        val gr = sumResid(pi, tau, Io, Jo, no)
        val grp = sumResidDerivP(pi, tau, Io, Jo, no)
        val grt = sumResidDerivT(pi, tau, Io, Jo, no)

        val v = (1.0 / pi + grp) * R * T_K / (P_STAR * 1e3)
        val h = tau * (got + grt) * R * T_K
        val s = R * (tau * (got + grt) - (go + gr))

        return SteamProperties(v = v, h = h, s = s)
    }

    /** Compute saturated liquid properties (vf, hf, sf) at temperature T [K].
     *  Uses Region 4 for P_sat, Region 1 for liquid properties.
     *  Validity: 273.15 ≤ T ≤ 623.15 K (Region 1 limit) */
    fun saturatedLiquid(T_K: Double): SteamProperties? {
        if (T_K < 273.15 || T_K > 623.15) return null
        val pSat = saturationPressure(T_K)
        if (pSat.isNaN()) return null
        return computeRegion1(T_K, pSat)
    }

    /** Compute saturated vapor properties (vg, hg, sg) at temperature T [K].
     *  Uses Region 4 for P_sat, Region 2 for vapor properties.
     *  Validity: 273.15 ≤ T ≤ 647.096 K (full saturation curve) */
    fun saturatedVapor(T_K: Double): SteamProperties? {
        if (T_K < 273.15 || T_K > 647.096) return null
        val pSat = saturationPressure(T_K)
        if (pSat.isNaN()) return null
        return computeRegion2(T_K, pSat)
    }

    /** Full saturation properties at given temperature T [K].
     *  Returns all 8 fields matching SaturatedPoint.
     *  For T > 623.15 K (beyond Region 1), liquid=vapor values at the critical point. */
    fun saturationAtTemperature(T_K: Double): SaturationProperties? {
        val vap = saturatedVapor(T_K) ?: return null
        val pMPa = saturationPressure(T_K)
        if (pMPa.isNaN()) return null
        val liq = saturatedLiquid(T_K)
        val isCritical = abs(T_K - 647.096) < 0.01
        return SaturationProperties(
            temperatureC = T_K - 273.15,
            pressureBar = pMPa * 10.0,
            vf = liq?.v ?: vap.v,
            vg = vap.v,
            hf = liq?.h ?: vap.h,
            hfg = if (liq != null) vap.h - liq.h else 0.0,
            sf = liq?.s ?: vap.s,
            sg = vap.s
        )
    }

    /** Full saturation properties at given pressure p [MPa]. */
    fun saturationAtPressure(p_MPa: Double): SaturationProperties? {
        val T_K = saturationTemperature(p_MPa)
        if (T_K.isNaN()) return null
        return saturationAtTemperature(T_K)
    }

    // ── B23 boundary between Regions 2 and 3 (IAPWS-IF97 §4) ──
    // π = n₁ + n₂·θ + n₃·θ²,  π = p/1 MPa,  θ = T/1 K
    // Validity: 623.15 ≤ T ≤ 863.15 K,  16.529 ≤ p ≤ 100 MPa
    private const val B23_N1 = 348.05185628912
    private const val B23_N2 = -1.1671859879975
    private const val B23_N3 = 0.0010192970039326

    /** B23 boundary pressure [MPa] at temperature T [K].
     *  Above this pressure = Region 3, below = Region 2. */
    fun pB23(T_K: Double): Double {
        if (T_K < 623.15 || T_K > 863.15) return Double.NaN
        return B23_N1 + B23_N2 * T_K + B23_N3 * T_K * T_K
    }

    /** B23 boundary temperature [K] at pressure p [MPa]. */
    fun TB23(p_MPa: Double): Double {
        if (p_MPa < 16.529 || p_MPa > 100.0) return Double.NaN
        val disc = B23_N2 * B23_N2 - 4.0 * B23_N3 * (B23_N1 - p_MPa)
        if (disc < 0) return Double.NaN
        return (-B23_N2 + sqrt(disc)) / (2.0 * B23_N3)
    }

    private fun ln(x: Double) = kotlin.math.ln(x)

    private fun powInt(base: Double, exp: Int): Double {
        if (exp == 0) return 1.0
        if (exp < 0) return 1.0 / powInt(base, -exp)
        var result = 1.0
        var b = base
        var e = exp
        while (e > 0) {
            if (e and 1 == 1) result *= b
            b *= b
            e = e shr 1
        }
        return result
    }

    private fun sumIdeal(tau: Double): Double {
        var sum = 0.0
        for (i in jo.indices) {
            sum += no_ideal[i] * powInt(tau, jo[i])
        }
        return sum
    }

    private fun sumIdealDeriv(tau: Double): Double {
        var sum = 0.0
        for (i in jo.indices) {
            val j = jo[i]
            sum += no_ideal[i] * j * powInt(tau, j - 1)
        }
        return sum
    }

    private fun sumResid(pi: Double, tau: Double, I: IntArray, J: IntArray, n: DoubleArray): Double {
        var sum = 0.0
        val t = tau - 0.5
        for (i in I.indices) {
            sum += n[i] * powInt(pi, I[i]) * powInt(t, J[i])
        }
        return sum
    }

    private fun sumResidDerivP(pi: Double, tau: Double, I: IntArray, J: IntArray, n: DoubleArray): Double {
        var sum = 0.0
        val t = tau - 0.5
        for (i in I.indices) {
            if (I[i] == 0) continue
            sum += n[i] * I[i] * powInt(pi, I[i] - 1) * powInt(t, J[i])
        }
        return sum
    }

    private fun sumResidDerivT(pi: Double, tau: Double, I: IntArray, J: IntArray, n: DoubleArray): Double {
        var sum = 0.0
        val t = tau - 0.5
        for (i in I.indices) {
            if (J[i] == 0) continue
            sum += n[i] * J[i] * powInt(pi, I[i]) * powInt(t, J[i] - 1)
        }
        return sum
    }

    // ── Region 1 polynomial evaluation (shifted π and τ) ──
    private fun sumPoly(pi: Double, tau: Double, I: IntArray, J: IntArray, n: DoubleArray): Double {
        var sum = 0.0
        for (i in I.indices) {
            sum += n[i] * powInt(pi, I[i]) * powInt(tau, J[i])
        }
        return sum
    }

    private fun sumPolyDerivP(pi: Double, tau: Double, I: IntArray, J: IntArray, n: DoubleArray): Double {
        var sum = 0.0
        for (i in I.indices) {
            if (I[i] == 0) continue
            sum += n[i] * I[i] * powInt(pi, I[i] - 1) * powInt(tau, J[i])
        }
        return sum
    }

    private fun sumPolyDerivT(pi: Double, tau: Double, I: IntArray, J: IntArray, n: DoubleArray): Double {
        var sum = 0.0
        for (i in I.indices) {
            if (J[i] == 0) continue
            sum += n[i] * J[i] * powInt(pi, I[i]) * powInt(tau, J[i] - 1)
        }
        return sum
    }
}
