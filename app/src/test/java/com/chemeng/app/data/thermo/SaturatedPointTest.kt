package com.chemeng.app.data.thermo

import org.junit.Assert.assertEquals
import org.junit.Test

class SaturatedPointTest {

    @Test
    fun hgComputed() {
        val point = SaturatedPoint(100.0, 1.01325, 0.001043, 1.673, 419.1, 2257.0, 1.3070, 7.3550)
        assertEquals(419.1 + 2257.0, point.hg, 1e-12)
    }
}
