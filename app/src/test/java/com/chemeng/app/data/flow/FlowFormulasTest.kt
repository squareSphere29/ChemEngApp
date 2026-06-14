package com.chemeng.app.data.flow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow
import kotlin.math.sqrt

class FlowFormulasTest {

    // Valve Cv Liquid: Cv = Q * sqrt(SG / ΔP)
    @Test
    fun cvLiquidBasic() {
        val cv = ValveFormulas.cvLiquid(100.0, 1.0, 10.0)
        assertEquals(100.0 * sqrt(1.0 / 10.0), cv, 1e-12)
    }

    @Test
    fun cvLiquidSgNotOne() {
        val cv = ValveFormulas.cvLiquid(50.0, 0.8, 5.0)
        assertEquals(50.0 * sqrt(0.8 / 5.0), cv, 1e-12)
    }

    @Test
    fun cvLiquidZeroDeltaP() {
        assertEquals(0.0, ValveFormulas.cvLiquid(100.0, 1.0, 0.0), 1e-12)
    }

    @Test
    fun cvLiquidNegativeDeltaP() {
        assertEquals(0.0, ValveFormulas.cvLiquid(100.0, 1.0, -5.0), 1e-12)
    }

    // Valve Cv Gas: Cv = Q * sqrt(SG * T / (ΔP * P2)) / 1360
    @Test
    fun cvGasBasic() {
        val cv = ValveFormulas.cvGas(1000.0, 1.0, 520.0, 10.0, 50.0)
        val expected = 1000.0 * sqrt(1.0 * 520.0 / (10.0 * 50.0)) / 1360.0
        assertEquals(expected, cv, 1e-12)
    }

    @Test
    fun cvGasZeroDeltaP() {
        assertEquals(0.0, ValveFormulas.cvGas(1000.0, 1.0, 520.0, 0.0, 50.0), 1e-12)
    }

    @Test
    fun cvGasZeroP2() {
        assertEquals(0.0, ValveFormulas.cvGas(1000.0, 1.0, 520.0, 10.0, 0.0), 1e-12)
    }

    // Valve Cv Steam: Cv = W / (2.1 * sqrt(ΔP * P2))
    @Test
    fun cvSteamBasic() {
        val cv = ValveFormulas.cvSteam(1000.0, 10.0, 50.0)
        assertEquals(1000.0 / (2.1 * sqrt(10.0 * 50.0)), cv, 1e-12)
    }

    @Test
    fun cvSteamZeroDeltaP() {
        assertEquals(0.0, ValveFormulas.cvSteam(1000.0, 0.0, 50.0), 1e-12)
    }

    // Pump hydraulic power: P = ρ * g * Q * H / 1000
    @Test
    fun pumpHydraulicPower() {
        val p = PumpFormulas.hydraulicPower(1000.0, 9.81, 0.05, 20.0)
        assertEquals(1000.0 * 9.81 * 0.05 * 20.0 / 1000.0, p, 1e-6)
    }

    // Pump shaft power: P_shaft = P_hyd / η
    @Test
    fun pumpShaftPower() {
        val p = PumpFormulas.shaftPower(10.0, 0.75)
        assertEquals(10.0 / 0.75, p, 1e-12)
    }

    @Test
    fun pumpShaftPowerZeroEfficiency() {
        assertEquals(0.0, PumpFormulas.shaftPower(10.0, 0.0), 1e-12)
    }

    // Pump NPSHa: (P_atm - P_vap) / (ρ * g) + z - hf
    @Test
    fun pumpNpsha() {
        val npsha = PumpFormulas.npsha(101325.0, 5000.0, 1000.0, 9.81, 2.0, 0.5)
        assertEquals((101325.0 - 5000.0) / (1000.0 * 9.81) + 2.0 - 0.5, npsha, 1e-6)
    }

    // Compressor discharge temperature: T2 = T1 * (P2/P1)^((γ-1)/γ)
    @Test
    fun compressorDischargeTemp() {
        val t2 = CompressorFormulas.dischargeTemperature(300.0, 3.0, 1.4)
        assertEquals(300.0 * 3.0.pow((0.4 / 1.4)), t2, 1e-12)
    }

    @Test
    fun compressorDischargeTempGammaZero() {
        assertEquals(0.0, CompressorFormulas.dischargeTemperature(300.0, 3.0, 0.0), 1e-12)
    }

    // Compressor power: P = Z * P1 * Q * γ / (η * (γ-1)) * (PR^((γ-1)/γ) - 1)
    @Test
    fun compressorPower() {
        val power = CompressorFormulas.isentropicPower(1.0, 100000.0, 0.1, 1.4, 0.85, 3.0)
        assertTrue("Power should be positive", power > 0)
    }

    @Test
    fun compressorPowerGammaOne() {
        assertEquals(0.0, CompressorFormulas.isentropicPower(1.0, 100000.0, 0.1, 1.0, 0.85, 3.0), 1e-12)
    }

    // Orifice Cd per Reader-Harris/Gallagher
    @Test
    fun orificeCdTypical() {
        val cd = RestrictionFormulas.orificeCd(0.5, 50.0)
        val expected = 0.5959 + 0.0312 * 0.5.pow(2.1) - 0.184 * 0.5.pow(8.0) + 91.71 * 0.5.pow(2.5) / 50.0.pow(1.5)
        assertEquals(expected, cd, 1e-12)
    }

    @Test
    fun orificeCdEdgeBetaZero() {
        assertEquals(0.0, RestrictionFormulas.orificeCd(0.0, 50.0), 1e-12)
    }

    @Test
    fun orificeCdEdgeBetaOne() {
        assertEquals(0.0, RestrictionFormulas.orificeCd(1.0, 50.0), 1e-12)
    }

    @Test
    fun orificeCdBetaNearOne() {
        val cd = RestrictionFormulas.orificeCd(0.95, 50.0)
        assertTrue("Cd should be positive for beta=0.95", cd > 0)
    }

    @Test
    fun orificeCdEdgeBetaNegative() {
        assertEquals(0.0, RestrictionFormulas.orificeCd(-0.5, 50.0), 1e-12)
    }

    @Test
    fun orificeCdEdgeZeroDiameter() {
        assertEquals(0.0, RestrictionFormulas.orificeCd(0.5, 0.0), 1e-12)
    }

    // Restriction mass flow
    @Test
    fun restrictionMassFlow() {
        val flow = RestrictionFormulas.massFlow(0.6, 0.001, 0.5, 50000.0, 1000.0)
        assertTrue("Flow should be positive", flow > 0)
    }

    @Test
    fun restrictionMassFlowBetaExceedsOne() {
        assertEquals(0.0, RestrictionFormulas.massFlow(0.6, 0.001, 1.5, 50000.0, 1000.0), 1e-12)
    }

    @Test
    fun restrictionMassFlowZeroArea() {
        assertEquals(0.0, RestrictionFormulas.massFlow(0.6, 0.0, 0.5, 50000.0, 1000.0), 1e-12)
    }
}


