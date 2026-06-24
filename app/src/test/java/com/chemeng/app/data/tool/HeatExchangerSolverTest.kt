package com.chemeng.app.data.tool

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.ln

class HeatExchangerSolverTest {

    @Test
    fun hotSideGivesQ() {
        val inputs = ParsedHexInputs(
            m_h = 10.0, cp_h = 4.2, T_hi = 80.0, T_ho = 60.0,
            m_c = null, cp_c = null, T_ci = null, T_co = null,
            U = null, Q = null, F = null, hexType = HexFlowType.COUNTERFLOW
        )
        val result = HeatExchangerSolver.solve(inputs)
        assertNotNull(result.Q_kW)
        assertEquals(840.0, result.Q_kW!!, 1e-10)
        assertEquals(20.0, result.hotDeltaT!!, 1e-10)
    }

    @Test
    fun coldSideGivesQ() {
        val inputs = ParsedHexInputs(
            m_h = null, cp_h = null, T_hi = null, T_ho = null,
            m_c = 10.0, cp_c = 4.2, T_ci = 20.0, T_co = 40.0,
            U = null, Q = null, F = null, hexType = HexFlowType.COUNTERFLOW
        )
        val result = HeatExchangerSolver.solve(inputs)
        assertNotNull(result.Q_kW)
        assertEquals(840.0, result.Q_kW!!, 1e-10)
        assertEquals(20.0, result.coldDeltaT!!, 1e-10)
    }

    @Test
    fun bothSidesMatch() {
        val inputs = ParsedHexInputs(
            m_h = 10.0, cp_h = 4.2, T_hi = 80.0, T_ho = 60.0,
            m_c = 10.0, cp_c = 4.2, T_ci = 20.0, T_co = 40.0,
            U = null, Q = null, F = null, hexType = HexFlowType.COUNTERFLOW
        )
        val result = HeatExchangerSolver.solve(inputs)
        assertEquals(840.0, result.Q_kW!!, 1e-10)
        assertNull(result.error)
    }

    @Test
    fun bothSidesNoError() {
        val inputs = ParsedHexInputs(
            m_h = 10.0, cp_h = 4.2, T_hi = 80.0, T_ho = 60.0,
            m_c = 10.0, cp_c = 4.2, T_ci = 20.0, T_co = 35.0,
            U = null, Q = null, F = null, hexType = HexFlowType.COUNTERFLOW
        )
        val result = HeatExchangerSolver.solve(inputs)
        assertEquals(840.0, result.Q_kW!!, 1e-10)
        assertNull(result.error)
    }

    @Test
    fun userQusedWhenNoSideComplete() {
        val inputs = ParsedHexInputs(
            m_h = null, cp_h = null, T_hi = null, T_ho = null,
            m_c = null, cp_c = null, T_ci = null, T_co = null,
            U = null, Q = 500.0, F = null, hexType = HexFlowType.COUNTERFLOW
        )
        val result = HeatExchangerSolver.solve(inputs)
        assertEquals(500.0, result.Q_kW!!, 1e-10)
    }

    @Test
    fun counterflowLMTD() {
        val inputs = ParsedHexInputs(
            m_h = 10.0, cp_h = 4.2, T_hi = 80.0, T_ho = 40.0,
            m_c = 10.0, cp_c = 4.2, T_ci = 20.0, T_co = 60.0,
            U = null, Q = null, F = null, hexType = HexFlowType.COUNTERFLOW
        )
        val result = HeatExchangerSolver.solve(inputs)
        assertEquals(1680.0, result.Q_kW!!, 1e-10)
        assertEquals(20.0, result.LMTD!!, 1e-10)
    }

    @Test
    fun parallelFlowWarning() {
        val inputs = ParsedHexInputs(
            m_h = 10.0, cp_h = 4.2, T_hi = 80.0, T_ho = 40.0,
            m_c = 10.0, cp_c = 4.2, T_ci = 20.0, T_co = 50.0,
            U = null, Q = null, F = null, hexType = HexFlowType.PARALLEL
        )
        val result = HeatExchangerSolver.solve(inputs)
        assertEquals(1680.0, result.Q_kW!!, 1e-10)
        assertNotNull(result.LMTD)
        assertTrue(result.warning!!.contains("below"))
    }

    @Test
    fun parallelTemperatureCross() {
        val inputs = ParsedHexInputs(
            m_h = 10.0, cp_h = 4.2, T_hi = 80.0, T_ho = 30.0,
            m_c = 10.0, cp_c = 4.2, T_ci = 20.0, T_co = 40.0,
            U = null, Q = null, F = null, hexType = HexFlowType.PARALLEL
        )
        val result = HeatExchangerSolver.solve(inputs)
        assertEquals(2100.0, result.Q_kW!!, 1e-10)
        assertTrue(result.warning!!.contains("below"))
    }

    @Test
    fun counterflowTemperatureCross() {
        val inputs = ParsedHexInputs(
            m_h = 10.0, cp_h = 4.2, T_hi = 80.0, T_ho = 15.0,
            m_c = 10.0, cp_c = 4.2, T_ci = 20.0, T_co = 60.0,
            U = null, Q = null, F = null, hexType = HexFlowType.COUNTERFLOW
        )
        val result = HeatExchangerSolver.solve(inputs)
        assertEquals(2730.0, result.Q_kW!!, 1e-10)
        assertTrue(result.warning!!.contains("below"))
    }

    @Test
    fun areaComputed() {
        val inputs = ParsedHexInputs(
            m_h = 10.0, cp_h = 4.2, T_hi = 80.0, T_ho = 60.0,
            m_c = 10.0, cp_c = 4.2, T_ci = 40.0, T_co = 60.0,
            U = 500.0, Q = null, F = null, hexType = HexFlowType.COUNTERFLOW
        )
        val result = HeatExchangerSolver.solve(inputs)
        assertEquals(840.0, result.Q_kW!!, 1e-10)
        assertEquals(20.0, result.LMTD!!, 1e-10)
        assertNull(result.F)
        assertEquals(84.0, result.A_m2!!, 1e-10)
    }

    @Test
    fun areaWithFfactor() {
        val dT1 = 100.0 - 50.0
        val dT2 = 60.0 - 30.0
        val expectedLMTD = (dT1 - dT2) / ln(dT1 / dT2)
        val expectedF = 0.9
        val expectedA = 1680.0 * 1000.0 / (500.0 * expectedF * expectedLMTD)

        val inputs = ParsedHexInputs(
            m_h = 10.0, cp_h = 4.2, T_hi = 100.0, T_ho = 60.0,
            m_c = 10.0, cp_c = 4.2, T_ci = 30.0, T_co = 50.0,
            U = 500.0, Q = null, F = null, hexType = HexFlowType.ONE_TWO
        )
        val result = HeatExchangerSolver.solve(inputs)
        assertEquals(1680.0, result.Q_kW!!, 1e-10)
        assertEquals(expectedLMTD, result.LMTD!!, 1e-10)
        assertEquals(expectedF, result.F!!, 1e-10)
        assertEquals(expectedA, result.A_m2!!, 1e-6)
    }

    @Test
    fun hintWhenNoQ() {
        val inputs = ParsedHexInputs(
            m_h = null, cp_h = null, T_hi = null, T_ho = null,
            m_c = null, cp_c = null, T_ci = null, T_co = null,
            U = null, Q = null, F = null, hexType = HexFlowType.COUNTERFLOW
        )
        val result = HeatExchangerSolver.solve(inputs)
        assertNull(result.Q_kW)
        assertNotNull(result.hint)
        assertTrue(result.hint!!.contains("Enter Q", ignoreCase = true))
    }

    @Test
    fun hintWhenNoTemps() {
        val inputs = ParsedHexInputs(
            m_h = 10.0, cp_h = 4.2, T_hi = 80.0, T_ho = 60.0,
            m_c = null, cp_c = null, T_ci = null, T_co = null,
            U = null, Q = null, F = null, hexType = HexFlowType.COUNTERFLOW
        )
        val result = HeatExchangerSolver.solve(inputs)
        assertNotNull(result.Q_kW)
        assertNotNull(result.hint)
        assertTrue(result.hint!!.contains("T_in", ignoreCase = true))
    }

    @Test
    fun hintWhenNoU() {
        val inputs = ParsedHexInputs(
            m_h = 10.0, cp_h = 4.2, T_hi = 80.0, T_ho = 60.0,
            m_c = 10.0, cp_c = 4.2, T_ci = 40.0, T_co = 60.0,
            U = null, Q = null, F = null, hexType = HexFlowType.COUNTERFLOW
        )
        val result = HeatExchangerSolver.solve(inputs)
        assertNotNull(result.Q_kW)
        assertNotNull(result.LMTD)
        assertNotNull(result.hint)
        assertTrue(
            result.hint!!.contains("HTC", ignoreCase = true) ||
            result.hint!!.contains("U", ignoreCase = true)
        )
    }

    @Test
    fun noHintWhenAllKnown() {
        val inputs = ParsedHexInputs(
            m_h = 10.0, cp_h = 4.2, T_hi = 80.0, T_ho = 60.0,
            m_c = 10.0, cp_c = 4.2, T_ci = 40.0, T_co = 60.0,
            U = 500.0, Q = null, F = null, hexType = HexFlowType.COUNTERFLOW
        )
        val result = HeatExchangerSolver.solve(inputs)
        assertNotNull(result.Q_kW)
        assertNotNull(result.LMTD)
        assertNull(result.hint)
    }
}
