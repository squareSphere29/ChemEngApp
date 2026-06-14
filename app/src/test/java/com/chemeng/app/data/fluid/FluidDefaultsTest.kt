package com.chemeng.app.data.fluid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FluidDefaultsTest {

    @Test
    fun presetsNotEmpty() {
        assertTrue(FluidDefaults.presets.isNotEmpty())
    }

    @Test
    fun liquidPresetsNoGas() {
        FluidDefaults.liquidPresets.forEach {
            assertFalse("${it.name} should not be isGas", it.isGas)
        }
    }

    @Test
    fun gasPresetsAreGas() {
        FluidDefaults.gasPresets.forEach {
            assertTrue("${it.name} should be isGas", it.isGas)
        }
    }

    @Test
    fun allPresetsHaveNonNegativeDensity() {
        FluidDefaults.presets.forEach {
            assertTrue("${it.name} should have non-negative density", it.density >= 0)
        }
    }

    @Test
    fun allPresetsHaveNonNegativeViscosity() {
        FluidDefaults.presets.forEach {
            assertTrue("${it.name} should have non-negative viscosity", it.viscosity >= 0)
        }
    }

    @Test
    fun nonCustomPresetsHavePositiveDensity() {
        FluidDefaults.presets.filter { it.name != "Custom" }.forEach {
            assertTrue("${it.name} should have positive density", it.density > 0)
        }
    }
}
