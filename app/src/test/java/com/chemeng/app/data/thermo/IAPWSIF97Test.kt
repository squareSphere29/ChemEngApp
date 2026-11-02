package com.chemeng.app.data.thermo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IAPWSIF97Test {

    @Test
    fun computeRegion2KnownPoint() {
        val props = IAPWSIF97.computeRegion2(573.15, 0.1)
        assertNotNull(props)
        assertEquals("v", 2.639, props!!.v, 0.05)
        assertEquals("h", 3075.1, props.h, 5.0)
        assertEquals("s", 8.5366, props.s, 0.5)
    }

    @Test
    fun computeRegion2HighPressure() {
        val props = IAPWSIF97.computeRegion2(700.0, 30.0)
        assertNotNull(props)
        assertTrue("v should be positive", props!!.v > 0)
        assertTrue("h should be positive", props.h > 0)
        assertTrue("s should be positive", props.s > 0)
    }

    @Test
    fun computeRegion2InvalidTemp() {
        assertNull(IAPWSIF97.computeRegion2(0.0, 1.0))
    }

    @Test
    fun computeRegion2InvalidPressure() {
        assertNull(IAPWSIF97.computeRegion2(500.0, 0.0))
    }

    @Test
    fun saturationPressureKnownValue() {
        val psat = IAPWSIF97.saturationPressure(373.15)
        assertEquals(0.101325, psat, 0.005)
    }

    @Test
    fun saturationPressureTriplePoint() {
        val psat = IAPWSIF97.saturationPressure(273.16)
        assertTrue("psat= should be positive and small", psat > 0 && psat < 0.01)
    }

    @Test
    fun saturationPressureCriticalPoint() {
        val psat = IAPWSIF97.saturationPressure(647.096)
        assertEquals(22.064, psat, 0.5)
    }

    @Test
    fun saturationPressureOutOfRange() {
        assertTrue(IAPWSIF97.saturationPressure(273.0).isNaN())
        assertTrue(IAPWSIF97.saturationPressure(650.0).isNaN())
    }

    @Test
    fun saturationTemperatureKnownValue() {
        val tsat = IAPWSIF97.saturationTemperature(0.101325)
        assertEquals(373.15, tsat, 0.5)
    }

    @Test
    fun saturationTemperatureCriticalPoint() {
        val tsat = IAPWSIF97.saturationTemperature(22.064)
        assertEquals(647.096, tsat, 0.1)
    }

    @Test
    fun saturationTemperatureOutOfRange() {
        assertTrue(IAPWSIF97.saturationTemperature(0.0).isNaN())
        assertTrue(IAPWSIF97.saturationTemperature(100.0).isNaN())
    }

    @Test
    fun region2MonotonicallyIncreasing() {
        var prevH = -1.0
        for (tK in 400..800 step 50) {
            val props = IAPWSIF97.computeRegion2(tK.toDouble(), 0.1)
            assertNotNull(props)
            assertTrue("h should increase with T", props!!.h > prevH)
            prevH = props.h
        }
    }

    @Test
    fun computeRegion1KnownPoint_300K_3MPa() {
        val p = IAPWSIF97.computeRegion1(300.0, 3.0)
        assertNotNull(p)
        assertEquals("v", 0.00100215, p!!.v, 1e-6)
        assertEquals("h", 115.33, p.h, 0.5)
        assertEquals("s", 0.39229, p.s, 1e-4)
    }

    @Test
    fun computeRegion1KnownPoint_300K_80MPa() {
        val p = IAPWSIF97.computeRegion1(300.0, 80.0)
        assertNotNull(p)
        assertEquals("v", 0.00097118, p!!.v, 5e-7)
        assertEquals("h", 184.14, p.h, 0.5)
        assertEquals("s", 0.36856, p.s, 1e-4)
    }

    @Test
    fun computeRegion1KnownPoint_500K_3MPa() {
        val p = IAPWSIF97.computeRegion1(500.0, 3.0)
        assertNotNull(p)
        assertEquals("v", 0.0012024, p!!.v, 5e-6)
        assertEquals("h", 975.54, p.h, 0.5)
        assertEquals("s", 2.5804, p.s, 0.01)
    }

    @Test
    fun computeRegion1OutOfRange() {
        assertNull(IAPWSIF97.computeRegion1(200.0, 3.0))
        assertNull(IAPWSIF97.computeRegion1(300.0, 0.0))
        assertNull(IAPWSIF97.computeRegion1(300.0, -1.0))
    }

    @Test
    fun saturationAtTemperature100C() {
        val sat = IAPWSIF97.saturationAtTemperature(373.15)
        assertNotNull(sat)
        assertEquals("tempC", 100.0, sat!!.temperatureC, 0.5)
        assertEquals("pBar", 1.0, sat.pressureBar, 0.02)
        assertTrue("vf", sat.vf in 0.001..0.005)
        assertTrue("vg", sat.vg > 1.0)
        assertTrue("hf", sat.hf in 300.0..600.0)
        assertTrue("hfg", sat.hfg > 1500.0)
        assertTrue("hg", sat.hg > 2000.0)
        assertTrue("sf", sat.sf in 0.5..4.0)
        assertTrue("sg", sat.sg in 5.0..10.0)
    }

    @Test
    fun saturationAtTemperatureTriplePoint() {
        val sat = IAPWSIF97.saturationAtTemperature(273.16)
        assertNotNull(sat)
        assertTrue("pBar", sat!!.pressureBar in 0.005..0.007)
    }

    @Test
    fun saturationAtTemperatureOutOfRange() {
        assertNull(IAPWSIF97.saturationAtTemperature(200.0))
        assertNull(IAPWSIF97.saturationAtTemperature(700.0))
    }

    @Test
    fun saturationAtPressure1atm() {
        val sat = IAPWSIF97.saturationAtPressure(0.101325)
        assertNotNull(sat)
        assertEquals("tempC", 100.0, sat!!.temperatureC, 0.5)
    }

    @Test
    fun saturationAtPressureOutOfRange() {
        assertNull(IAPWSIF97.saturationAtPressure(0.0))
        assertNull(IAPWSIF97.saturationAtPressure(30.0))
    }

    @Test
    fun saturationToSaturatedPoint() {
        val sat = IAPWSIF97.saturationAtTemperature(373.15)
        assertNotNull(sat)
        val sp = sat!!.toSaturatedPoint()
        assertEquals(sat.temperatureC, sp.temperatureC, 1e-12)
        assertEquals(sat.pressureBar, sp.pressureBar, 1e-12)
        assertEquals(sat.vf, sp.vf, 1e-12)
        assertEquals(sat.vg, sp.vg, 1e-12)
        assertEquals(sat.hf, sp.hf, 1e-12)
        assertEquals(sat.hfg, sp.hfg, 1e-12)
        assertEquals(sat.sf, sp.sf, 1e-12)
        assertEquals(sat.sg, sp.sg, 1e-12)
    }

    @Test
    fun pB23_at623_15K_is16_529MPa() {
        val p = IAPWSIF97.pB23(623.15)
        assertEquals(16.529, p, 0.01)
    }

    @Test
    fun pB23_at863_15K_is100MPa() {
        val p = IAPWSIF97.pB23(863.15)
        assertEquals(100.0, p, 0.5)
    }

    @Test
    fun pB23_at700K_is30_48MPa() {
        val p = IAPWSIF97.pB23(700.0)
        assertEquals(30.48, p, 0.01)
    }

    @Test
    fun pB23_outOfRange_returnsNaN() {
        assertTrue(IAPWSIF97.pB23(600.0).isNaN())
        assertTrue(IAPWSIF97.pB23(900.0).isNaN())
    }

    @Test
    fun TB23_at16_529MPa_is623_15K() {
        val t = IAPWSIF97.TB23(16.529)
        assertEquals(623.15, t, 0.01)
    }

    @Test
    fun TB23_at100MPa_is863_15K() {
        val t = IAPWSIF97.TB23(100.0)
        assertEquals(863.15, t, 0.5)
    }

    @Test
    fun TB23_outOfRange_returnsNaN() {
        assertTrue(IAPWSIF97.TB23(10.0).isNaN())
        assertTrue(IAPWSIF97.TB23(200.0).isNaN())
    }

    @Test
    fun pB23_TB23_roundTrip() {
        val t = 700.0
        val p = IAPWSIF97.pB23(t)
        val tBack = IAPWSIF97.TB23(p)
        assertEquals(t, tBack, 0.1)
    }

    @Test
    fun saturatedVapor_atCriticalPoint_succeeds() {
        val vap = IAPWSIF97.saturatedVapor(647.096)
        assertNotNull(vap)
        assertTrue("v_crit should be ~0.0031", vap!!.v > 0.002 && vap.v < 0.005)
    }

    @Test
    fun saturatedVapor_aboveCriticalPoint_returnsNull() {
        assertNull(IAPWSIF97.saturatedVapor(650.0))
    }

    @Test
    fun saturationAtCriticalPoint_returnsEqualLiquidVapor() {
        val sat = IAPWSIF97.saturationAtTemperature(647.096)
        assertNotNull(sat)
        assertEquals("vf == vg at critical", sat!!.vf, sat.vg, 1e-10)
        assertEquals("hf == hg at critical", sat.hf, sat.hg, 1e-10)
        assertEquals("sf == sg at critical", sat.sf, sat.sg, 1e-10)
        assertEquals("hfg == 0 at critical", 0.0, sat.hfg, 1e-10)
    }

    @Test
    fun saturationAtTemperature_between623_647_returnsVaporOnlyLiquid() {
        val sat = IAPWSIF97.saturationAtTemperature(630.0)
        assertNotNull(sat)
        assertTrue("vg should be positive", sat!!.vg > 0)
        assertTrue("sg should be positive", sat.sg > 0)
    }

    @Test
    fun saturatedLiquid_stillCappedAt623() {
        assertNull(IAPWSIF97.saturatedLiquid(630.0))
        assertNotNull(IAPWSIF97.saturatedLiquid(623.15))
    }

    @Test
    fun saturationAtTemperatureAboveCriticalTemp_returnsNull() {
        assertNull(IAPWSIF97.saturationAtTemperature(650.0))
    }

    @Test
    fun saturationMonotonicallyIncreasing() {
        var prevHf = -1.0
        for (tC in 10..330 step 20) {
            val sat = IAPWSIF97.saturationAtTemperature(tC + 273.15)
            assertNotNull(sat)
            assertTrue("hf should increase with T at  C", sat!!.hf > prevHf)
            prevHf = sat.hf
        }
    }

    // ── IAPWS-IF97 verification against Python iapws library ──

    @Test
    fun verify_region1_300K_3MPa_against_iapws() {
        val p = IAPWSIF97.computeRegion1(300.0, 3.0)
        assertNotNull(p)
        assertEquals("v", 0.0010021517, p!!.v, 1e-8)
        assertEquals("h", 115.331273, p.h, 0.001)
        assertEquals("s", 0.392295, p.s, 1e-5)
    }

    @Test
    fun verify_region1_500K_3MPa_against_iapws() {
        val p = IAPWSIF97.computeRegion1(500.0, 3.0)
        assertNotNull(p)
        assertEquals("v", 0.0012024180, p!!.v, 1e-8)
        assertEquals("h", 975.542239, p.h, 0.001)
        assertEquals("s", 2.580419, p.s, 1e-5)
    }

    @Test
    fun verify_region2_573K_0_1MPa_against_iapws() {
        val p = IAPWSIF97.computeRegion2(573.15, 0.1)
        assertNotNull(p)
        assertEquals("v", 2.638868, p!!.v, 1e-5)
        assertEquals("h", 3074.540, p.h, 0.005)
        assertEquals("s", 8.217124, p.s, 1e-5)
    }

    @Test
    fun verify_region2_700K_30MPa_against_iapws() {
        val p = IAPWSIF97.computeRegion2(700.0, 30.0)
        assertNotNull(p)
        assertEquals("v", 0.005429466, p!!.v, 1e-8)
        assertEquals("h", 2631.495, p.h, 0.005)
        assertEquals("s", 5.175403, p.s, 1e-5)
    }

    @Test
    fun verify_saturationPressure_100C_against_iapws() {
        val psat = IAPWSIF97.saturationPressure(373.15)
        assertEquals(0.101418, psat, 1e-5)
    }

    @Test
    fun verify_saturationPressure_triplePoint_against_iapws() {
        val psat = IAPWSIF97.saturationPressure(273.16)
        assertEquals(0.00061166, psat, 1e-7)
    }

    @Test
    fun verify_saturationTemperature_1atm_against_iapws() {
        val tsat = IAPWSIF97.saturationTemperature(0.101325)
        assertEquals(373.124, tsat, 0.005)
    }
}
