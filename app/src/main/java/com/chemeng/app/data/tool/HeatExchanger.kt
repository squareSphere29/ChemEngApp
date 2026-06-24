package com.chemeng.app.data.tool

import kotlin.math.abs
import kotlin.math.ln

enum class HexFlowType(val label: String, val fDefault: Double) {
    COUNTERFLOW("Counterflow (F=1.0)", 1.0),
    ONE_TWO("1 Shell-2 Tube (F=0.9)", 0.9),
    TWO_FOUR("2 Shell-4 Tube (F=0.95)", 0.95),
    PARALLEL("Parallel Flow (F=0.7)", 0.7)
}

data class SideData(
    val m: String = "",
    val cp: String = "",
    val T_in: String = "",
    val T_out: String = ""
) {
    val parsedM: Double? get() = m.toDoubleOrNull()
    val parsedCp: Double? get() = cp.toDoubleOrNull()
    val parsedT_in: Double? get() = T_in.toDoubleOrNull()
    val parsedT_out: Double? get() = T_out.toDoubleOrNull()
    val isComplete: Boolean get() = parsedM != null && parsedCp != null && parsedT_in != null && parsedT_out != null

    fun toggle(toImp: Boolean): SideData = if (toImp) SideData(
        m = conv(m, 2.20462),
        cp = conv(cp, 0.238846),
        T_in = convT(T_in, 1.8, 32.0),
        T_out = convT(T_out, 1.8, 32.0)
    ) else SideData(
        m = conv(m, 1.0 / 2.20462),
        cp = conv(cp, 1.0 / 0.238846),
        T_in = convT(T_in, 1.0 / 1.8, -32.0 / 1.8),
        T_out = convT(T_out, 1.0 / 1.8, -32.0 / 1.8)
    )
}

data class HexState(
    val hot: SideData = SideData(),
    val cold: SideData = SideData(),
    val hexType: HexFlowType = HexFlowType.COUNTERFLOW,
    val U: String = "",
    val Q: String = "",
    val F: String = "",
    val useImperial: Boolean = false
) {
    fun parsed(): ParsedHexInputs = ParsedHexInputs(
        m_h = hot.parsedM, cp_h = hot.parsedCp,
        T_hi = hot.parsedT_in, T_ho = hot.parsedT_out,
        m_c = cold.parsedM, cp_c = cold.parsedCp,
        T_ci = cold.parsedT_in, T_co = cold.parsedT_out,
        U = U.toDoubleOrNull(),
        Q = Q.toDoubleOrNull(),
        F = F.toDoubleOrNull(),
        hexType = hexType
    )

    fun toggled(): HexState {
        val imp = !useImperial
        return copy(
            useImperial = imp,
            hot = hot.toggle(imp),
            cold = cold.toggle(imp),
            U = conv(U, if (imp) 0.17611 else 1.0 / 0.17611),
            Q = conv(Q, if (imp) 3412.14 else 1.0 / 3412.14)
        )
    }
}

data class ParsedHexInputs(
    val m_h: Double?, val cp_h: Double?, val T_hi: Double?, val T_ho: Double?,
    val m_c: Double?, val cp_c: Double?, val T_ci: Double?, val T_co: Double?,
    val U: Double?, val Q: Double?, val F: Double?, val hexType: HexFlowType
) {
    fun toSI(): ParsedHexInputs = ParsedHexInputs(
        m_h = m_h?.div(2.20462), cp_h = cp_h?.div(0.238846),
        T_hi = convTempSI(T_hi), T_ho = convTempSI(T_ho),
        m_c = m_c?.div(2.20462), cp_c = cp_c?.div(0.238846),
        T_ci = convTempSI(T_ci), T_co = convTempSI(T_co),
        U = U?.div(0.17611),
        Q = Q?.div(3412.14),
        F = F,
        hexType = hexType
    )
}

private fun convTempSI(v: Double?): Double? {
    if (v == null) return null
    return (v - 32.0) / 1.8
}

data class HexResult(
    val Q_kW: Double? = null,
    val LMTD: Double? = null,
    val F: Double? = null,
    val A_m2: Double? = null,
    val hotDeltaT: Double? = null,
    val coldDeltaT: Double? = null,
    val warning: String? = null,
    val error: String? = null,
    val hint: String? = null
) {
    fun hasAny(): Boolean = Q_kW != null || LMTD != null || F != null || A_m2 != null ||
        hotDeltaT != null || coldDeltaT != null
}

data class UPreset(val hotDesc: String, val coldDesc: String, val uMin: Double, val uMax: Double) {
    val uMid: Double get() = (uMin + uMax) / 2.0
    val label: String get() = "$hotDesc / $coldDesc ($uMin\u2013$uMax)"
}

val U_PRESETS: List<UPreset> = listOf(
    UPreset("Water", "Water", 800.0, 1500.0),
    UPreset("Steam", "Water", 1500.0, 4000.0),
    UPreset("Organic solvents", "Water", 250.0, 750.0),
    UPreset("Light oils", "Water", 350.0, 900.0),
    UPreset("Heavy oils", "Water", 60.0, 300.0),
    UPreset("Gases", "Water", 20.0, 300.0),
    UPreset("Water", "Brine", 600.0, 1200.0),
    UPreset("Steam", "Light oils", 300.0, 900.0),
    UPreset("Steam", "Heavy oils", 60.0, 450.0),
    UPreset("Steam", "Gases", 30.0, 300.0),
    UPreset("Water", "Air", 300.0, 450.0),
    UPreset("Gases", "Gases", 10.0, 50.0)
)

private fun conv(v: String, factor: Double): String {
    val d = v.toDoubleOrNull() ?: return v
    return (d * factor).toString()
}

private fun convT(v: String, factor: Double, offset: Double): String {
    val d = v.toDoubleOrNull() ?: return v
    return (d * factor + offset).toString()
}

object HeatExchangerSolver {
    fun solve(input: ParsedHexInputs): HexResult {
        var warning: String? = null
        var Q: Double? = input.Q
        var LMTD: Double? = null
        var F = 1.0
        var A: Double? = null
        var hotDeltaT: Double? = null
        var coldDeltaT: Double? = null

        val hotComplete = input.m_h != null && input.cp_h != null &&
            input.T_hi != null && input.T_ho != null
        val coldComplete = input.m_c != null && input.cp_c != null &&
            input.T_ci != null && input.T_co != null

        if (hotComplete) {
            hotDeltaT = input.T_hi!! - input.T_ho!!
            Q = input.m_h!! * input.cp_h!! * hotDeltaT!!
        } else if (coldComplete) {
            coldDeltaT = input.T_co!! - input.T_ci!!
            Q = input.m_c!! * input.cp_c!! * coldDeltaT!!
        }

        when (input.hexType) {
            HexFlowType.COUNTERFLOW -> F = 1.0
            else -> F = input.F ?: input.hexType.fDefault
        }

        if (input.T_hi != null && input.T_ho != null &&
            input.T_ci != null && input.T_co != null
        ) {
            val dT1 = input.T_hi - input.T_co
            val dT2 = input.T_ho - input.T_ci

            if (input.hexType == HexFlowType.PARALLEL) {
                if (input.T_ho < input.T_co)
                    warning = "Parallel flow: hot outlet (%.1f) below cold outlet (%.1f) \u2014 thermodynamically impossible".format(input.T_ho, input.T_co)
            } else {
                if (input.T_ho < input.T_ci)
                    warning = "Temperature cross: hot outlet (%.1f) below cold inlet (%.1f)".format(input.T_ho, input.T_ci)
            }

            if (dT1 <= 0.0 || dT2 <= 0.0) {
                if (warning == null)
                    warning = "\u0394T\u2081=%.1f, \u0394T\u2082=%.1f \u2014 LMTD requires positive temperature differences".format(dT1, dT2)
            } else {
                LMTD = if (abs(dT1 - dT2) < 1e-10) dT1
                       else (dT1 - dT2) / ln(dT1 / dT2)
            }
        }

        val usedF = if (input.hexType == HexFlowType.COUNTERFLOW) 1.0 else F
        if (Q != null && input.U != null && LMTD != null) {
            if (LMTD > 0.0) {
                A = Q!! * 1000.0 / (input.U!! * usedF * LMTD!!)
            }
        }

        val hint = buildHint(input, Q, LMTD, input.U)

        return HexResult(
            Q_kW = Q,
            LMTD = LMTD,
            F = if (input.hexType == HexFlowType.COUNTERFLOW) null else usedF,
            A_m2 = A,
            hotDeltaT = hotDeltaT,
            coldDeltaT = coldDeltaT,
            warning = warning,
            error = null,
            hint = hint
        )
    }

    private val cpMap: List<Pair<String, Double>> = listOf(
        "Water" to 4.18, "Steam" to 2.0, "Light oils" to 2.2,
        "Heavy oils" to 1.7, "Organic solvents" to 2.0,
        "Gases" to 1.0, "Air" to 1.0, "Brine" to 3.3
    )

    fun suggestU(cp_h: Double?, cp_c: Double?): UPreset? {
        if (cp_h == null || cp_c == null) return null
        val hotTag = cpMap.minByOrNull { abs(it.second - cp_h) }?.first ?: return null
        val coldTag = cpMap.minByOrNull { abs(it.second - cp_c) }?.first ?: return null
        return U_PRESETS.minByOrNull {
            val hMatch = if (it.hotDesc.contains(hotTag, ignoreCase = true)) 0 else 2
            val cMatch = if (it.coldDesc.contains(coldTag, ignoreCase = true)) 0 else 2
            hMatch + cMatch
        }
    }

    private fun buildHint(
        input: ParsedHexInputs, Q: Double?, LMTD: Double?, U: Double?
    ): String? {
        if (Q == null) {
            val anyData = input.m_h != null || input.cp_h != null || input.T_hi != null || input.T_ho != null ||
                input.m_c != null || input.cp_c != null || input.T_ci != null || input.T_co != null
            return if (anyData) "Complete the hot or cold side (m, cp, T_in, T_out)"
                   else "Enter Q or complete the hot or cold side (m, cp, T_in, T_out)"
        }
        if (LMTD == null) return "Enter T_in and T_out for both sides to compute LMTD"
        if (U == null) return "Enter the overall HTC (U) or select from typical values"
        return null
    }
}
