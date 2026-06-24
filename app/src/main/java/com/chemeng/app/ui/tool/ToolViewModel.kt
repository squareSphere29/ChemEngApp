package com.chemeng.app.ui.tool

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chemeng.app.data.settings.UserPreferences
import com.chemeng.app.data.tool.HeatExchangerSolver
import com.chemeng.app.data.tool.HexFlowType
import com.chemeng.app.data.tool.HexResult
import com.chemeng.app.data.tool.HexState
import com.chemeng.app.data.tool.UPreset

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ToolSubMode { HEAT_EXCHANGER }

class ToolViewModel(application: Application) : AndroidViewModel(application) {
    private val _hexState = MutableStateFlow(HexState())
    val hexState: StateFlow<HexState> = _hexState

    private val preferences = UserPreferences(application)
    private val _useScientificNotation = MutableStateFlow(false)
    private val _decimalPlaces = MutableStateFlow(4)
    val useScientificNotation: StateFlow<Boolean> = _useScientificNotation.asStateFlow()
    val decimalPlaces: StateFlow<Int> = _decimalPlaces.asStateFlow()

    init {
        viewModelScope.launch {
            preferences.useScientificNotation.collect { _useScientificNotation.value = it }
        }
        viewModelScope.launch {
            preferences.decimalPlaces.collect { _decimalPlaces.value = it }
        }
    }

    val hexResult: StateFlow<HexResult> = _hexState
        .map { state ->
            val parsed = state.parsed()
            val si = if (state.useImperial) parsed.toSI() else parsed
            HeatExchangerSolver.solve(si)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HexResult())

    val suggestedU: StateFlow<UPreset?> = _hexState
        .map { state ->
            HeatExchangerSolver.suggestU(state.hot.parsedCp, state.cold.parsedCp)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun setHexType(type: HexFlowType) {
        _hexState.update { it.copy(hexType = type) }
    }

    fun setHotField(field: String, value: String) {
        _hexState.update {
            when (field) {
                "m" -> it.copy(hot = it.hot.copy(m = value))
                "cp" -> it.copy(hot = it.hot.copy(cp = value))
                "T_in" -> it.copy(hot = it.hot.copy(T_in = value))
                "T_out" -> it.copy(hot = it.hot.copy(T_out = value))
                else -> it
            }
        }
    }

    fun setColdField(field: String, value: String) {
        _hexState.update {
            when (field) {
                "m" -> it.copy(cold = it.cold.copy(m = value))
                "cp" -> it.copy(cold = it.cold.copy(cp = value))
                "T_in" -> it.copy(cold = it.cold.copy(T_in = value))
                "T_out" -> it.copy(cold = it.cold.copy(T_out = value))
                else -> it
            }
        }
    }

    fun updateHot(field: String, value: String) = setHotField(field, value)
    fun updateCold(field: String, value: String) = setColdField(field, value)

    fun setQ(value: String) {
        _hexState.update { it.copy(Q = value) }
    }

    fun setF(value: String) {
        _hexState.update { it.copy(F = value) }
    }

    fun setU(value: String) {
        _hexState.update { it.copy(U = value) }
    }

    fun updateU(value: String) = setU(value)

    fun setUPreset(preset: UPreset) {
        _hexState.update { it.copy(U = preset.uMid.toString()) }
    }

    fun resetSide(hot: Boolean) {
        _hexState.update {
            if (hot) it.copy(hot = com.chemeng.app.data.tool.SideData())
            else it.copy(cold = com.chemeng.app.data.tool.SideData())
        }
    }

    fun resetHot() = resetSide(true)
    fun resetCold() = resetSide(false)

    fun toggleUnits() {
        val p = _decimalPlaces.value.coerceIn(0, 6)
        _hexState.update { state ->
            val t = state.toggled()
            t.copy(
                hot = com.chemeng.app.data.tool.SideData(
                    m = fmtDec(t.hot.m, p), cp = fmtDec(t.hot.cp, p),
                    T_in = fmtDec(t.hot.T_in, p), T_out = fmtDec(t.hot.T_out, p)
                ),
                cold = com.chemeng.app.data.tool.SideData(
                    m = fmtDec(t.cold.m, p), cp = fmtDec(t.cold.cp, p),
                    T_in = fmtDec(t.cold.T_in, p), T_out = fmtDec(t.cold.T_out, p)
                ),
                U = fmtDec(t.U, p),
                Q = fmtDec(t.Q, p)
            )
        }
    }

    private fun fmtDec(s: String, p: Int): String {
        val d = s.toDoubleOrNull() ?: return s
        return "%.${p}f".format(d)
    }
}
