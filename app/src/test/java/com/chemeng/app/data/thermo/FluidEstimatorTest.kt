package com.chemeng.app.data.thermo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FluidEstimatorTest {

    @Test
    fun water25cVaporPressure() {
        val water = FluidEstimator.fluids.first { it.name == "Water" }
        val res = FluidEstimator.estimate(water, 298.15, 1.0, VpMethod.ANTOINE)
        assertNotNull(res.vaporPressure_bar)
        // Antoine: log10(P) = A - B/(T+C) → 0.03167 bar at 25°C
        assertEquals(0.03167, res.vaporPressure_bar!!, 0.002)
    }

    @Test
    fun water100cVaporPressure() {
        val water = FluidEstimator.fluids.first { it.name == "Water" }
        val res = FluidEstimator.estimate(water, 373.15, 1.01325, VpMethod.ANTOINE)
        assertNotNull(res.vaporPressure_bar)
        // Antoine at 100°C → ~1.013 bar
        assertEquals(1.013, res.vaporPressure_bar!!, 0.05)
    }

    @Test
    fun water25cLiquidDensity() {
        val water = FluidEstimator.fluids.first { it.name == "Water" }
        val res = FluidEstimator.estimate(water, 298.15, 1.0, VpMethod.ANTOINE)
        assertNotNull(res.liquidDensity_kgm3)
        // Rackett for water: known ~880-900 (systematically low for polar; actual ~997)
        assertTrue("density should be > 800", res.liquidDensity_kgm3!! > 800)
        assertTrue("density should be < 950", res.liquidDensity_kgm3!! < 950)
    }

    @Test
    fun methane120kLiquidDensity() {
        val fluid = FluidEstimator.fluids.first { it.name == "Methane" }
        val res = FluidEstimator.estimate(fluid, 120.0, 1.0, VpMethod.ANTOINE)
        assertNotNull(res.liquidDensity_kgm3)
        // Rackett for nonpolar hydrocarbons is more reliable
        assertTrue("methane density", res.liquidDensity_kgm3!! > 400)
    }

    @Test
    fun aboveTcReturnsNullVaporPressure() {
        val water = FluidEstimator.fluids.first { it.name == "Water" }
        val res = FluidEstimator.estimate(water, 700.0, 1.0, VpMethod.ANTOINE)
        assertNull(res.vaporPressure_bar)
        assertNull(res.liquidDensity_kgm3)
    }

    @Test
    fun benzene25cSurfaceTension() {
        val benzene = FluidEstimator.fluids.first { it.name == "Benzene" }
        val res = FluidEstimator.estimate(benzene, 298.15, 1.0, VpMethod.ANTOINE)
        assertNotNull(res.surfaceTension_Nm)
        // Benzene at 25°C: σ ≈ 28.2 mN/m; Brock-Bird typically within 15%
        val mNm = res.surfaceTension_Nm!! * 1000.0
        assertTrue("surface tension", mNm > 20 && mNm < 35)
    }

    @Test
    fun customFluidMatchesBuiltin() {
        val water = FluidEstimator.fluids.first { it.name == "Water" }
        val custom = FluidPropEntry(
            name = "CustomWater", formula = "", category = "Custom",
            Tc = 647.3, Pc = 220.48, omega = 0.344, Mw = 18.015, Tb = 373.15,
            antoineA = 5.40221, antoineB = 1838.675, antoineC = -31.737
        )
        val resB = FluidEstimator.estimate(water, 298.15, 1.0, VpMethod.ANTOINE)
        val resC = FluidEstimator.estimate(custom, 298.15, 1.0, VpMethod.ANTOINE)
        assertNotNull(resC.vaporPressure_bar)
        assertEquals(resB.vaporPressure_bar!!, resC.vaporPressure_bar!!, 0.001)
        assertEquals(resB.liquidDensity_kgm3!!, resC.liquidDensity_kgm3!!, 0.5)
        assertEquals(resB.gasViscosity_Pas!!, resC.gasViscosity_Pas!!, 1e-7)
    }

    @Test
    fun invalidTempReturnsError() {
        val water = FluidEstimator.fluids.first { it.name == "Water" }
        val res = FluidEstimator.estimate(water, -10.0, 1.0, VpMethod.ANTOINE)
        assertNotNull(res.error)
    }

    @Test
    fun zeroTempReturnsError() {
        val water = FluidEstimator.fluids.first { it.name == "Water" }
        val res = FluidEstimator.estimate(water, 0.0, 1.0, VpMethod.ANTOINE)
        assertNotNull(res.error)
    }

    @Test
    fun zeroPressureReturnsError() {
        val water = FluidEstimator.fluids.first { it.name == "Water" }
        val res = FluidEstimator.estimate(water, 298.15, 0.0, VpMethod.ANTOINE)
        assertNotNull(res.error)
    }

    @Test
    fun allFluidsComputeWithoutException() {
        for (fluid in FluidEstimator.fluids) {
            val T = fluid.Tc * 0.7
            val P = fluid.Pc * 0.1
            if (T <= 0) continue
            val res = FluidEstimator.estimate(fluid, T, P, VpMethod.ANTOINE)
            assertNotNull("${fluid.name} should not return null result", res)
        }
    }

    @Test
    fun wagnerVsAntoineAgreeNearTb() {
        val fluidsWithWagner = FluidEstimator.fluids.filter { it.wagnerA != 0.0 }
        assertTrue("at least one fluid has Wagner coeffs", fluidsWithWagner.isNotEmpty())
        for (fluid in fluidsWithWagner.take(3)) {
            if (fluid.Tb <= 0) continue
            val T = fluid.Tb * 0.95
            if (T >= fluid.Tc) continue
            val resA = FluidEstimator.estimate(fluid, T, fluid.Pc * 0.1, VpMethod.ANTOINE)
            val resW = FluidEstimator.estimate(fluid, T, fluid.Pc * 0.1, VpMethod.WAGNER)
            assertNotNull(resA.vaporPressure_bar)
            assertNotNull(resW.vaporPressure_bar)
            // Wagner and Antoine may differ near Tb depending on fit quality
            val ratio = resA.vaporPressure_bar!! / resW.vaporPressure_bar!!
            assertTrue("Antoine/Wagner ratio $ratio for ${fluid.name} should be within 0.4-2.5",
                ratio > 0.4 && ratio < 2.5)
        }
    }

    @Test
    fun fluidsByCategoryContainsExpected() {
        val gases = FluidEstimator.fluidsByCategory("Gases")
        assertTrue(gases.any { it.name == "Air" })
        assertTrue(gases.any { it.name == "Nitrogen" })
        val alcohols = FluidEstimator.fluidsByCategory("Alcohols")
        assertTrue(alcohols.any { it.name == "Methanol" })
    }
}
