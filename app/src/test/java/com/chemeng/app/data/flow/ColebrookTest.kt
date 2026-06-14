package com.chemeng.app.data.flow

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColebrookTest {

    @Test
    fun laminar() {
        val f = Colebrook.frictionFactor(1000.0, 0.0, 50.0)
        assertEquals(64.0 / 1000.0, f, 1e-12)
    }

    @Test
    fun laminarEdgeZeroRe() {
        val f = Colebrook.frictionFactor(0.0, 0.0, 50.0)
        assertEquals(0.0, f, 1e-12)
    }

    @Test
    fun laminarEdgeNegativeRe() {
        val f = Colebrook.frictionFactor(-100.0, 0.0, 50.0)
        assertEquals(0.0, f, 1e-12)
    }

    @Test
    fun laminarEdgeZeroDiameter() {
        val f = Colebrook.frictionFactor(50000.0, 0.0, 0.0)
        assertEquals(0.0, f, 1e-12)
    }

    @Test
    fun smoothPipeTurbulentIterative() {
        val f = Colebrook.frictionFactor(1e5, 0.0, 50.0)
        assertTrue("f should be positive", f > 0)
        assertTrue("f should be small for turbulent", f < 0.03)
    }

    @Test
    fun roughPipeTurbulentIterative() {
        val f = Colebrook.frictionFactor(1e5, 0.5, 50.0)
        assertTrue("f should be positive", f > 0)
        val fsmooth = Colebrook.frictionFactor(1e5, 0.0, 50.0)
        assertTrue("rough pipe f > smooth pipe f", f > fsmooth)
    }

    @Test
    fun transitionalLinearInterpolation() {
        val f2000 = Colebrook.frictionFactor(2000.0, 0.0, 50.0)
        val f4000 = Colebrook.frictionFactor(4000.0, 0.0, 50.0)
        val f3000 = Colebrook.frictionFactor(3000.0, 0.0, 50.0)
        // At Re=2000, f=64/2000=0.032; at Re=4000, turbulent ~0.039
        assertTrue("f2000=$f2000 should be 64/2000=${64.0/2000.0}", kotlin.math.abs(f2000 - 64.0/2000.0) < 1e-12)
        assertTrue("f4000=$f4000 should be > 0", f4000 > 0)
    }

    @Test
    fun serghideExplicitMatch() {
        val Re = 1e6
        val rr = 0.001
        val fIter = Colebrook.frictionFactor(Re, rr * 50.0, 50.0, useExplicit = false)
        val fExp = Colebrook.frictionFactor(Re, rr * 50.0, 50.0, useExplicit = true)
        val diffPct = kotlin.math.abs(fExp - fIter) / fIter
        assertTrue("Serghide should match iterative within 2%, diff=$diffPct", diffPct < 0.02)
    }

    @Test
    fun highReynoldsConvergence() {
        val f = Colebrook.frictionFactor(1e8, 0.0, 100.0)
        assertTrue("f=$f should be positive and small for high Re smooth pipe", f > 0 && f < 0.03)
    }

    @Test
    fun veryRoughPipe() {
        val f = Colebrook.frictionFactor(1e4, 5.0, 10.0)
        assertTrue("very rough pipe should have high f", f > 0.03)
    }
}
