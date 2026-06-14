package com.chemeng.app.ui.steam

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chemeng.app.data.settings.UserPreferences
import com.chemeng.app.data.steam.IAPWSIF97
import com.chemeng.app.data.steam.SaturatedPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class SteamCondition(val label: String) {
    COMPRESSED_LIQUID("Compressed Liquid"),
    SUPERHEATED("Superheated Steam"),
    SATURATED("Saturated Steam"),
    SUPERCRITICAL("Supercritical Steam")
}

enum class LastEdited { TEMPERATURE, PRESSURE }

enum class TempUnit { C, F, K }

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
    val isSaturatedEnabled: Boolean = false,
    val lastEdited: LastEdited? = null,
    val tempUnit: TempUnit = TempUnit.C,
    val pressureUnit: PressureUnit = PressureUnit.BAR,
    val isGauge: Boolean = false,
    val temperature: String = "",
    val pressure: String = "",
    val computedTemperatureC: Double? = null,
    val computedPressureBar: Double? = null,
    val saturatedResult: SaturatedPoint? = null,
    val regionResult: IAPWSIF97.SteamProperties? = null,
    val condition: SteamCondition? = null,
    val error: String? = null,
    val enthalpyUnit: EnthalpyUnit = EnthalpyUnit.KJ_KG,
    val qualityMode: QualityMode = QualityMode.ENTHALPY,
    val qualityInput: String = "",
    val qualityResult: QualityResult? = null,
    val qualityError: String? = null,
    val precision: Int = 4,
    val useScientificNotation: Boolean = false
)

class SteamViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(SteamUiState())
    val state: StateFlow<SteamUiState> = _state.asStateFlow()

    private val preferences = UserPreferences(application)

    fun tempUnitLabel(unit: TempUnit): String = when (unit) {
        TempUnit.C -> "\u00b0C"
        TempUnit.F -> "\u00b0F"
        TempUnit.K -> "K"
    }

    init {
        viewModelScope.launch {
            val unitIdx = preferences.tempUnit.first()
            val unit = TempUnit.entries.getOrElse(unitIdx) { TempUnit.C }
            _state.value = _state.value.copy(tempUnit = unit)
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

    private fun convertTemp(value: Double, from: TempUnit, to: TempUnit): Double = when (from) {
        TempUnit.C -> when (to) {
            TempUnit.C -> value
            TempUnit.F -> value * 9.0 / 5.0 + 32.0
            TempUnit.K -> value + 273.15
        }
        TempUnit.F -> when (to) {
            TempUnit.C -> (value - 32.0) * 5.0 / 9.0
            TempUnit.F -> value
            TempUnit.K -> (value - 32.0) * 5.0 / 9.0 + 273.15
        }
        TempUnit.K -> when (to) {
            TempUnit.C -> value - 273.15
            TempUnit.F -> (value - 273.15) * 9.0 / 5.0 + 32.0
            TempUnit.K -> value
        }
    }

    private fun toCelsius(value: Double, unit: TempUnit): Double = when (unit) {
        TempUnit.C -> value
        TempUnit.F -> (value - 32.0) * 5.0 / 9.0
        TempUnit.K -> value - 273.15
    }

    fun setTemperature(value: String) {
        val s = _state.value
        _state.value = s.copy(
            temperature = value,
            lastEdited = if (s.isSaturatedEnabled) LastEdited.TEMPERATURE else null,
            error = null,
            saturatedResult = null,
            regionResult = null,
            condition = null,
            qualityResult = null,
            qualityError = null,
            computedTemperatureC = null,
            computedPressureBar = null
        )
        if (value.isNotEmpty()) calculate()
    }

    fun setPressure(value: String) {
        val s = _state.value
        _state.value = s.copy(
            pressure = value,
            lastEdited = if (s.isSaturatedEnabled) LastEdited.PRESSURE else null,
            error = null,
            saturatedResult = null,
            regionResult = null,
            condition = null,
            qualityResult = null,
            qualityError = null,
            computedTemperatureC = null,
            computedPressureBar = null
        )
        if (value.isNotEmpty()) calculate()
    }

    fun setSaturatedEnabled(enabled: Boolean) {
        val s = _state.value
        val newTemp = s.temperature
        val newPress = s.pressure
        val lastEdit = if (enabled) {
            when {
                newTemp.isNotEmpty() && newPress.isEmpty() -> LastEdited.TEMPERATURE
                newPress.isNotEmpty() && newTemp.isEmpty() -> LastEdited.PRESSURE
                newTemp.isNotEmpty() && newPress.isNotEmpty() -> {
                    val anyInput = s.computedTemperatureC != null || s.computedPressureBar != null
                    if (anyInput) s.lastEdited
                    else if (s.lastEdited != null) s.lastEdited
                    else LastEdited.TEMPERATURE
                }
                else -> null
            }
        } else {
            null
        }
        _state.value = s.copy(
            isSaturatedEnabled = enabled,
            lastEdited = lastEdit,
            computedTemperatureC = null,
            computedPressureBar = null,
            saturatedResult = null,
            regionResult = null,
            condition = null,
            error = null,
            qualityResult = null,
            qualityError = null
        )
        if (enabled && lastEdit != null) calculate()
        else if (!enabled && newTemp.isNotEmpty() && newPress.isNotEmpty()) calculate()
    }

    fun setTempUnit(unit: TempUnit) {
        val s = _state.value
        if (unit == s.tempUnit) return
        val converted = s.temperature.toDoubleOrNull()?.let { v ->
            "%.2f".format(convertTemp(v, s.tempUnit, unit))
        } ?: ""
        _state.value = s.copy(tempUnit = unit, temperature = converted)
        viewModelScope.launch { preferences.setTempUnit(unit.ordinal) }
        if (converted.isNotEmpty()) calculate()
    }

    fun setPressureUnit(unit: PressureUnit, gauge: Boolean) {
        val s = _state.value
        val factor = s.pressureUnit.toBar / unit.toBar
        val converted = s.pressure.toDoubleOrNull()?.let { "%.4f".format(it * factor) } ?: ""
        _state.value = s.copy(pressureUnit = unit, pressure = converted, isGauge = gauge)
        if (converted.isNotEmpty()) calculate()
    }

    fun toggleGauge() {
        _state.value = _state.value.copy(isGauge = !_state.value.isGauge)
    }

    fun setQualityInput(value: String) {
        _state.value = _state.value.copy(qualityInput = value, qualityResult = null, qualityError = null)
        if (value.isNotEmpty() && _state.value.saturatedResult != null) calcQuality()
    }

    fun setEnthalpyUnit(unit: EnthalpyUnit) {
        _state.value = _state.value.copy(enthalpyUnit = unit)
        if (_state.value.qualityInput.isNotEmpty() && _state.value.saturatedResult != null) calcQuality()
    }

    fun setQualityMode(mode: QualityMode) {
        _state.value = _state.value.copy(qualityMode = mode, qualityInput = "", qualityResult = null, qualityError = null)
    }

    private fun calculate() {
        val s = _state.value
        if (s.isSaturatedEnabled) {
            calcSaturated(s)
        } else {
            calcAuto(s)
        }
    }

    private fun calcSaturated(s: SteamUiState) {
        when (s.lastEdited) {
            LastEdited.TEMPERATURE -> {
                val tempInput = s.temperature.toDoubleOrNull() ?: run {
                    _state.value = s.copy(error = "Enter a valid temperature")
                    return
                }
                val tempC = toCelsius(tempInput, s.tempUnit)
                if (tempC < 0.01 || tempC > 350.0) {
                    _state.value = s.copy(error = "Temperature out of range (0.01–350 °C)")
                    return
                }
                val sat = IAPWSIF97.saturationAtTemperature(tempC + 273.15)
                if (sat == null) {
                    _state.value = s.copy(error = "Saturation calculation failed")
                    return
                }
                _state.value = s.copy(
                    saturatedResult = sat.toSaturatedPoint(),
                    condition = SteamCondition.SATURATED,
                    computedPressureBar = sat.pressureBar,
                    error = null
                )
            }
            LastEdited.PRESSURE -> {
                val pressInput = s.pressure.toDoubleOrNull() ?: run {
                    _state.value = s.copy(error = "Enter a valid pressure")
                    return
                }
                val pressBar = pressInput * s.pressureUnit.toBar
                if (pressBar < 0.006117 || pressBar > 165.29) {
                    _state.value = s.copy(error = "Pressure out of range (0.006117–165.29 bar)")
                    return
                }
                val pMPa = pressBar / 10.0
                val sat = IAPWSIF97.saturationAtPressure(pMPa)
                if (sat == null) {
                    _state.value = s.copy(error = "Saturation calculation failed")
                    return
                }
                _state.value = s.copy(
                    saturatedResult = sat.toSaturatedPoint(),
                    condition = SteamCondition.SATURATED,
                    computedTemperatureC = sat.temperatureC,
                    error = null
                )
            }
            null -> { /* no input yet */ }
        }
    }

    private fun calcAuto(s: SteamUiState) {
        val tempInput = s.temperature.toDoubleOrNull()
        val pressInput = s.pressure.toDoubleOrNull()
        if (tempInput == null || pressInput == null) {
            _state.value = s.copy(error = "Enter both temperature and pressure")
            return
        }
        val tempC = toCelsius(tempInput, s.tempUnit)
        if (tempC < 0.01 || tempC > 2000.0) {
            _state.value = s.copy(error = "Temperature out of range (0.01–2000 °C)")
            return
        }
        val pressBar = pressInput * s.pressureUnit.toBar
        val maxBar = if (tempC <= 800.0) 1000.0 else 500.0
        if (pressBar <= 0 || pressBar > maxBar) {
            _state.value = s.copy(error = "Pressure out of range (0–${maxBar.toInt()} bar)")
            return
        }
        val pMPa = pressBar / 10.0
        val T_K = tempC + 273.15

        // Detect the critical point (647.096 K, 22.064 MPa) — treat as SUPERCRITICAL
        if (abs(T_K - 647.096) < 0.01 && abs(pMPa - 22.064) < 0.001) {
            assignRegion2(T_K, pMPa, SteamCondition.SUPERCRITICAL)
            return
        }

        if (pMPa > 22.064) {
            // Supercritical pressure
            when {
                T_K <= 623.15 -> assignRegion1(T_K, pMPa)
                T_K > 863.15 -> assignRegion2(T_K, pMPa)
                else -> {
                    // 623.15 < T_K <= 863.15 — check B23 boundary
                    val pB23 = IAPWSIF97.pB23(T_K)
                    if (pB23.isNaN()) {
                        _state.value = s.copy(error = "B23 boundary calculation failed")
                        return
                    }
                    if (pMPa <= pB23) {
                        assignRegion2(T_K, pMPa)
                    } else {
                        _state.value = s.copy(error = "Region 3 (critical region) not yet implemented — try a lower pressure or higher temperature")
                    }
                }
            }
            return
        }

        // Subcritical pressure
        if (T_K > 647.096) {
            // Above critical temperature
            if (T_K > 863.15) {
                assignRegion2(T_K, pMPa)
            } else {
                val pB23 = IAPWSIF97.pB23(T_K)
                if (pB23.isNaN()) {
                    _state.value = s.copy(error = "B23 boundary calculation failed at T=${"%.1f".format(T_K)} K")
                    return
                }
                if (pMPa <= pB23) {
                    assignRegion2(T_K, pMPa)
                } else {
                    _state.value = s.copy(error = "Region 3 (critical region) not yet implemented — try a lower pressure")
                }
            }
            return
        }

        // Below critical temperature — use saturation curve
        val tsatK = IAPWSIF97.saturationTemperature(pMPa)
        if (tsatK.isNaN()) {
            _state.value = s.copy(error = "Saturation temperature calculation failed")
            return
        }

        when {
            abs(T_K - tsatK) < 0.01 -> {
                val sat = IAPWSIF97.saturationAtTemperature(T_K)
                if (sat != null) {
                    _state.value = s.copy(saturatedResult = sat.toSaturatedPoint(), condition = SteamCondition.SATURATED, error = null)
                } else {
                    _state.value = s.copy(error = "Saturation calculation failed")
                }
            }
            T_K > tsatK -> {
                // Above saturation
                if (T_K <= 623.15) {
                    assignRegion2(T_K, pMPa)
                } else {
                    // 623.15 < T_K < 647.096
                    val pB23 = IAPWSIF97.pB23(T_K)
                    if (pB23.isNaN()) {
                        _state.value = s.copy(error = "B23 boundary calculation failed")
                        return
                    }
                    if (pMPa <= pB23) {
                        assignRegion2(T_K, pMPa)
                    } else {
                        _state.value = s.copy(error = "Region 3 (critical region) not yet implemented — try a lower pressure")
                    }
                }
            }
            else -> {
                // Below saturation
                if (T_K <= 623.15) {
                    assignRegion1(T_K, pMPa)
                } else {
                    _state.value = s.copy(error = "Region 3 (critical region) not yet implemented — try a lower temperature or higher pressure")
                }
            }
        }
    }

    private fun assignRegion1(T_K: Double, pMPa: Double) {
        val props = IAPWSIF97.computeRegion1(T_K, pMPa)
        if (props != null) {
            _state.value = _state.value.copy(regionResult = props, condition = SteamCondition.COMPRESSED_LIQUID, error = null)
        } else {
            _state.value = _state.value.copy(error = "Region 1 calculation failed")
        }
    }

    private fun assignRegion2(T_K: Double, pMPa: Double, condition: SteamCondition = SteamCondition.SUPERHEATED) {
        val props = IAPWSIF97.computeRegion2(T_K, pMPa)
        if (props != null) {
            _state.value = _state.value.copy(regionResult = props, condition = condition, error = null)
        } else {
            _state.value = _state.value.copy(error = "Region 2 calculation failed")
        }
    }

    private fun calcQuality() {
        val s = _state.value
        val point = s.saturatedResult ?: return
        val raw = s.qualityInput.toDoubleOrNull()
        if (raw == null) {
            _state.value = s.copy(qualityError = "Enter a valid value")
            return
        }
        val qr = when (s.qualityMode) {
            QualityMode.ENTHALPY -> {
                val hGiven = raw * s.enthalpyUnit.toKjKg
                QualityCalculator.fromEnthalpy(point, hGiven)
            }
            QualityMode.FRACTION -> {
                QualityCalculator.fromQuality(point, raw)
            }
            QualityMode.ENTROPY -> {
                val sGiven = raw * s.enthalpyUnit.toKjKg
                QualityCalculator.fromEntropy(point, sGiven)
            }
        }
        _state.value = s.copy(
            qualityResult = qr,
            qualityError = if (qr.quality < 0 || qr.quality > 100) "Quality out of bounds" else null
        )
    }
}
