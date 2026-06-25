package com.chemeng.app.ui.tool

import androidx.test.core.app.ApplicationProvider
import com.chemeng.app.data.tool.U_PRESETS
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE)
class ToolViewModelTest {
    private lateinit var vm: ToolViewModel

    @Before
    fun setUp() {
        vm = ToolViewModel(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun `initial state has default values`() {
        val state = vm.hexState.value
        assertEquals("", state.hot.m)
        assertEquals("", state.cold.m)
        assertEquals("", state.Q)
        assertEquals("", state.U)
    }

    @Test
    fun `setHotField updates hexState`() {
        vm.setHotField("m", "5.0")
        assertEquals("5.0", vm.hexState.value.hot.m)
    }

    @Test
    fun `setColdField updates hexState`() {
        vm.setColdField("cp", "4.2")
        assertEquals("4.2", vm.hexState.value.cold.cp)
    }

    @Test
    fun `toggleUnits flips imperial flag`() {
        assertFalse(vm.hexState.value.useImperial)
        vm.toggleUnits()
        assertTrue(vm.hexState.value.useImperial)
    }

    @Test
    fun `complete hot side yields Q result`() = runBlocking {
        vm.updateHot("m", "10.0")
        vm.updateHot("cp", "4.2")
        vm.updateHot("T_in", "80")
        vm.updateHot("T_out", "60")
        val result = vm.hexResult.first()
        assertNotNull(result.Q_kW)
        assertEquals(840.0, result.Q_kW!!, 1e-10)
    }

    @Test
    fun `setQ sets hexState Q value`() {
        vm.setQ("500")
        assertEquals("500", vm.hexState.value.Q)
    }

    @Test
    fun `setUPreset sets U to preset value`() {
        val testPreset = U_PRESETS.first()
        vm.setUPreset(testPreset)
        assertEquals(testPreset.uMid.toString(), vm.hexState.value.U)
    }

    @Test
    fun `resetHot clears hot side`() {
        vm.updateHot("m", "10.0")
        vm.updateHot("T_in", "80")
        vm.resetHot()
        assertEquals("", vm.hexState.value.hot.m)
        assertEquals("", vm.hexState.value.hot.T_in)
    }

    @Test
    fun `resetCold clears cold side`() {
        vm.updateCold("cp", "4.2")
        vm.updateCold("T_out", "40")
        vm.resetCold()
        assertEquals("", vm.hexState.value.cold.cp)
        assertEquals("", vm.hexState.value.cold.T_out)
    }
}
