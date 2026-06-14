package com.chemeng.app.ui.steam

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chemeng.app.data.settings.UserPreferences
import com.chemeng.app.data.steam.IAPWSIF97
import com.chemeng.app.data.steam.SaturatedPoint
import com.chemeng.app.data.steam.SteamInterpolator
import com.chemeng.app.data.steam.SteamTableReader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class SteamMode { SATURATED, SUPERHEATED }
enum class TempUnit { C, F }
enum class SatInputMode { TEMPERATURE, PRESSURE }
enum class EnthalpyUnit(val toKjKg: Double) {
    KJ_KG(1.0),
    BTU_LB(2.326)
}
enum class PressureUnit(val toBar: Double, val label: String) {
    BAR(1.0, "bar"),
    KPA(0.01, "kPa"),
    PSI(0.0689476, "psi")
}

data class SuperheatedState(
    val temperatureC: Double,
    val pressureBar: Double,
    val v: Double,
    val h: Double,
    val s: Double
)

data class SteamUiState(
    val mode: SteamMode = SteamMode.SATURATED,
    val satInputMode: SatInputMode = SatInputMode.TEMPERATURE,
    val tempUnit: TempUnit = TempUnit.C,
    val inputValue: String = "",
    val inputUnit: String = "°C",
    val secondaryValue: String = "",
    val secondaryUnit: String = "bar",
    val result: SaturatedPoint? = null,
    val superheated: SuperheatedState? = null,
    val isSuperheated: Boolean = false,
    val error: String? = null,
    val pressureUnit: PressureUnit = PressureUnit.BAR,
    val isGauge: Boolean = false,
    val enthalpyUnit: EnthalpyUnit = EnthalpyUnit.KJ_KG,
    val qualityInput: String = "",
    val qualityResult: QualityResult? = null,
    val qualityError: String? = null,
    val precision: Int = 4,
    val useScientificNotation: Boolean = false
)

class SteamViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(SteamUiState())
    val state: StateFlow<SteamUiState> = _state.asStateFlow()

    private val tableReader = SteamTableReader(application)
    private val preferences = UserPreferences(application)

    init {
        tableReader.points
        viewModelScope.launch {
            val isCelsius = preferences.isTempCelsius.first()
            _state.value = _state.value.copy(
                tempUnit = if (isCelsius) TempUnit.C else TempUnit.F,
                inputUnit = if (isCelsius) "°C" else "°F"
            )
            preferences.precision.collect { prec ->
                _state.value = _state.value.copy(precision = prec)
            }
        }
        viewModelScope.launch {
            preferences.useScientificNotation.collect { sci ->
                _state.value = _state.value.copy(useScientificNotation = sci)
            }
        }
    }

    fun setMode(mode: SteamMode) {
        _state.value = _state.value.copy(mode = mode)
    }

    fun setSatInputMode(satMode: SatInputMode) {
        _state.value = _state.value.copy(
            satInputMode = satMode,
            inputValue = "",
            result = null,
            error = null,
            qualityResult = null,
            qualityError = null
        )
    }

    fun toggleTempUnit() {
        val s = _state.value
        val newUnit = if (s.tempUnit == TempUnit.C) TempUnit.F else TempUnit.C
        val converted = s.inputValue.toDoubleOrNull()?.let { v ->
            if (s.tempUnit == TempUnit.C) "%.2f".format(v * 9.0 / 5.0 + 32.0)
            else "%.2f".format((v - 32.0) * 5.0 / 9.0)
        } ?: ""
        _state.value = s.copy(
            tempUnit = newUnit,
            inputUnit = if (newUnit == TempUnit.C) "°C" else "°F",
            inputValue = converted
        )
        viewModelScope.launch { preferences.setTempCelsius(newUnit == TempUnit.C) }
    }

    fun setInputValue(value: String) {
        _state.value = _state.value.copy(inputValue = value, error = null, result = null, superheated = null, isSuperheated = false, qualityResult = null)
        if (value.isNotEmpty()) calculate()
    }

    fun setSecondaryValue(value: String) {
        _state.value = _state.value.copy(secondaryValue = value, error = null, result = null, superheated = null, isSuperheated = false, qualityResult = null)
        if (value.isNotEmpty() && _state.value.inputValue.isNotEmpty()) calculate()
    }

    fun setQualityInput(value: String) {
        _state.value = _state.value.copy(qualityInput = value, qualityResult = null, qualityError = null)
        if (value.isNotEmpty() && _state.value.result != null) calcQuality()
    }

    fun setEnthalpyUnit(unit: EnthalpyUnit) {
        _state.value = _state.value.copy(enthalpyUnit = unit)
        if (_state.value.qualityInput.isNotEmpty() && _state.value.result != null) calcQuality()
    }

    fun setPressureUnit(unit: PressureUnit, gauge: Boolean) {
        val s = _state.value
        val factor = s.pressureUnit.toBar / unit.toBar
        val isPressureInput = s.mode == SteamMode.SATURATED && s.satInputMode == SatInputMode.PRESSURE
        val current = if (isPressureInput) s.inputValue else s.secondaryValue
        val converted = current.toDoubleOrNull()?.let { "%.4f".format(it * factor) } ?: ""
        _state.value = if (isPressureInput) {
            s.copy(pressureUnit = unit, inputValue = converted, isGauge = gauge)
        } else {
            s.copy(pressureUnit = unit, secondaryValue = converted, isGauge = gauge)
        }
        if (converted.isNotEmpty() && (isPressureInput || s.inputValue.isNotEmpty())) calculate()
    }

    fun toggleGauge() {
        _state.value = _state.value.copy(isGauge = !_state.value.isGauge)
    }

    private fun calculate() {
        val s = _state.value
        val input = s.inputValue.toDoubleOrNull()
        if (input == null) {
            _state.value = s.copy(error = "Enter a valid number")
            return
        }
        val points = tableReader.points

        if (s.mode == SteamMode.SUPERHEATED) {
            calcSuperheated(input, s)
            return
        }

        val result = when (s.mode) {
            SteamMode.SATURATED -> {
                when (s.satInputMode) {
                    SatInputMode.TEMPERATURE -> {
                        val tempC = if (s.tempUnit == TempUnit.F) (input - 32.0) * 5.0 / 9.0 else input
                        if (tempC < 0.01 || tempC > 311.0) {
                            _state.value = s.copy(error = "Temperature out of range (0.01–311 °C)")
                            return
                        }
                        SteamInterpolator.findByTemperature(points, tempC)
                    }
                    SatInputMode.PRESSURE -> {
                        val pressBar = input * s.pressureUnit.toBar
                        if (pressBar < 0.006 || pressBar > 110.89) {
                            _state.value = s.copy(error = "Pressure out of range (0.006–110.89 bar)")
                            return
                        }
                        SteamInterpolator.findByPressure(tableReader.pointsByPressure, pressBar)
                    }
                }
            }
            else -> null
        }
        _state.value = s.copy(result = result, error = if (result == null) "No data found" else null)
    }

    private fun calcSuperheated(input: Double, s: SteamUiState) {
        val tempC = if (s.tempUnit == TempUnit.F) (input - 32.0) * 5.0 / 9.0 else input
        val pressDisplay = s.secondaryValue.toDoubleOrNull()
        if (pressDisplay == null) {
            _state.value = s.copy(error = "Enter both temperature and pressure")
            return
        }
        if (tempC < 0.01) {
            _state.value = s.copy(error = "Temperature must be above 0 °C")
            return
        }
        if (pressDisplay <= 0) {
            _state.value = s.copy(error = "Pressure must be positive")
            return
        }
        val pressBar = pressDisplay * s.pressureUnit.toBar
        val T_K = tempC + 273.15
        val p_MPa = pressBar / 10.0

        val satPoint = SteamInterpolator.findByPressure(tableReader.pointsByPressure, pressBar)
        val tsatC = satPoint?.temperatureC ?: 0.0
        val isSuperheated = satPoint != null && tempC > tsatC + 0.01

        if (isSuperheated) {
            val props = IAPWSIF97.computeRegion2(T_K, p_MPa)
            if (props != null) {
                _state.value = s.copy(
                    error = null,
                    isSuperheated = true,
                    result = null,
                    superheated = SuperheatedState(
                        temperatureC = tempC,
                        pressureBar = pressBar,
                        v = props.v,
                        h = props.h,
                        s = props.s
                    )
                )
            } else {
                _state.value = s.copy(error = "IAPWS-IF97 calculation failed")
            }
        } else {
            val msg = if (satPoint != null) {
                "Temperature (${"%.1f".format(tempC)} °C) is below saturation temperature (${"%.2f".format(tsatC)} °C at ${pressBar} bar) — not superheated"
            } else {
                "No saturated data found for this pressure"
            }
            _state.value = s.copy(
                error = msg,
                isSuperheated = false,
                result = null,
                superheated = null
            )
        }
    }

    private fun calcQuality() {
        val s = _state.value
        val point = s.result ?: return
        val raw = s.qualityInput.toDoubleOrNull()
        if (raw == null) {
            _state.value = s.copy(qualityError = "Enter a valid enthalpy")
            return
        }
        val hGiven = raw * s.enthalpyUnit.toKjKg
        val qr = QualityCalculator.fromEnthalpy(point, hGiven)
        _state.value = s.copy(
            qualityResult = qr,
            qualityError = if (qr.quality < 0 || qr.quality > 100) "Quality out of bounds" else null
        )
    }
}
