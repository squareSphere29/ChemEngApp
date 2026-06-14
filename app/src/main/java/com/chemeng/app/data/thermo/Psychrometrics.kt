package com.chemeng.app.data.thermo

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln

object Psychrometrics {

    private const val R_DA = 287.058
    private const val RATIO = 0.621945
    private const val CP_DA = 1.006
    private const val CP_WV = 1.86
    private const val H_WG_0 = 2501.0

    private val C_L = doubleArrayOf(-5.8002206e3, 1.3914993e0, -4.8640239e-2, 4.1764768e-5, -1.4452093e-8, 6.5459673e0)
    private val C_I = doubleArrayOf(-5.6745359e3, 6.3925247e0, -9.6778430e-3, 6.2215701e-7, 2.0747825e-9, -9.4840240e-13, 4.1635019e0)

    fun saturationPressure_Pa(T_C: Double): Double {
        val T_K = T_C + 273.15
        return if (T_C >= 0) {
            val T = T_K
            val lnP = C_L[0]/T + C_L[1] + C_L[2]*T + C_L[3]*T*T + C_L[4]*T*T*T + C_L[5]*ln(T)
            exp(lnP)
        } else {
            val T = T_K
            val lnP = C_I[0]/T + C_I[1] + C_I[2]*T + C_I[3]*T*T + C_I[4]*T*T*T + C_I[5]*T*T*T*T + C_I[6]*ln(T)
            exp(lnP)
        }
    }

    fun humidityRatio(p_v_Pa: Double, p_Pa: Double): Double {
        if (p_v_Pa >= p_Pa) return Double.NaN
        return RATIO * p_v_Pa / (p_Pa - p_v_Pa)
    }

    fun vaporPressure(w: Double, p_Pa: Double): Double {
        return w * p_Pa / (RATIO + w)
    }

    fun specificVolume(T_C: Double, p_v_Pa: Double, p_Pa: Double): Double {
        return R_DA * (T_C + 273.15) / (p_Pa - p_v_Pa)
    }

    fun specificEnthalpy(T_C: Double, w: Double): Double {
        return CP_DA * T_C + w * (H_WG_0 + CP_WV * T_C)
    }

    fun dewPoint(p_v_Pa: Double): Double {
        if (p_v_Pa <= 0) return Double.NaN
        var T = 10.0
        if (p_v_Pa < saturationPressure_Pa(0.0)) T = -10.0
        for (i in 0 until 50) {
            val pSat = saturationPressure_Pa(T)
            val f = pSat - p_v_Pa
            if (abs(f) < 1.0) return T
            val T_K = T + 273.15
            val dpSat = if (T >= 0) {
                pSat * (-C_L[0]/(T_K*T_K) + C_L[2] + 2*C_L[3]*T_K + 3*C_L[4]*T_K*T_K + C_L[5]/T_K)
            } else {
                pSat * (-C_I[0]/(T_K*T_K) + C_I[2] + 2*C_I[3]*T_K + 3*C_I[4]*T_K*T_K + 4*C_I[5]*T_K*T_K*T_K + C_I[6]/T_K)
            }
            T -= f / dpSat
            if (T > 200.0) return 200.0
            if (T < -100.0) return -100.0
        }
        return T
    }

    fun calcFromRH(T_db_C: Double, rh: Double, p_Pa: Double): PsychroResult {
        val pSatDb = saturationPressure_Pa(T_db_C)
        if (pSatDb.isNaN() || pSatDb <= 0) return errorResult("Saturation pressure calculation failed")
        val p_v = rh / 100.0 * pSatDb
        val w = humidityRatio(p_v, p_Pa)
        if (w.isNaN()) return errorResult("Humidity ratio calculation failed")
        val v = specificVolume(T_db_C, p_v, p_Pa)
        val h = specificEnthalpy(T_db_C, w)
        val dpt = dewPoint(p_v)
        val wSat = humidityRatio(pSatDb, p_Pa)
        val mu = if (wSat != 0.0 && !wSat.isNaN()) w / wSat else Double.NaN
        val twb = wetBulbFromEnthalpy(h, p_Pa)
        return PsychroResult(
            dbt_C = T_db_C, w = w, rh = rh, h = h, v = v,
            dpt_C = dpt, twb_C = twb, mu = mu, p_v_kPa = p_v / 1000.0, error = null
        )
    }

    fun calcFromWBT(T_db_C: Double, T_wb_C: Double, p_Pa: Double): PsychroResult {
        val pSatWb = saturationPressure_Pa(T_wb_C)
        if (pSatWb.isNaN() || pSatWb <= 0) return errorResult("Saturation pressure at WBT failed")
        val wSatWb = humidityRatio(pSatWb, p_Pa)
        if (wSatWb.isNaN()) return errorResult("Humidity ratio at WBT failed")
        val h_wb = specificEnthalpy(T_wb_C, wSatWb)
        val w = (h_wb - CP_DA * T_db_C) / (H_WG_0 + CP_WV * T_db_C)
        if (w.isNaN() || w.isInfinite()) return errorResult("Humidity ratio calculation failed")
        val p_v = vaporPressure(w, p_Pa)
        val pSatDb = saturationPressure_Pa(T_db_C)
        val rh = if (pSatDb > 0) p_v / pSatDb * 100.0 else 0.0
        val v = specificVolume(T_db_C, p_v, p_Pa)
        val h = specificEnthalpy(T_db_C, w)
        val dpt = dewPoint(p_v)
        val wSat = humidityRatio(pSatDb, p_Pa)
        val mu = if (wSat != 0.0 && !wSat.isNaN()) w / wSat else Double.NaN
        return PsychroResult(
            dbt_C = T_db_C, w = w, rh = rh, h = h, v = v,
            dpt_C = dpt, twb_C = T_wb_C, mu = mu, p_v_kPa = p_v / 1000.0, error = null
        )
    }

    private fun wetBulbFromEnthalpy(h_target: Double, p_Pa: Double): Double {
        if (h_target.isNaN() || h_target.isInfinite()) return Double.NaN
        var lo = -20.0
        var hi = 100.0
        for (i in 0 until 60) {
            val mid = (lo + hi) / 2.0
            val pSat = saturationPressure_Pa(mid)
            val wSat = humidityRatio(pSat, p_Pa)
            if (wSat.isNaN()) return Double.NaN
            val hSat = specificEnthalpy(mid, wSat)
            if (hSat > h_target) hi = mid else lo = mid
            if (hi - lo < 1e-4) return (lo + hi) / 2.0
        }
        return (lo + hi) / 2.0
    }

    fun humidityRatioAtRH(T_C: Double, rh: Double, p_Pa: Double): Double {
        val pSat = saturationPressure_Pa(T_C)
        if (pSat.isNaN() || pSat <= 0) return Double.NaN
        val p_v = rh / 100.0 * pSat
        return humidityRatio(p_v, p_Pa)
    }

    private fun errorResult(msg: String): PsychroResult {
        return PsychroResult(error = msg)
    }
}

data class PsychroResult(
    val dbt_C: Double = 0.0,
    val w: Double = 0.0,
    val rh: Double = 0.0,
    val h: Double = 0.0,
    val v: Double = 0.0,
    val dpt_C: Double = 0.0,
    val twb_C: Double = 0.0,
    val mu: Double = 0.0,
    val p_v_kPa: Double = 0.0,
    val error: String? = null
)
