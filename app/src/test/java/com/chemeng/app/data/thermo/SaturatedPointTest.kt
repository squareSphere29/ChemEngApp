package com.chemeng.app.data.thermo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SaturatedPointTest {

    @Test
    fun fromCsvLineValid() {
        val line = "100,1.01325,0.001043,1.673,419.1,2257.0,1.3070,7.3550"
        val point = SaturatedPoint.fromCsvLine(line)
        assertNotNull(point)
        point!!
        assertEquals(100.0, point.temperatureC, 1e-12)
        assertEquals(1.01325, point.pressureBar, 1e-12)
        assertEquals(0.001043, point.vf, 1e-12)
        assertEquals(1.673, point.vg, 1e-12)
        assertEquals(419.1, point.hf, 1e-12)
        assertEquals(2257.0, point.hfg, 1e-12)
        assertEquals(1.3070, point.sf, 1e-12)
        assertEquals(7.3550, point.sg, 1e-12)
    }

    @Test
    fun fromCsvLineToFewFields() {
        val line = "100,1.01325,0.001043"
        assertNull(SaturatedPoint.fromCsvLine(line))
    }

    @Test
    fun fromCsvLineEmpty() {
        assertNull(SaturatedPoint.fromCsvLine(""))
    }

    @Test
    fun hgComputed() {
        val point = SaturatedPoint(100.0, 1.01325, 0.001043, 1.673, 419.1, 2257.0, 1.3070, 7.3550)
        assertEquals(419.1 + 2257.0, point.hg, 1e-12)
    }
}
