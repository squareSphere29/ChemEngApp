package com.chemeng.app.data.steam

object IAPWSIF97 {
    private const val R = 0.461526
    private const val P_STAR = 1.0
    private const val T_STAR = 540.0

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

    data class SteamProperties(
        val v: Double,
        val h: Double,
        val s: Double
    )

    fun computeRegion2(T_K: Double, p_MPa: Double): SteamProperties? {
        if (T_K <= 0 || p_MPa <= 0) return null
        val pi = p_MPa / P_STAR
        val tau = T_STAR / T_K

        val go = ln(pi) + sumIdeal(tau)
        val got = sumIdealDeriv(tau)
        val gott = sumIdealDeriv2(tau)

        val gr = sumResid(pi, tau, Io, Jo, no)
        val grp = sumResidDerivP(pi, tau, Io, Jo, no)
        val grt = sumResidDerivT(pi, tau, Io, Jo, no)
        val grpt = sumResidDerivPT(pi, tau, Io, Jo, no)

        val v = pi * (1.0 / pi + grp) * R * T_K / (p_MPa * 1e6) * 1000.0
        val h = tau * (got + grt) * R * T_K
        val s = R * (tau * (got + grt) - (go + gr))

        return SteamProperties(v = v, h = h, s = s)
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

    private fun sumIdealDeriv2(tau: Double): Double {
        var sum = 0.0
        for (i in jo.indices) {
            val j = jo[i]
            sum += no_ideal[i] * j * (j - 1) * powInt(tau, j - 2)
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

    private fun sumResidDerivPT(pi: Double, tau: Double, I: IntArray, J: IntArray, n: DoubleArray): Double {
        var sum = 0.0
        val t = tau - 0.5
        for (i in I.indices) {
            if (I[i] == 0 || J[i] == 0) continue
            sum += n[i] * I[i] * J[i] * powInt(pi, I[i] - 1) * powInt(t, J[i] - 1)
        }
        return sum
    }
}
