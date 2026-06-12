package com.chemeng.app.ui.flow

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chemeng.app.data.conversion.ConversionUnit
import com.chemeng.app.data.conversion.UnitConverter
import com.chemeng.app.data.fluid.FluidDefaults
import com.chemeng.app.data.fluid.FluidPreset
import com.chemeng.app.data.settings.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.log10

enum class FlowInputMode { VELOCITY, VOLUMETRIC, MASS }
enum class FlowRegime { LAMINAR, TRANSITIONAL, TURBULENT }

data class FittingEntry(
    val name: String,
    val kFactor: Double,
    val quantity: Int = 1
)

val fittingPresets = listOf(
    FittingEntry("90° Elbow (Standard)", 0.75),
    FittingEntry("90° Elbow (Long Radius)", 0.45),
    FittingEntry("45° Elbow", 0.35),
    FittingEntry("Tee (Run)", 0.4),
    FittingEntry("Tee (Branch)", 1.0),
    FittingEntry("Gate Valve (Full Open)", 0.15),
    FittingEntry("Globe Valve (Full Open)", 10.0),
    FittingEntry("Ball Valve (Full Open)", 0.05),
    FittingEntry("Swing Check Valve", 2.0),
    FittingEntry("Pipe Entrance (Sharp)", 0.5),
    FittingEntry("Pipe Entrance (Rounded)", 0.05),
    FittingEntry("Pipe Exit", 1.0),
    FittingEntry("180° Return Bend", 1.5)
)

object FlowUnits {
    val velocityUnits = listOf(
        ConversionUnit("m/s", "m/s", 1.0, isSi = true),
        ConversionUnit("km/h", "km/h", 0.277778),
        ConversionUnit("cm/s", "cm/s", 0.01),
        ConversionUnit("ft/s", "ft/s", 0.3048),
        ConversionUnit("ft/min", "ft/min", 0.00508),
        ConversionUnit("mph", "mph", 0.44704),
        ConversionUnit("knot", "kn", 0.514444)
    )
    val volumetricUnits = listOf(
        ConversionUnit("m\u00b3/s", "m\u00b3/s", 1.0, isSi = true),
        ConversionUnit("L/s", "L/s", 0.001),
        ConversionUnit("L/min", "LPM", 1.6667e-5),
        ConversionUnit("m\u00b3/h", "m\u00b3/h", 0.000277778),
        ConversionUnit("cm\u00b3/h", "cm\u00b3/h", 2.7778e-10),
        ConversionUnit("GPM (US)", "gpm", 6.309e-5),
        ConversionUnit("CFS", "ft\u00b3/s", 0.0283168),
        ConversionUnit("CFM", "ft\u00b3/min", 0.000471947),
        ConversionUnit("bbl/day", "bbl/d", 1.8401e-6)
    )
    val massUnits = listOf(
        ConversionUnit("kg/s", "kg/s", 1.0, isSi = true),
        ConversionUnit("kg/min", "kg/min", 0.0166667),
        ConversionUnit("kg/h", "kg/h", 0.000277778),
        ConversionUnit("g/s", "g/s", 0.001),
        ConversionUnit("lbm/s", "lbm/s", 0.453592),
        ConversionUnit("lbm/h", "lbm/h", 0.000126),
        ConversionUnit("ton/h", "t/h", 0.277778)
    )
    val diameterUnits = listOf(
        ConversionUnit("mm", "mm", 1.0, isSi = true),
        ConversionUnit("cm", "cm", 10.0),
        ConversionUnit("m", "m", 1000.0),
    )
    val baseDiameter = diameterUnits.first()
    val baseVelocity = velocityUnits.first()
    val baseVolumetric = volumetricUnits.first()
    val baseMass = massUnits.first()
}

data class FlowUiState(
    val presets: List<FluidPreset> = FluidDefaults.presets,
    val selectedPresetName: String = FluidDefaults.presets.first().name,
    val customDensity: String = "",
    val customViscosity: String = "",
    val pipeDiameter: String = "",
    val pipeLength: String = "",
    val pipeRoughness: String = "",
    val inputMode: FlowInputMode = FlowInputMode.VELOCITY,
    val velocity: String = "",
    val volumetricFlow: String = "",
    val massFlow: String = "",
    val reynoldsNumber: String = "",
    val frictionFactor: String = "",
    val pressureDrop: String = "",
    val flowRegime: FlowRegime? = null,
    val fittings: List<FittingEntry> = emptyList(),
    val headLoss: String = "",
    val derivedVelocity: String = "",
    val derivedVolFlow: String = "",
    val derivedMassFlow: String = "",
    val diameterUnit: ConversionUnit = FlowUnits.baseDiameter,
    val velocityUnit: ConversionUnit = FlowUnits.baseVelocity,
    val volumetricUnit: ConversionUnit = FlowUnits.baseVolumetric,
    val massUnit: ConversionUnit = FlowUnits.baseMass,
    val derivedVelocityUnit: ConversionUnit = FlowUnits.baseVelocity,
    val derivedVolumetricUnit: ConversionUnit = FlowUnits.baseVolumetric,
    val derivedMassUnit: ConversionUnit = FlowUnits.baseMass
)

class FlowViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(FlowUiState())
    val state: StateFlow<FlowUiState> = _state.asStateFlow()

    private val preferences = UserPreferences(application)
    private val _useScientificNotation = MutableStateFlow(false)
    private val _decimalPlaces = MutableStateFlow(4)

    init {
        viewModelScope.launch {
            preferences.isSiUnits.first()
        }
        viewModelScope.launch {
            preferences.useScientificNotation.collect { sci ->
                _useScientificNotation.value = sci
                recalculate()
            }
        }
        viewModelScope.launch {
            preferences.decimalPlaces.collect { dec ->
                _decimalPlaces.value = dec
                recalculate()
            }
        }
    }

    fun selectPreset(preset: FluidPreset) {
        _state.value = _state.value.copy(
            selectedPresetName = preset.name,
            customDensity = if (preset.name == "Custom") preset.density.takeIf { it > 0 }?.toString() ?: "" else "",
            customViscosity = if (preset.name == "Custom") preset.viscosity.takeIf { it > 0 }?.toString() ?: "" else ""
        )
        recalculate()
    }

    fun setCustomDensity(value: String) {
        _state.value = _state.value.copy(customDensity = value)
        recalculate()
    }

    fun setCustomViscosity(value: String) {
        _state.value = _state.value.copy(customViscosity = value)
        recalculate()
    }

    fun setPipeDiameter(value: String) {
        _state.value = _state.value.copy(pipeDiameter = value)
        recalculate()
    }

    fun setPipeLength(value: String) {
        _state.value = _state.value.copy(pipeLength = value)
        recalculate()
    }

    fun setPipeRoughness(value: String) {
        _state.value = _state.value.copy(pipeRoughness = value)
        recalculate()
    }

    fun addFitting(fitting: FittingEntry) {
        _state.value = _state.value.copy(
            fittings = _state.value.fittings + fitting
        )
        calcHeadLoss()
    }

    fun removeFitting(index: Int) {
        val updated = _state.value.fittings.toMutableList()
        if (index in updated.indices) {
            updated.removeAt(index)
            _state.value = _state.value.copy(fittings = updated)
            calcHeadLoss()
        }
    }

    fun updateFittingQuantity(index: Int, quantity: Int) {
        val updated = _state.value.fittings.toMutableList()
        if (index in updated.indices && quantity > 0) {
            updated[index] = updated[index].copy(quantity = quantity)
            _state.value = _state.value.copy(fittings = updated)
            calcHeadLoss()
        }
    }

    fun setInputMode(mode: FlowInputMode) {
        _state.value = _state.value.copy(
            inputMode = mode,
            velocity = "",
            volumetricFlow = "",
            massFlow = "",
            reynoldsNumber = "",
            frictionFactor = "",
            pressureDrop = "",
            flowRegime = null,
            derivedVelocity = "",
            derivedVolFlow = "",
            derivedMassFlow = ""
        )
    }

    fun setVelocityUnit(unit: ConversionUnit) {
        _state.value = _state.value.copy(velocityUnit = unit)
        recalculate()
    }

    fun setVolumetricUnit(unit: ConversionUnit) {
        _state.value = _state.value.copy(volumetricUnit = unit)
        recalculate()
    }

    fun setMassUnit(unit: ConversionUnit) {
        _state.value = _state.value.copy(massUnit = unit)
        recalculate()
    }

    fun setDiameterUnit(unit: ConversionUnit) {
        _state.value = _state.value.copy(diameterUnit = unit)
        recalculate()
    }

    fun setDerivedVelocityUnit(unit: ConversionUnit) {
        _state.value = _state.value.copy(derivedVelocityUnit = unit)
        recalculate()
    }

    fun setDerivedVolumetricUnit(unit: ConversionUnit) {
        _state.value = _state.value.copy(derivedVolumetricUnit = unit)
        recalculate()
    }

    fun setDerivedMassUnit(unit: ConversionUnit) {
        _state.value = _state.value.copy(derivedMassUnit = unit)
        recalculate()
    }

    fun setVelocity(value: String) {
        _state.value = _state.value.copy(velocity = value)
        deriveFromVelocity()
    }

    fun setVolumetricFlow(value: String) {
        _state.value = _state.value.copy(volumetricFlow = value)
        deriveFromVolumetric()
    }

    fun setMassFlow(value: String) {
        _state.value = _state.value.copy(massFlow = value)
        deriveFromMass()
    }

    private fun deriveFromVelocity() {
        val s = _state.value
        val v = toBase(s.velocity, s.velocityUnit) ?: return
        val Dm = getDiameterM(s) ?: return
        val rho = getDensity(s)
        val A = PI * Dm * Dm / 4.0
        val Q = v * A
        val mDot = Q * rho
        _state.value = s.copy(
            volumetricFlow = fromBaseVol(Q, s.volumetricUnit),
            massFlow = fromBaseMass(mDot, s.massUnit),
            derivedVelocity = fromBase(v, s.derivedVelocityUnit),
            derivedVolFlow = fromBaseVol(Q, s.derivedVolumetricUnit),
            derivedMassFlow = fromBaseMass(mDot, s.derivedMassUnit)
        )
        calcRe()
    }

    private fun deriveFromVolumetric() {
        val s = _state.value
        val Q = toBaseVol(s.volumetricFlow, s.volumetricUnit) ?: return
        val Dm = getDiameterM(s) ?: return
        val rho = getDensity(s)
        val A = PI * Dm * Dm / 4.0
        val v = if (A > 0) Q / A else 0.0
        val mDot = Q * rho
        _state.value = s.copy(
            velocity = fromBase(v, s.velocityUnit),
            massFlow = fromBaseMass(mDot, s.massUnit),
            derivedVelocity = fromBase(v, s.derivedVelocityUnit),
            derivedVolFlow = fromBaseVol(Q, s.derivedVolumetricUnit),
            derivedMassFlow = fromBaseMass(mDot, s.derivedMassUnit)
        )
        calcRe()
    }

    private fun deriveFromMass() {
        val s = _state.value
        val mDot = toBaseMass(s.massFlow, s.massUnit) ?: return
        val Dm = getDiameterM(s) ?: return
        val rho = getDensity(s)
        val A = PI * Dm * Dm / 4.0
        val Q = if (rho > 0) mDot / rho else 0.0
        val v = if (A > 0) Q / A else 0.0
        _state.value = s.copy(
            velocity = fromBase(v, s.velocityUnit),
            volumetricFlow = fromBaseVol(Q, s.volumetricUnit),
            derivedVelocity = fromBase(v, s.derivedVelocityUnit),
            derivedVolFlow = fromBaseVol(Q, s.derivedVolumetricUnit),
            derivedMassFlow = fromBaseMass(mDot, s.derivedMassUnit)
        )
        calcRe()
    }

    private fun calcFrictionFactor(Re: Double, roughness_m: Double, Dm: Double): Double {
        if (Re <= 0 || Dm <= 0) return 0.0
        val rr = roughness_m / Dm
        return when {
            Re < 2100 -> 64.0 / Re
            Re < 4000 -> {
                val fLam = 64.0 / Re
                val fTurb = colebrook(Re, rr)
                fLam + (Re - 2100) / (4000 - 2100) * (fTurb - fLam)
            }
            else -> colebrook(Re, rr)
        }
    }

    private fun calcHeadLoss() {
        val s = _state.value
        val v = toBase(s.velocity, s.velocityUnit) ?: return
        val Dm = getDiameterM(s) ?: return
        val length = s.pipeLength.toDoubleOrNull() ?: 1.0
        val f = s.frictionFactor.toDoubleOrNull() ?: 0.0
        val sumK = s.fittings.sumOf { it.kFactor * it.quantity }
        val g = 9.81
        val hf = f * (length / Dm) * v * v / (2.0 * g)
        val hm = sumK * v * v / (2.0 * g)
        val ht = hf + hm
        _state.value = s.copy(headLoss = formatSci(ht))
    }

    private fun colebrook(Re: Double, rr: Double): Double {
        var f = 0.02
        repeat(20) {
            val sqrtF = 1.0 / kotlin.math.sqrt(f)
            val lhs = -2.0 * log10(rr / 3.7 + 2.51 / (Re * sqrtF))
            f = 1.0 / (lhs * lhs)
        }
        return f
    }

    private fun calcRe() {
        val s = _state.value
        val v = toBase(s.velocity, s.velocityUnit)
        val Dm = getDiameterM(s)
        if (v == null || Dm == null) {
            _state.value = s.copy(reynoldsNumber = "", frictionFactor = "", pressureDrop = "", flowRegime = null)
            return
        }
        val rho = getDensity(s)
        val mu = getViscosity(s)
        if (mu <= 0 || Dm <= 0) {
            _state.value = s.copy(reynoldsNumber = "", frictionFactor = "", pressureDrop = "", flowRegime = null)
            return
        }
        val Re = rho * v * Dm / mu
        val regime = when {
            Re < 2100 -> FlowRegime.LAMINAR
            Re < 4000 -> FlowRegime.TRANSITIONAL
            else -> FlowRegime.TURBULENT
        }
        val roughnessMm = s.pipeRoughness.toDoubleOrNull() ?: 0.0
        val roughnessM = roughnessMm / 1000.0
        val f = calcFrictionFactor(Re, roughnessM, Dm)
        val length = s.pipeLength.toDoubleOrNull() ?: 1.0
        val dP = if (length > 0 && f > 0) {
            f * (length / Dm) * (rho * v * v / 2.0) / 1e5
        } else null
        _state.value = s.copy(
            reynoldsNumber = formatSci(Re),
            frictionFactor = if (f > 0) "%.6f".format(f) else "",
            pressureDrop = if (dP != null) formatSci(dP) else "",
            flowRegime = regime
        )
        calcHeadLoss()
    }

    private fun recalculate() {
        _state.value = _state.value.copy(reynoldsNumber = "", frictionFactor = "", pressureDrop = "", flowRegime = null, headLoss = "")
        when (_state.value.inputMode) {
            FlowInputMode.VELOCITY -> deriveFromVelocity()
            FlowInputMode.VOLUMETRIC -> deriveFromVolumetric()
            FlowInputMode.MASS -> deriveFromMass()
        }
    }

    private fun getDiameterM(s: FlowUiState): Double? {
        val D = s.pipeDiameter.toDoubleOrNull() ?: return null
        return UnitConverter.convert(D, s.diameterUnit, FlowUnits.baseDiameter) / 1000.0
    }

    private fun toBase(value: String, unit: ConversionUnit): Double? {
        val v = value.toDoubleOrNull() ?: return null
        return UnitConverter.convert(v, unit, FlowUnits.baseVelocity)
    }

    private fun fromBase(value: Double, unit: ConversionUnit): String {
        val converted = UnitConverter.convert(value, FlowUnits.baseVelocity, unit)
        return formatSci(converted)
    }

    private fun toBaseVol(value: String, unit: ConversionUnit): Double? {
        val v = value.toDoubleOrNull() ?: return null
        return UnitConverter.convert(v, unit, FlowUnits.baseVolumetric)
    }

    private fun fromBaseVol(value: Double, unit: ConversionUnit): String {
        val converted = UnitConverter.convert(value, FlowUnits.baseVolumetric, unit)
        return formatSci(converted)
    }

    private fun toBaseMass(value: String, unit: ConversionUnit): Double? {
        val v = value.toDoubleOrNull() ?: return null
        return UnitConverter.convert(v, unit, FlowUnits.baseMass)
    }

    private fun fromBaseMass(value: Double, unit: ConversionUnit): String {
        val converted = UnitConverter.convert(value, FlowUnits.baseMass, unit)
        return formatSci(converted)
    }

    private fun getDensity(s: FlowUiState): Double {
        if (s.selectedPresetName == "Custom") return s.customDensity.toDoubleOrNull() ?: 0.0
        return s.presets.find { it.name == s.selectedPresetName }?.density ?: 0.0
    }

    private fun getViscosity(s: FlowUiState): Double {
        if (s.selectedPresetName == "Custom") return s.customViscosity.toDoubleOrNull() ?: 0.0
        return s.presets.find { it.name == s.selectedPresetName }?.viscosity ?: 0.0
    }

    private fun formatSci(value: Double): String {
        val useSci = _useScientificNotation.value
        val prec = _decimalPlaces.value.coerceIn(0, 6)
        return if (useSci) {
            "%.${prec}e".format(value)
        } else {
            if (value == 0.0) "0"
            else "%.${prec}f".format(value)
        }
    }
}
