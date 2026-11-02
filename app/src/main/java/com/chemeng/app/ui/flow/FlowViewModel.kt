package com.chemeng.app.ui.flow

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chemeng.app.data.conversion.ConversionUnit
import com.chemeng.app.data.conversion.UnitConverter
import com.chemeng.app.data.flow.Colebrook
import com.chemeng.app.data.flow.CompressorFormulas
import com.chemeng.app.data.flow.PumpFormulas
import com.chemeng.app.data.flow.ValveFormulas
import com.chemeng.app.data.flow.ValvePresets
import com.chemeng.app.data.fluid.FluidDefaults
import com.chemeng.app.data.fluid.FluidPreset
import com.chemeng.app.data.settings.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.PI
import kotlin.math.pow

enum class FlowInputMode { VELOCITY, VOLUMETRIC, MASS }
enum class FlowSubMode { PIPE, PUMP, VALVES }
enum class FlowRegime { LAMINAR, TRANSITIONAL, TURBULENT }
enum class PumpMedium { PUMP, COMPRESSOR }
enum class FlowMedium { LIQUID, GAS, TWO_PHASE }
enum class ValveInputMode { K_FACTOR, CV }

data class FittingEntry(
    val name: String,
    val kFactor: Double,
    val quantity: Int = 1
)

object FlowUnits {
    val velocityUnits = listOf(
        ConversionUnit("m/s", "m/s", 1.0, isSi = true),
        ConversionUnit("km/h", "km/h", 0.277778),
        ConversionUnit("ft/s", "ft/s", 0.3048),
        ConversionUnit("ft/h", "ft/h", 0.3048 / 3600.0),
        ConversionUnit("mph", "mph", 0.44704)
    )
    val volumetricUnits = listOf(
        ConversionUnit("m\u00b3/s", "m\u00b3/s", 1.0, isSi = true),
        ConversionUnit("L/s", "L/s", 0.001),
        ConversionUnit("L/min", "LPM", 1.6667e-5),
        ConversionUnit("m\u00b3/h", "m\u00b3/h", 0.000277778),
        ConversionUnit("CFM", "ft\u00b3/min", 0.000471947),
        ConversionUnit("GPM", "gpm", 6.309e-5)
    )
    val gasVolumetricUnits = listOf(
        ConversionUnit("Sm\u00b3/h", "Sm\u00b3/h", 0.000277778),
        ConversionUnit("Sm\u00b3/min", "Sm\u00b3/min", 0.0166667),
        ConversionUnit("kL/h", "kL/h", 0.000277778),
        ConversionUnit("SCFM", "SCFM", 0.000471947)
    )
    val massUnits = listOf(
        ConversionUnit("kg/s", "kg/s", 1.0, isSi = true),
        ConversionUnit("kg/min", "kg/min", 0.0166667),
        ConversionUnit("kg/h", "kg/h", 0.000277778),
        ConversionUnit("tonne/h", "t/h", 0.277778),
        ConversionUnit("lbm/s", "lbm/s", 0.453592),
        ConversionUnit("lbm/h", "lbm/h", 0.000126)
    )
    val diameterUnits = listOf(
        ConversionUnit("mm", "mm", 1.0, isSi = true),
        ConversionUnit("m", "m", 1000.0),
        ConversionUnit("in", "in", 25.4),
        ConversionUnit("ft", "ft", 304.8),
    )
    val baseDiameter = diameterUnits.first()
    val baseVelocity = velocityUnits.first()
    val baseVolumetric = volumetricUnits.first()
    val baseGasVolumetric = gasVolumetricUnits.first()
    val baseMass = massUnits.first()
}

data class FlowUiState(
    val presets: List<FluidPreset> = FluidDefaults.liquidPresets,
    val selectedPresetName: String = FluidDefaults.liquidPresets.first().name,
    val customDensity: String = "",
    val customViscosity: String = "",
    val flowMedium: FlowMedium = FlowMedium.LIQUID,
    val pipeDiameter: String = "",
    val pipeLength: String = "",
    val pipeLengthFt: String = "",
    val pipeRoughness: String = "",
    val roughnessPresetName: String = "Carbon steel (new)",
    val pipeNominalSize: String = "",
    val pipeSchedule: String = "40",
    val useSchedule: Boolean = false,
    val headLossPer100m: String = "",
    val headLossPer100ft: String = "",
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
    val derivedMassUnit: ConversionUnit = FlowUnits.baseMass,
    val gasInletPressure: String = "",
    val gasInletPressureUnit: ConversionUnit = ConversionUnit("bar", "bar", 1.0, isSi = true),
    val gasOutletPressure: String = "",
    val gasChokedFlag: String = "",
    val gasMachExit: String = "",
    val gasExpansionY: String = "",
    val gasMassResult: String = "",
    val gasGammaOverride: String = "",
    val gasZOverride: String = "",
    val gasTempOverride: String = "",
    val tpQuality: String = "",
    val tpLiquidPresetName: String = FluidDefaults.liquidPresets.first().name,
    val tpGasPresetName: String = FluidDefaults.gasPresets.first().name,
    val tpCustomLiquidDensity: String = "",
    val tpCustomLiquidViscosity: String = "",
    val tpCustomGasDensity: String = "",
    val tpCustomGasViscosity: String = "",
    val tpLiquidOnlyDP: String = "",
    val tpGasOnlyDP: String = "",
    val tpTwoPhaseDP: String = "",
    val tpChisholmC: String = "",
    val tpLiquidRe: String = "",
    val tpGasRe: String = "",
    val tpRegimeLabel: String = "",
    val tpTwoPhaseMultiplier: String = "",
    val customPresets: List<FluidPreset> = emptyList(),
    val customFluidSaveName: String = ""
)

data class PumpUiState(
    val medium: PumpMedium = PumpMedium.PUMP,
    val flowRate: String = "",
    val flowRateUnit: ConversionUnit = FlowUnits.baseVolumetric,
    val totalHead: String = "",
    val headUnit: ConversionUnit = PumpUnits.baseHead,
    val efficiency: String = "75",
    val selectedPresetName: String = FluidDefaults.presets.first().name,
    val customDensity: String = "",
    val customViscosity: String = "",
    val suctionElevation: String = "",
    val suctionFrictionLoss: String = "",
    val vaporPressure: String = "",
    val vaporPressureUnit: ConversionUnit = PumpUnits.basePress,
    val atmosphericPressure: String = "1.01325",
    val hydraulicPower: String = "",
    val shaftPower: String = "",
    val npsha: String = "",
    val cmpSelectedPresetName: String = FluidDefaults.gasPresets.first().name,
    val cmpFlowRate: String = "",
    val cmpFlowUnit: ConversionUnit = FlowUnits.baseVolumetric,
    val inletPressure: String = "",
    val outletPressure: String = "",
    val pressureUnit: ConversionUnit = PumpUnits.basePress,
    val inletTemperature: String = "",
    val tempUnit: ConversionUnit = PumpUnits.baseTemp,
    val gamma: String = "1.4",
    val compressibilityZ: String = "1.0",
    val isentropicEff: String = "85",
    val dischargeTemperature: String = "",
    val compressorPower: String = "",
    val error: String? = null
)

object ValveCvUnits {
    val cv = ConversionUnit("Cv", "Cv (US)", 1.0, isSi = false)
    val kv = ConversionUnit("Kv", "Kv (SI)", 1.0 / 0.865, isSi = true) // Kv→Cv factor
    val options = listOf(cv, kv)
}

data class ValveUiState(
    val inputMode: ValveInputMode = ValveInputMode.K_FACTOR,
    val isGas: Boolean = false,
    val selectedValvePresetName: String? = null,
    val directK: String = "",
    val directCv: String = "",
    val valveCvUnit: ConversionUnit = ValveCvUnits.cv,
    val volumetricFlow: String = "",
    val flowUnit: ConversionUnit = FlowUnits.baseVolumetric,
    val density: String = "",
    val viscosity: String = "",
    val pipeDiameter: String = "",
    val diameterUnit: ConversionUnit = FlowUnits.baseDiameter,
    val sg: String = "1.0",
    val upstreamPressure: String = "",
    val pressUnit: ConversionUnit = PumpUnits.basePress,
    val deltaP: String = "",
    val reynolds: String = "",
    val regime: String = "",
    val effectiveK: String = "",
    val warning: String? = null,
    val error: String? = null
)

object PumpUnits {
    val headUnits = listOf(
        ConversionUnit("m", "m", 1.0, isSi = true),
        ConversionUnit("ft", "ft", 0.3048)
    )
    val baseHead = headUnits.first()
    val pressUnits = listOf(
        ConversionUnit("bar", "bar", 1.0, isSi = true),
        ConversionUnit("kPa", "kPa", 0.01),
        ConversionUnit("psi", "psi", 0.0689476)
    )
    val basePress = pressUnits.first()
    val tempUnits = listOf(
        ConversionUnit("\u00b0C", "\u00b0C", 1.0, offset = 0.0, isSi = true),
        ConversionUnit("\u00b0F", "\u00b0F", 0.555556, offset = -32.0),
        ConversionUnit("K", "K", 1.0, offset = -273.15)
    )
    val baseTemp = tempUnits.first()
}

class FlowViewModel(application: Application) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(FlowUiState())
    val state: StateFlow<FlowUiState> = _state.asStateFlow()

    private val _pumpState = MutableStateFlow(PumpUiState())
    val pumpState: StateFlow<PumpUiState> = _pumpState.asStateFlow()

    private val _valveState = MutableStateFlow(ValveUiState())
    val valveState: StateFlow<ValveUiState> = _valveState.asStateFlow()

    private val preferences = UserPreferences(application)
    private val _useScientificNotation = MutableStateFlow(false)
    private val _decimalPlaces = MutableStateFlow(4)

    private val prefs = application.getSharedPreferences("chemeng_flow", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    init {
        val saved = prefs.getString("custom_fluids_presets", null)
        if (saved != null) {
            try {
                val loaded: List<FluidPreset> = json.decodeFromString(saved)
                _state.value = _state.value.copy(customPresets = loaded, presets = combinedPresets(_state.value.flowMedium, loaded))
            } catch (_: Exception) {}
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

    // --- Sizing setters ---

    fun setPumpFlowRate(value: String) { _pumpState.value = _pumpState.value.copy(flowRate = value); calcPump() }
    fun setPumpFlowRateUnit(unit: ConversionUnit) { _pumpState.value = _pumpState.value.copy(flowRateUnit = unit); calcPump() }
    fun setPumpTotalHead(value: String) { _pumpState.value = _pumpState.value.copy(totalHead = value); calcPump() }
    fun setPumpHeadUnit(unit: ConversionUnit) { _pumpState.value = _pumpState.value.copy(headUnit = unit); calcPump() }
    fun setPumpEfficiency(value: String) { _pumpState.value = _pumpState.value.copy(efficiency = value); calcPump() }

    fun setPumpPreset(preset: FluidPreset) {
        _pumpState.value = _pumpState.value.copy(
            selectedPresetName = preset.name,
            customDensity = if (preset.name == "Custom") preset.density.takeIf { it > 0 }?.toString() ?: "" else "",
            customViscosity = if (preset.name == "Custom") preset.viscosity.takeIf { it > 0 }?.toString() ?: "" else "",
            vaporPressure = ""
        )
        calcPump()
    }

    fun setCmpPreset(preset: FluidPreset) {
        _pumpState.value = _pumpState.value.copy(
            cmpSelectedPresetName = preset.name,
            gamma = preset.gamma?.toString() ?: _pumpState.value.gamma,
            compressibilityZ = preset.zFactor?.toString() ?: _pumpState.value.compressibilityZ
        )
        calcCompressor()
    }

    fun setPumpCustomDensity(value: String) { _pumpState.value = _pumpState.value.copy(customDensity = value); calcPump() }
    fun setSuctionElevation(value: String) { _pumpState.value = _pumpState.value.copy(suctionElevation = value); calcPump() }
    fun setSuctionFrictionLoss(value: String) { _pumpState.value = _pumpState.value.copy(suctionFrictionLoss = value); calcPump() }
    fun setVaporPressure(value: String) { _pumpState.value = _pumpState.value.copy(vaporPressure = value); calcPump() }
    fun setVaporPressureUnit(unit: ConversionUnit) { _pumpState.value = _pumpState.value.copy(vaporPressureUnit = unit); calcPump() }
    fun setAtmosphericPressure(value: String) { _pumpState.value = _pumpState.value.copy(atmosphericPressure = value); calcPump() }
    fun setPumpMedium(m: PumpMedium) { _pumpState.value = _pumpState.value.copy(medium = m); if (m == PumpMedium.PUMP) calcPump() else calcCompressor() }
    fun setCmpFlowRate(v: String) { _pumpState.value = _pumpState.value.copy(cmpFlowRate = v); calcCompressor() }
    fun setCmpFlowUnit(u: ConversionUnit) { _pumpState.value = _pumpState.value.copy(cmpFlowUnit = u); calcCompressor() }
    fun setInletPressure(v: String) { _pumpState.value = _pumpState.value.copy(inletPressure = v); calcCompressor() }
    fun setOutletPressure(v: String) { _pumpState.value = _pumpState.value.copy(outletPressure = v); calcCompressor() }
    fun setInletTemperature(v: String) { _pumpState.value = _pumpState.value.copy(inletTemperature = v); calcCompressor() }
    fun setCmpTempUnit(u: ConversionUnit) { _pumpState.value = _pumpState.value.copy(tempUnit = u); calcCompressor() }
    fun setGamma(v: String) { _pumpState.value = _pumpState.value.copy(gamma = v); calcCompressor() }
    fun setCompressibilityZ(v: String) { _pumpState.value = _pumpState.value.copy(compressibilityZ = v); calcCompressor() }
    fun setIsentropicEff(v: String) { _pumpState.value = _pumpState.value.copy(isentropicEff = v); calcCompressor() }

    // --- Valve setters ---

    fun setValveInputMode(m: ValveInputMode) { _valveState.value = _valveState.value.copy(inputMode = m); calcValveDP() }
    fun setValveMedium(gas: Boolean) { _valveState.value = _valveState.value.copy(isGas = gas); carryOverFromPipeFlow(); calcValveDP() }
    fun setValvePreset(name: String) {
        val p = ValvePresets.valves.find { it.name == name }
        _valveState.value = _valveState.value.copy(
            selectedValvePresetName = name,
            directK = if (p != null && _valveState.value.inputMode == ValveInputMode.K_FACTOR) p.baseK.toString() else _valveState.value.directK,
            directCv = if (p != null && _valveState.value.inputMode == ValveInputMode.CV && p.typicalCv != null) p.typicalCv.toString() else _valveState.value.directCv
        )
        calcValveDP()
    }
    fun setValveDirectK(v: String) { _valveState.value = _valveState.value.copy(directK = v); calcValveDP() }
    fun setValveDirectCv(v: String) { _valveState.value = _valveState.value.copy(directCv = v); calcValveDP() }
    fun setValveFlowRate(v: String) { _valveState.value = _valveState.value.copy(volumetricFlow = v); calcValveDP() }
    fun setValveFlowUnit(u: ConversionUnit) { _valveState.value = _valveState.value.copy(flowUnit = u); calcValveDP() }
    fun setValveDensity(v: String) { _valveState.value = _valveState.value.copy(density = v); calcValveDP() }
    fun setValveViscosity(v: String) { _valveState.value = _valveState.value.copy(viscosity = v); calcValveDP() }
    fun setValveDiameter(v: String) { _valveState.value = _valveState.value.copy(pipeDiameter = v); calcValveDP() }
    fun setValveDiameterUnit(u: ConversionUnit) { _valveState.value = _valveState.value.copy(diameterUnit = u); calcValveDP() }
    fun setValveSg(v: String) { _valveState.value = _valveState.value.copy(sg = v); calcValveDP() }
    fun setValveCvUnit(u: ConversionUnit) { _valveState.value = _valveState.value.copy(valveCvUnit = u); calcValveDP() }
    fun setValveUpstreamPressure(v: String) { _valveState.value = _valveState.value.copy(upstreamPressure = v); calcValveDP() }
    fun setValvePressUnit(u: ConversionUnit) { _valveState.value = _valveState.value.copy(pressUnit = u); calcValveDP() }

    fun carryOverFromPipeFlow() {
        val pipe = _state.value; val v = _valveState.value
        val custom = _state.value.customPresets
        val tpLiquidPresets = if (pipe.flowMedium == FlowMedium.TWO_PHASE) liquidPresetsWithCustom(custom) else FluidDefaults.liquidPresets
        val tpGasPresets = if (pipe.flowMedium == FlowMedium.TWO_PHASE) gasPresetsWithCustom(custom) else FluidDefaults.gasPresets
        val rho = if (pipe.flowMedium == FlowMedium.TWO_PHASE) presetLookup(if (v.isGas) pipe.tpGasPresetName else pipe.tpLiquidPresetName, if (v.isGas) tpGasPresets else tpLiquidPresets, "density", if (v.isGas) pipe.tpCustomGasDensity else pipe.tpCustomLiquidDensity) else if (v.isGas == (pipe.flowMedium == FlowMedium.GAS)) getEffectiveDensity(pipe) else 0.0
        val mu = if (pipe.flowMedium == FlowMedium.TWO_PHASE) presetLookup(if (v.isGas) pipe.tpGasPresetName else pipe.tpLiquidPresetName, if (v.isGas) tpGasPresets else tpLiquidPresets, "viscosity", if (v.isGas) pipe.tpCustomGasViscosity else pipe.tpCustomLiquidViscosity) else if (v.isGas == (pipe.flowMedium == FlowMedium.GAS)) getViscosity(pipe) else 0.0
        val dMm = pipe.pipeDiameter.toDoubleOrNull()?.let { UnitConverter.convert(it, pipe.diameterUnit, FlowUnits.baseDiameter) }
        val flowUnit = if (v.isGas) FlowUnits.gasVolumetricUnits.first() else FlowUnits.volumetricUnits.first()
        val updated = v.copy(density = if (rho > 0) formatSci(rho) else "", viscosity = if (mu > 0) formatSci(mu) else "", pipeDiameter = if (dMm != null) dMm.toString() else pipe.pipeDiameter, diameterUnit = FlowUnits.baseDiameter, volumetricFlow = pipe.volumetricFlow, flowUnit = flowUnit)
        if (updated != v) {
            _valveState.value = updated
        }
    }

    // --- Pipe setters ---

    fun selectPreset(p: FluidPreset) { _state.value = _state.value.copy(selectedPresetName = p.name, customDensity = if (p.name == "Custom") p.density.takeIf { it > 0 }?.toString() ?: "" else "", customViscosity = if (p.name == "Custom") p.viscosity.takeIf { it > 0 }?.toString() ?: "" else ""); recalculate() }
    fun setCustomDensity(v: String) { _state.value = _state.value.copy(customDensity = v); recalculate() }
    fun setCustomViscosity(v: String) { _state.value = _state.value.copy(customViscosity = v); recalculate() }

    fun setFlowMedium(m: FlowMedium) {
        val s = _state.value
        val isGas = s.presets.find { it.name == s.selectedPresetName }?.isGas ?: (s.selectedPresetName == "Custom")
        val newName = when (m) {
            FlowMedium.GAS -> if (isGas) s.selectedPresetName else FluidDefaults.gasPresets.first().name
            else -> if (!isGas) s.selectedPresetName else FluidDefaults.liquidPresets.first().name
        }
        val newPresets = combinedPresets(m, s.customPresets)
        val newVolUnit = if (m == FlowMedium.GAS) FlowUnits.gasVolumetricUnits.first() else FlowUnits.volumetricUnits.first()
        _state.value = s.copy(flowMedium = m, presets = newPresets, selectedPresetName = newName, volumetricUnit = newVolUnit, tpLiquidPresetName = if (s.tpLiquidPresetName.isEmpty()) FluidDefaults.liquidPresets.first().name else s.tpLiquidPresetName, tpGasPresetName = if (s.tpGasPresetName.isEmpty()) FluidDefaults.gasPresets.first().name else s.tpGasPresetName)
        recalculate()
    }

    fun setPipeDiameter(v: String) { _state.value = _state.value.copy(pipeDiameter = v); recalculate() }
    fun setPipeLength(v: String) { _state.value = _state.value.copy(pipeLength = v); recalculate() }
    fun setPipeRoughness(v: String) { _state.value = _state.value.copy(pipeRoughness = v); recalculate() }
    fun addFitting(f: FittingEntry) { _state.value = _state.value.copy(fittings = _state.value.fittings + f); calcHeadLoss() }

    fun removeFitting(i: Int) {
        val list = _state.value.fittings.toMutableList()
        if (i in list.indices) { list.removeAt(i); _state.value = _state.value.copy(fittings = list); calcHeadLoss() }
    }

    fun updateFittingQuantity(i: Int, q: Int) {
        val list = _state.value.fittings.toMutableList()
        if (i in list.indices && q > 0) { list[i] = list[i].copy(quantity = q); _state.value = _state.value.copy(fittings = list); calcHeadLoss() }
    }

    fun setGasInletPressure(v: String) { _state.value = _state.value.copy(gasInletPressure = v); recalculate() }
    fun setGasOutletPressure(v: String) { _state.value = _state.value.copy(gasOutletPressure = v); recalculate() }
    fun setGasGammaOverride(v: String) { _state.value = _state.value.copy(gasGammaOverride = v); recalculate() }
    fun setTpQuality(v: String) { _state.value = _state.value.copy(tpQuality = v); recalculate() }

    fun setTpLiquidPreset(p: FluidPreset) { _state.value = _state.value.copy(tpLiquidPresetName = p.name, tpCustomLiquidDensity = if (p.name == "Custom") p.density.takeIf { it > 0 }?.toString() ?: "" else "", tpCustomLiquidViscosity = if (p.name == "Custom") p.viscosity.takeIf { it > 0 }?.toString() ?: "" else ""); recalculate() }
    fun setTpGasPreset(p: FluidPreset) { _state.value = _state.value.copy(tpGasPresetName = p.name, tpCustomGasDensity = if (p.name == "Custom") p.density.takeIf { it > 0 }?.toString() ?: "" else "", tpCustomGasViscosity = if (p.name == "Custom") p.viscosity.takeIf { it > 0 }?.toString() ?: "" else ""); recalculate() }
    fun setTpCustomLiquidDensity(v: String) { _state.value = _state.value.copy(tpCustomLiquidDensity = v); recalculate() }
    fun setTpCustomLiquidViscosity(v: String) { _state.value = _state.value.copy(tpCustomLiquidViscosity = v); recalculate() }
    fun setTpCustomGasDensity(v: String) { _state.value = _state.value.copy(tpCustomGasDensity = v); recalculate() }
    fun setTpCustomGasViscosity(v: String) { _state.value = _state.value.copy(tpCustomGasViscosity = v); recalculate() }
    fun setGasZOverride(v: String) { _state.value = _state.value.copy(gasZOverride = v); recalculate() }

    fun setInputMode(m: FlowInputMode) {
        _state.value = _state.value.copy(inputMode = m, velocity = "", volumetricFlow = "", massFlow = "", reynoldsNumber = "", frictionFactor = "", pressureDrop = "", flowRegime = null, derivedVelocity = "", derivedVolFlow = "", derivedMassFlow = "")
    }

    fun setVelocityUnit(u: ConversionUnit) { _state.value = _state.value.copy(velocityUnit = u); recalculate() }
    fun setVolumetricUnit(u: ConversionUnit) { _state.value = _state.value.copy(volumetricUnit = u); recalculate() }
    fun setMassUnit(u: ConversionUnit) { _state.value = _state.value.copy(massUnit = u); recalculate() }
    fun setDiameterUnit(u: ConversionUnit) { _state.value = _state.value.copy(diameterUnit = u); recalculate() }
    fun setVelocity(v: String) { _state.value = _state.value.copy(velocity = v); deriveFromVelocity() }
    fun setVolumetricFlow(v: String) { _state.value = _state.value.copy(volumetricFlow = v); deriveFromVolumetric() }
    fun setMassFlow(v: String) { _state.value = _state.value.copy(massFlow = v); deriveFromMass() }

    // --- Calculation helpers ---

    private fun convert(value: String, unit: ConversionUnit, toBase: Boolean, isVol: Boolean = false, isMass: Boolean = false): Double? {
        val v = value.toDoubleOrNull() ?: return null
        val base = when {
            isVol -> FlowUnits.baseVolumetric
            isMass -> FlowUnits.baseMass
            else -> FlowUnits.baseVelocity
        }
        return if (toBase) UnitConverter.convert(v, unit, base)
               else UnitConverter.convert(v, base, unit)
    }

    private fun formatConvert(value: Double, unit: ConversionUnit, isVol: Boolean = false, isMass: Boolean = false): String {
        val base = when {
            isVol -> FlowUnits.baseVolumetric
            isMass -> FlowUnits.baseMass
            else -> FlowUnits.baseVelocity
        }
        val converted = UnitConverter.convert(value, base, unit)
        return formatSci(converted)
    }

    private fun deriveFromVelocity() {
        val s = _state.value
        val v = convert(s.velocity, s.velocityUnit, true) ?: return
        val Dm = getDiameterM(s) ?: return
        val rho = getEffectiveDensity(s)
        val A = PI * Dm * Dm / 4.0
        val Q = v * A
        val mDot = Q * rho
        _state.value = s.copy(
            volumetricFlow = formatConvert(Q, s.volumetricUnit, isVol = true),
            massFlow = formatConvert(mDot, s.massUnit, isMass = true),
            derivedVelocity = formatConvert(v, s.derivedVelocityUnit),
            derivedVolFlow = formatConvert(Q, s.derivedVolumetricUnit, isVol = true),
            derivedMassFlow = formatConvert(mDot, s.derivedMassUnit, isMass = true)
        )
        calcRe()
    }

    private fun deriveFromVolumetric() {
        val s = _state.value
        val Q = convert(s.volumetricFlow, s.volumetricUnit, true, isVol = true) ?: return
        val Dm = getDiameterM(s) ?: return
        val rho = getEffectiveDensity(s)
        val A = PI * Dm * Dm / 4.0
        val v = if (A > 0) Q / A else 0.0
        val mDot = Q * rho
        _state.value = s.copy(
            velocity = formatConvert(v, s.velocityUnit),
            massFlow = formatConvert(mDot, s.massUnit, isMass = true),
            derivedVelocity = formatConvert(v, s.derivedVelocityUnit),
            derivedVolFlow = formatConvert(Q, s.derivedVolumetricUnit, isVol = true),
            derivedMassFlow = formatConvert(mDot, s.derivedMassUnit, isMass = true)
        )
        calcRe()
    }

    private fun deriveFromMass() {
        val s = _state.value
        val mDot = convert(s.massFlow, s.massUnit, true, isMass = true) ?: return
        val Dm = getDiameterM(s) ?: return
        val rho = getEffectiveDensity(s)
        val A = PI * Dm * Dm / 4.0
        val Q = if (rho > 0) mDot / rho else 0.0
        val v = if (A > 0) Q / A else 0.0
        _state.value = s.copy(
            velocity = formatConvert(v, s.velocityUnit),
            volumetricFlow = formatConvert(Q, s.volumetricUnit, isVol = true),
            derivedVelocity = formatConvert(v, s.derivedVelocityUnit),
            derivedVolFlow = formatConvert(Q, s.derivedVolumetricUnit, isVol = true),
            derivedMassFlow = formatConvert(mDot, s.derivedMassUnit, isMass = true)
        )
        calcRe()
    }

    private fun getDiameterM(s: FlowUiState): Double? {
        val D = s.pipeDiameter.toDoubleOrNull() ?: return null
        return UnitConverter.convert(D, s.diameterUnit, FlowUnits.baseDiameter) / 1000.0
    }

    private fun getRoughnessMm(s: FlowUiState): Double {
        if (s.roughnessPresetName == "Custom") return s.pipeRoughness.toDoubleOrNull() ?: 0.0
        return com.chemeng.app.data.flow.RoughnessTable.entries.find { it.name == s.roughnessPresetName }?.roughnessMm ?: 0.0
    }

    private fun calcHeadLoss() {
        val s = _state.value
        val v = convert(s.velocity, s.velocityUnit, true) ?: return
        val Dm = getDiameterM(s) ?: return
        val length = s.pipeLength.toDoubleOrNull() ?: 1.0
        val f = s.frictionFactor.toDoubleOrNull() ?: 0.0
        val sumK = s.fittings.sumOf { it.kFactor * it.quantity }
        val g = 9.81
        val hf = f * (length / Dm) * v * v / (2.0 * g)
        val hm = sumK * v * v / (2.0 * g)
        val ht = hf + hm
        val hl100m = f * (100.0 / Dm) * v * v / (2.0 * g)
        val hl100ft = hl100m * 3.28084
        _state.value = s.copy(
            headLoss = formatSci(ht),
            headLossPer100m = formatSci(hl100m),
            headLossPer100ft = formatSci(hl100ft)
        )
    }

    private fun singlePhaseDP(f: Double, L: Double, D: Double, rho: Double, v: Double): Double? {
        return if (L > 0 && f > 0) f * (L / D) * (rho * v * v / 2.0) / 1e5 else null
    }

    private fun calcRe() {
        val s = _state.value
        val v = convert(s.velocity, s.velocityUnit, true)
        val Dm = getDiameterM(s)
        if (v == null || Dm == null) {
            _state.value = s.copy(reynoldsNumber = "", frictionFactor = "", pressureDrop = "", flowRegime = null, gasChokedFlag = "", gasMachExit = "", gasExpansionY = "", gasMassResult = "", gasOutletPressure = "", tpLiquidOnlyDP = "", tpGasOnlyDP = "", tpTwoPhaseDP = "", tpChisholmC = "", tpLiquidRe = "", tpGasRe = "", tpRegimeLabel = "", tpTwoPhaseMultiplier = "")
            return
        }
        val rho = getEffectiveDensity(s)
        val mu = getViscosity(s)
        if (mu <= 0 || Dm <= 0) {
            _state.value = s.copy(reynoldsNumber = "", frictionFactor = "", pressureDrop = "", flowRegime = null, gasChokedFlag = "", gasMachExit = "", gasExpansionY = "", gasMassResult = "", tpLiquidOnlyDP = "", tpGasOnlyDP = "", tpTwoPhaseDP = "", tpChisholmC = "", tpLiquidRe = "", tpGasRe = "", tpRegimeLabel = "", tpTwoPhaseMultiplier = "")
            return
        }
        val Re = rho * v * Dm / mu
        val regime = when {
            Re < 2100 -> FlowRegime.LAMINAR
            Re < 4000 -> FlowRegime.TRANSITIONAL
            else -> FlowRegime.TURBULENT
        }
        val roughnessMm = getRoughnessMm(s)
        val f = Colebrook.frictionFactor(Re, roughnessMm, Dm * 1000.0)
        val length = s.pipeLength.toDoubleOrNull() ?: 1.0

        if (s.flowMedium == FlowMedium.TWO_PHASE) {
            val A = PI * Dm * Dm / 4.0
            val x = s.tpQuality.toDoubleOrNull() ?: run {
                _state.value = s.copy(reynoldsNumber = formatSci(Re), frictionFactor = "", pressureDrop = "", flowRegime = regime, tpLiquidOnlyDP = "", tpGasOnlyDP = "", tpTwoPhaseDP = "", tpChisholmC = "", tpLiquidRe = "", tpGasRe = "", tpRegimeLabel = "", tpTwoPhaseMultiplier = "")
                return@calcRe
            }
            val tpLiquidPresets = liquidPresetsWithCustom(s.customPresets)
            val tpGasPresets = gasPresetsWithCustom(s.customPresets)
            val rhoL = presetLookup(s.tpLiquidPresetName, tpLiquidPresets, "density", s.tpCustomLiquidDensity)
            val rhoG = presetLookup(s.tpGasPresetName, tpGasPresets, "density", s.tpCustomGasDensity)
            val muL = presetLookup(s.tpLiquidPresetName, tpLiquidPresets, "viscosity", s.tpCustomLiquidViscosity)
            val muG = presetLookup(s.tpGasPresetName, tpGasPresets, "viscosity", s.tpCustomGasViscosity)
            if (rhoL <= 0 || rhoG <= 0 || muL <= 0 || muG <= 0) {
                _state.value = s.copy(reynoldsNumber = formatSci(Re), frictionFactor = "", pressureDrop = "", flowRegime = regime, tpLiquidOnlyDP = "", tpGasOnlyDP = "", tpTwoPhaseDP = "", tpChisholmC = "", tpLiquidRe = "", tpGasRe = "", tpRegimeLabel = "", tpTwoPhaseMultiplier = "")
                return
            }
            val mDot = rho * v * A
            val mDotL = mDot * (1.0 - x)
            val mDotG = mDot * x
            val vL = mDotL / (rhoL * A)
            val ReL = rhoL * vL * Dm / muL
            val fL = Colebrook.frictionFactor(ReL, roughnessMm, Dm * 1000.0)
            val vG = mDotG / (rhoG * A)
            val ReG = rhoG * vG * Dm / muG
            val fG = Colebrook.frictionFactor(ReG, roughnessMm, Dm * 1000.0)
            val liqTurb = ReL > 2000
            val gasTurb = ReG > 2000
            val label = when { liqTurb && gasTurb -> "Turbulent-Turbulent"; !liqTurb && gasTurb -> "Laminar-Turbulent"; liqTurb && !gasTurb -> "Turbulent-Laminar"; else -> "Laminar-Laminar" }
            val C = when { liqTurb && gasTurb -> 20.0; !liqTurb && gasTurb -> 12.0; liqTurb && !gasTurb -> 10.0; else -> 5.0 }
            val dpL = singlePhaseDP(fL, length, Dm, rhoL, vL) ?: 0.0
            val dpG = singlePhaseDP(fG, length, Dm, rhoG, vG) ?: 0.0
            var tpDP = 0.0; var multi = ""
            if (dpL > 0 && dpG > 0) { val X = kotlin.math.sqrt(dpL / dpG); val phiL2 = 1.0 + C / X + 1.0 / (X * X); tpDP = phiL2 * dpL; multi = "%.3f".format(phiL2) } else { tpDP = if (dpL > 0) dpL else dpG }
            _state.value = s.copy(reynoldsNumber = formatSci(Re), frictionFactor = "", pressureDrop = "%.4f".format(tpDP), flowRegime = regime, tpLiquidRe = formatSci(ReL), tpGasRe = formatSci(ReG), tpLiquidOnlyDP = if (dpL > 0) formatSci(dpL) else "", tpGasOnlyDP = if (dpG > 0) formatSci(dpG) else "", tpTwoPhaseDP = "%.4f".format(tpDP), tpChisholmC = "%.0f".format(C), tpRegimeLabel = label, tpTwoPhaseMultiplier = multi)
        } else if (s.flowMedium == FlowMedium.GAS) {
            val p1Bar = s.gasInletPressure.toDoubleOrNull()
            if (p1Bar == null || p1Bar <= 0) { _state.value = s.copy(reynoldsNumber = formatSci(Re), frictionFactor = if (f > 0) "%.6f".format(f) else "", pressureDrop = "", flowRegime = regime, gasChokedFlag = "", gasMachExit = "", gasExpansionY = "", gasMassResult = ""); return }
            val p1Pa = p1Bar * 1e5; val gamma = getGasGamma(s); val z = getGasZ(s); val A = PI * Dm * Dm / 4.0; val massFlow = rho * v * A; val R = getGasRSpecific(s) ?: return
            val tK = if (s.gasTempOverride.isNotEmpty()) (s.gasTempOverride.toDoubleOrNull() ?: 20.0) + 273.15 else (s.presets.find { it.name == s.selectedPresetName }?.temperatureC ?: 20.0) + 273.15
            val p2Ent = s.gasOutletPressure.toDoubleOrNull(); var p2Pa = 0.0; var dPBar = 0.0; var choked = ""; var mach = ""; var expY = ""
            if (p2Ent != null && p2Ent < p1Bar) { p2Pa = p2Ent * 1e5; dPBar = p1Bar - p2Ent } else {
                val rhs = f * length * z * R * tK * (massFlow / A).pow(2) / Dm; val p2Sq = p1Pa * p1Pa - rhs
                if (p2Sq <= 0) { choked = "Choked flow (\u0394P/P\u2081 > 0.5)"; dPBar = p1Bar } else { p2Pa = kotlin.math.sqrt(p2Sq); dPBar = (p1Pa - p2Pa) / 1e5 }
            }
            val sos = kotlin.math.sqrt(gamma * R * tK)
            if (p2Pa > 0) { val v2 = massFlow / (p2Pa / (z * R * tK) * A); val ma = v2 / sos; mach = "%.3f".format(ma); if (ma >= 1.0) choked = "Choked (Ma \u2265 1 at exit)" else if (ma > 0.8) choked = "Near choked (Ma > 0.8)" }
            val dpr = if (p1Bar > 0) dPBar / p1Bar else 0.0; expY = "%.4f".format(1.0 - (0.41) * dpr.coerceAtMost(0.5) / gamma) + if (dpr > 0.5) " (Y invalid > 0.5)" else ""
            _state.value = s.copy(reynoldsNumber = formatSci(Re), frictionFactor = if (f > 0) "%.6f".format(f) else "", pressureDrop = formatSci(dPBar), flowRegime = regime, gasChokedFlag = choked, gasMachExit = mach, gasExpansionY = expY, gasMassResult = formatSci(massFlow), gasOutletPressure = if (p2Ent == null) "%.4f".format(p2Pa / 1e5) else s.gasOutletPressure)
        } else {
            val dP = singlePhaseDP(f, length, Dm, rho, v)
            _state.value = s.copy(reynoldsNumber = formatSci(Re), frictionFactor = if (f > 0) "%.6f".format(f) else "", pressureDrop = if (dP != null) formatSci(dP) else "", flowRegime = regime)
            calcHeadLoss()
        }
    }

    private fun recalculate() {
        val s = _state.value
        if (s.pipeDiameter.isEmpty() && s.velocity.isEmpty() && s.volumetricFlow.isEmpty() && s.massFlow.isEmpty()) return
        _state.value = s.copy(reynoldsNumber = "", frictionFactor = "", pressureDrop = "", flowRegime = null, headLoss = "", headLossPer100m = "", headLossPer100ft = "", gasChokedFlag = "", gasMachExit = "", gasExpansionY = "", gasMassResult = "", gasOutletPressure = if (s.gasOutletPressure.isEmpty()) "" else s.gasOutletPressure, tpLiquidOnlyDP = "", tpGasOnlyDP = "", tpTwoPhaseDP = "", tpChisholmC = "", tpLiquidRe = "", tpGasRe = "", tpRegimeLabel = "", tpTwoPhaseMultiplier = "")
        when (s.inputMode) { FlowInputMode.VELOCITY -> deriveFromVelocity(); FlowInputMode.VOLUMETRIC -> deriveFromVolumetric(); FlowInputMode.MASS -> deriveFromMass() }
    }

    private fun presetLookup(name: String, presets: List<FluidPreset>, field: String, customVal: String): Double {
        if (name == "Custom") return customVal.toDoubleOrNull() ?: 0.0
        val p = presets.find { it.name == name } ?: return 0.0
        return when (field) { "density" -> p.density; "viscosity" -> p.viscosity; else -> 0.0 }
    }

    private fun getEffectiveDensity(s: FlowUiState): Double {
        if (s.flowMedium == FlowMedium.TWO_PHASE) {
            val tpLiquidPresets = liquidPresetsWithCustom(s.customPresets)
            val tpGasPresets = gasPresetsWithCustom(s.customPresets)
            val rl = presetLookup(s.tpLiquidPresetName, tpLiquidPresets, "density", s.tpCustomLiquidDensity)
            val rg = presetLookup(s.tpGasPresetName, tpGasPresets, "density", s.tpCustomGasDensity)
            val x = s.tpQuality.toDoubleOrNull() ?: 0.0
            return if (rl <= 0 || rg <= 0) (if (rl > 0) rl else if (rg > 0) rg else 0.0) else 1.0 / (x / rg + (1.0 - x) / rl)
        }
        val base = presetLookup(s.selectedPresetName, s.presets, "density", s.customDensity)
        if (s.flowMedium != FlowMedium.GAS || base <= 0) return base
        val p1 = s.gasInletPressure.toDoubleOrNull() ?: 1.01325; val pr = 1.01325; val p = s.presets.find { it.name == s.selectedPresetName }
        val tr = (p?.temperatureC ?: 20.0) + 273.15; val ta = (s.gasTempOverride.toDoubleOrNull() ?: (p?.temperatureC ?: 20.0)) + 273.15
        return base * (p1 / pr) * (tr / ta) / getGasZ(s)
    }

    private fun getViscosity(s: FlowUiState): Double = presetLookup(s.selectedPresetName, s.presets, "viscosity", s.customViscosity)
    private fun getGasGamma(s: FlowUiState): Double = s.gasGammaOverride.toDoubleOrNull() ?: (s.presets.find { it.name == s.selectedPresetName }?.gamma ?: 1.4)
    private fun getGasZ(s: FlowUiState): Double = s.gasZOverride.toDoubleOrNull() ?: (s.presets.find { it.name == s.selectedPresetName }?.zFactor ?: 1.0)
    private fun getGasRSpecific(s: FlowUiState): Double? { val p = s.presets.find { it.name == s.selectedPresetName } ?: return null; return if (p.density <= 0) null else 101325.0 / (p.density * (p.temperatureC + 273.15)) }

    private fun calcPump() {
        val s = _pumpState.value; val Q = s.flowRate.toDoubleOrNull(); val H = s.totalHead.toDoubleOrNull()
        if (Q == null || H == null) { _pumpState.value = s.copy(hydraulicPower = "", shaftPower = "", npsha = "", error = null); return }
        val q = UnitConverter.convert(Q, s.flowRateUnit, FlowUnits.baseVolumetric); val h = UnitConverter.convert(H, s.headUnit, PumpUnits.baseHead)
        val allLiquid = liquidPresetsWithCustom(_state.value.customPresets)
        val r = if (s.selectedPresetName == "Custom") s.customDensity.toDoubleOrNull() ?: 0.0 else allLiquid.find { it.name == s.selectedPresetName }?.density ?: 0.0
        val e = (s.efficiency.toDoubleOrNull() ?: 75.0) / 100.0; val g = 9.81
        if (r <= 0) { _pumpState.value = s.copy(error = "Check fluid density"); return }
        val ph = PumpFormulas.hydraulicPower(r, g, q, h); val ps = PumpFormulas.shaftPower(ph, e); val pa = s.atmosphericPressure.toDoubleOrNull() ?: 1.01325
        val pRef = allLiquid.find { it.name == s.selectedPresetName }
        val pv = if (s.vaporPressure.isNotEmpty()) s.vaporPressure.toDoubleOrNull()?.let { UnitConverter.convert(it, s.vaporPressureUnit, PumpUnits.basePress) } ?: 0.0 else (pRef?.temperatureC?.let { t -> 10.0.pow(8.07131 - 1730.63 / (233.426 + t)) * 0.00133322 } ?: 0.0)
        val npsh = PumpFormulas.npsha(pa * 1e5, pv * 1e5, r, g, s.suctionElevation.toDoubleOrNull() ?: 0.0, s.suctionFrictionLoss.toDoubleOrNull() ?: 0.0)
        _pumpState.value = s.copy(hydraulicPower = formatSci(ph), shaftPower = formatSci(ps), npsha = formatSci(npsh), error = if (npsh < 0) "NPSHa negative" else null)
    }

    private fun calcCompressor() {
        val s = _pumpState.value; val Q = s.cmpFlowRate.toDoubleOrNull(); val P1 = s.inletPressure.toDoubleOrNull(); val P2 = s.outletPressure.toDoubleOrNull(); val T1 = s.inletTemperature.toDoubleOrNull()
        if (Q == null || P1 == null || P2 == null || T1 == null) { _pumpState.value = s.copy(dischargeTemperature = "", compressorPower = "", error = null); return }
        val q = UnitConverter.convert(Q, s.cmpFlowUnit, FlowUnits.baseVolumetric); val p1b = UnitConverter.convert(P1, s.pressureUnit, PumpUnits.basePress); val p2b = UnitConverter.convert(P2, s.pressureUnit, PumpUnits.basePress)
        val p1p = p1b * 1e5; val p2p = p2b * 1e5; if (p1p <= 0 || p2p <= p1p) { _pumpState.value = s.copy(error = "P2 must exceed P1"); return }
        val pr = p2p / p1p; val g = s.gamma.toDoubleOrNull() ?: 1.4; val z = s.compressibilityZ.toDoubleOrNull() ?: 1.0; val e = (s.isentropicEff.toDoubleOrNull() ?: 85.0) / 100.0
        val t1k = when { s.tempUnit.name == "K" -> T1; s.tempUnit.symbol.contains("F") -> (T1 - 32.0) * 5.0 / 9.0 + 273.15; else -> T1 + 273.15 }; val t2k = CompressorFormulas.dischargeTemperature(t1k, pr, g)
        val pw = CompressorFormulas.isentropicPower(z, p1p, q, g, e, pr); val pk = pw / 1000.0
        val t2f = when { s.tempUnit.name == "K" -> t2k; s.tempUnit.symbol.contains("F") -> (t2k - 273.15) * 9.0 / 5.0 + 32.0; else -> t2k - 273.15 }
        _pumpState.value = s.copy(dischargeTemperature = formatSci(t2f), compressorPower = formatSci(pk), error = null)
    }

    private fun calcValveDP() {
        val s = _valveState.value
        val qM3s = convert(s.volumetricFlow, s.flowUnit, true, isVol = true) ?: run { _valveState.value = s.copy(deltaP = "", reynolds = "", regime = "", effectiveK = "", warning = null, error = null); return }
        if (qM3s <= 0) { _valveState.value = s.copy(deltaP = "", reynolds = "", regime = "", effectiveK = "", warning = null, error = null); return }
        val dMm = s.pipeDiameter.toDoubleOrNull()?.let { UnitConverter.convert(it, s.diameterUnit, FlowUnits.baseDiameter) } ?: run { _valveState.value = s.copy(deltaP = "", reynolds = "", regime = "", effectiveK = "", warning = null, error = null); return }
        val dM = dMm / 1000.0; if (dM <= 0) { _valveState.value = s.copy(deltaP = "", reynolds = "", regime = "", effectiveK = "", warning = null, error = null); return }
        val area = PI * dM * dM / 4.0; val vMs = qM3s / area
        val rho = s.density.toDoubleOrNull() ?: run { _valveState.value = s.copy(deltaP = "", reynolds = "", regime = "", effectiveK = "", warning = null, error = null); return }
        val mu = s.viscosity.toDoubleOrNull() ?: 0.001
        val k = when (s.inputMode) {
            ValveInputMode.K_FACTOR -> {
                val kk = s.directK.toDoubleOrNull() ?: s.selectedValvePresetName?.let { ValvePresets.valves.find { p -> p.name == it }?.baseK }
                if (kk == null || kk <= 0) { _valveState.value = s.copy(error = "Enter K or select a valve"); return }
                kk
            }
            ValveInputMode.CV -> {
                val cvRaw = s.directCv.toDoubleOrNull() ?: run { _valveState.value = s.copy(error = "Enter Cv"); return }
                if (cvRaw <= 0) { _valveState.value = s.copy(error = "Cv must be > 0"); return }
                val cv = cvRaw * s.valveCvUnit.factorToBase // Kv→Cv if Kv selected
                ValveFormulas.cvToK(cv, dMm)
            }
        }
        val dpPa = ValveFormulas.deltaPfromK(k, rho, vMs); val dpBar = dpPa / 1e5
        val re = if (mu > 0) ValveFormulas.reynoldsNumber(rho, vMs, dM, mu) else 0.0
        val gwarn = if (s.isGas) s.upstreamPressure.toDoubleOrNull()?.let { UnitConverter.convert(it, s.pressUnit, PumpUnits.basePress) }?.let { ValveFormulas.gasWarning(dpBar, it) } else null
        val lwarn = if (re > 0 && re < 2100) "Laminar flow \u2014 K values may be inaccurate" else null
        val warns = listOfNotNull(gwarn, lwarn).ifEmpty { null }?.joinToString("; ")
        _valveState.value = s.copy(deltaP = formatSci(dpBar), reynolds = formatSci(re), regime = ValveFormulas.flowRegime(re), effectiveK = "%.2f".format(k), warning = warns, error = null)
    }

    private fun combinedPresets(medium: FlowMedium, custom: List<FluidPreset>): List<FluidPreset> {
        val builtin = if (medium == FlowMedium.GAS) FluidDefaults.gasPresets else FluidDefaults.liquidPresets
        return builtin + custom.filter { it.isGas == (medium == FlowMedium.GAS) }
    }

    private fun liquidPresetsWithCustom(custom: List<FluidPreset>): List<FluidPreset> = FluidDefaults.liquidPresets + custom.filter { !it.isGas }

    private fun gasPresetsWithCustom(custom: List<FluidPreset>): List<FluidPreset> = FluidDefaults.gasPresets + custom.filter { it.isGas }

    private fun persistCustomPresets(fluids: List<FluidPreset>) {
        prefs.edit().putString("custom_fluids_presets", json.encodeToString(fluids)).apply()
    }

    fun saveCustomFluid() {
        val s = _state.value
        val density = s.customDensity.toDoubleOrNull() ?: return
        val viscosity = s.customViscosity.toDoubleOrNull() ?: return
        val rawName = s.customFluidSaveName.ifBlank { "Custom" }
        val name = if (rawName == "Custom" && s.customFluidSaveName.isBlank()) "Custom (saved)" else rawName
        val isGas = s.flowMedium == FlowMedium.GAS
        val preset = FluidPreset(name = name, density = density, viscosity = viscosity, temperatureC = 20.0, isGas = isGas, gamma = if (isGas) 1.4 else null, zFactor = if (isGas) 1.0 else null)
        val existing = s.customPresets.indexOfFirst { it.name == name }
        val updated = if (existing >= 0) s.customPresets.toMutableList().apply { set(existing, preset) } else s.customPresets + preset
        _state.value = s.copy(customPresets = updated, presets = combinedPresets(s.flowMedium, updated), customFluidSaveName = "")
        persistCustomPresets(updated)
    }

    fun deleteCustomFluid(name: String) {
        val s = _state.value
        val updated = s.customPresets.filter { it.name != name }
        val newSelected = if (s.selectedPresetName == name) (combinedPresets(s.flowMedium, updated).firstOrNull()?.name ?: "Custom") else s.selectedPresetName
        _state.value = s.copy(customPresets = updated, presets = combinedPresets(s.flowMedium, updated), selectedPresetName = newSelected)
        persistCustomPresets(updated)
        recalculate()
    }

    fun setCustomFluidSaveName(v: String) { _state.value = _state.value.copy(customFluidSaveName = v) }

    private fun formatSci(v: Double): String { val s = _useScientificNotation.value; val p = _decimalPlaces.value.coerceIn(0, 6); return if (s) "%.${p}e".format(v) else if (v == 0.0) "0" else "%.${p}f".format(v) }
}
