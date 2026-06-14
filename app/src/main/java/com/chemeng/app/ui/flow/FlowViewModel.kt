package com.chemeng.app.ui.flow

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.chemeng.app.data.conversion.ConversionUnit
import com.chemeng.app.data.conversion.UnitConverter
import com.chemeng.app.data.flow.Colebrook
import com.chemeng.app.data.flow.CompressorFormulas
import com.chemeng.app.data.flow.PumpFormulas
import com.chemeng.app.data.flow.RestrictionFormulas
import com.chemeng.app.data.flow.ValveFormulas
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
import kotlin.math.pow

enum class FlowInputMode { VELOCITY, VOLUMETRIC, MASS }
enum class FlowSubMode { PIPE, PUMP, VALVES }
enum class FlowRegime { LAMINAR, TRANSITIONAL, TURBULENT }
enum class PumpMedium { PUMP, COMPRESSOR }
enum class FlowMedium { LIQUID, GAS, TWO_PHASE }
enum class ValveMode { CV, RESTRICTION }
enum class ValveFluidType { LIQUID }
enum class RestrictionType { ORIFICE, NOZZLE, VENTURI }
enum class TapType { CORNER, FLANGE, D_D2 }
enum class RestrictionSolveFor { FLOW, DP }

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
    val flowMedium: FlowMedium = FlowMedium.LIQUID,
    val pipeDiameter: String = "",
    val pipeLength: String = "",
    val pipeLengthFt: String = "",
    val pipeRoughness: String = "",
    val roughnessPresetName: String = "Carbon steel (new)",
    val pipeNominalSize: String = "",
    val pipeSchedule: String = "40",
    val useSchedule: Boolean = false,
    val useExplicitColebrook: Boolean = false,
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
    val tpTwoPhaseMultiplier: String = ""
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
    val valveMode: ValveMode = ValveMode.CV,
    val valveFluidType: ValveFluidType = ValveFluidType.LIQUID,
    val valveFlowRate: String = "",
    val valveFlowUnit: ConversionUnit = FlowUnits.baseVolumetric,
    val valveSg: String = "1.0",
    val valveDeltaP: String = "",
    val valvePressUnit: ConversionUnit = PumpUnits.basePress,
    val cvResult: String = "",
    val restrictionType: RestrictionType = RestrictionType.ORIFICE,
    val restrictionPipeId: String = "",
    val restrictionOrificeId: String = "",
    val restrictionDeltaP: String = "",
    val restrictionSolveFor: RestrictionSolveFor = RestrictionSolveFor.FLOW,
    val tapType: TapType = TapType.CORNER,
    val restrictionDensity: String = "",
    val restrictionDensityUnit: ConversionUnit = ConversionUnit("kg/m\u00b3", "kg/m\u00b3", 1.0, isSi = true),
    val restrictionPressUnit: ConversionUnit = PumpUnits.basePress,
    val restrictionDiameterUnit: ConversionUnit = ConversionUnit("mm", "mm", 1.0, isSi = true),
    val restrictionResult: String = "",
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

    // --- Pump Sizing setters ---

    fun setPumpFlowRate(value: String) {
        _pumpState.value = _pumpState.value.copy(flowRate = value)
        calcPump()
    }

    fun setPumpFlowRateUnit(unit: ConversionUnit) {
        _pumpState.value = _pumpState.value.copy(flowRateUnit = unit)
        calcPump()
    }

    fun setPumpTotalHead(value: String) {
        _pumpState.value = _pumpState.value.copy(totalHead = value)
        calcPump()
    }

    fun setPumpHeadUnit(unit: ConversionUnit) {
        _pumpState.value = _pumpState.value.copy(headUnit = unit)
        calcPump()
    }

    fun setPumpEfficiency(value: String) {
        _pumpState.value = _pumpState.value.copy(efficiency = value)
        calcPump()
    }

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

    fun setPumpCustomDensity(value: String) {
        _pumpState.value = _pumpState.value.copy(customDensity = value)
        calcPump()
    }

    fun setPumpCustomViscosity(value: String) {
        _pumpState.value = _pumpState.value.copy(customViscosity = value)
        calcPump()
    }

    fun setSuctionElevation(value: String) {
        _pumpState.value = _pumpState.value.copy(suctionElevation = value)
        calcPump()
    }

    fun setSuctionFrictionLoss(value: String) {
        _pumpState.value = _pumpState.value.copy(suctionFrictionLoss = value)
        calcPump()
    }

    fun setVaporPressure(value: String) {
        _pumpState.value = _pumpState.value.copy(vaporPressure = value)
        calcPump()
    }

    fun setVaporPressureUnit(unit: ConversionUnit) {
        _pumpState.value = _pumpState.value.copy(vaporPressureUnit = unit)
        calcPump()
    }

    fun setAtmosphericPressure(value: String) {
        _pumpState.value = _pumpState.value.copy(atmosphericPressure = value)
        calcPump()
    }

    fun setPumpMedium(medium: PumpMedium) {
        _pumpState.value = _pumpState.value.copy(medium = medium)
        when (medium) {
            PumpMedium.PUMP -> calcPump()
            PumpMedium.COMPRESSOR -> calcCompressor()
        }
    }

    fun setCmpFlowRate(value: String) {
        _pumpState.value = _pumpState.value.copy(cmpFlowRate = value)
        calcCompressor()
    }

    fun setCmpFlowUnit(unit: ConversionUnit) {
        _pumpState.value = _pumpState.value.copy(cmpFlowUnit = unit)
        calcCompressor()
    }

    fun setInletPressure(value: String) {
        _pumpState.value = _pumpState.value.copy(inletPressure = value)
        calcCompressor()
    }

    fun setOutletPressure(value: String) {
        _pumpState.value = _pumpState.value.copy(outletPressure = value)
        calcCompressor()
    }

    fun setPressureUnit(unit: ConversionUnit) {
        _pumpState.value = _pumpState.value.copy(pressureUnit = unit)
        calcCompressor()
    }

    fun setInletTemperature(value: String) {
        _pumpState.value = _pumpState.value.copy(inletTemperature = value)
        calcCompressor()
    }

    fun setCmpTempUnit(unit: ConversionUnit) {
        _pumpState.value = _pumpState.value.copy(tempUnit = unit)
        calcCompressor()
    }

    fun setGamma(value: String) {
        _pumpState.value = _pumpState.value.copy(gamma = value)
        calcCompressor()
    }

    fun setCompressibilityZ(value: String) {
        _pumpState.value = _pumpState.value.copy(compressibilityZ = value)
        calcCompressor()
    }

    fun setIsentropicEff(value: String) {
        _pumpState.value = _pumpState.value.copy(isentropicEff = value)
        calcCompressor()
    }

    fun setValveMode(mode: ValveMode) {
        _pumpState.value = _pumpState.value.copy(valveMode = mode)
    }

    fun setValveFlowRate(value: String) {
        _pumpState.value = _pumpState.value.copy(valveFlowRate = value)
        calcCv()
    }

    fun setValveSg(value: String) {
        _pumpState.value = _pumpState.value.copy(valveSg = value)
        calcCv()
    }

    fun setValveDeltaP(value: String) {
        _pumpState.value = _pumpState.value.copy(valveDeltaP = value)
        calcCv()
    }

    fun setValvePressUnit(unit: ConversionUnit) {
        val s = _pumpState.value
        val old = s.valvePressUnit
        if (old == unit) return
        _pumpState.value = s.copy(
            valvePressUnit = unit,
            valveDeltaP = convertValue(s.valveDeltaP, old, unit)
        )
        calcCv()
    }

    fun setValveFlowUnit(unit: ConversionUnit) {
        val s = _pumpState.value
        val old = s.valveFlowUnit
        if (old == unit) return
        _pumpState.value = s.copy(
            valveFlowUnit = unit,
            valveFlowRate = convertValue(s.valveFlowRate, old, unit)
        )
        calcCv()
    }

    fun setRestrictionDensity(value: String) {
        _pumpState.value = _pumpState.value.copy(restrictionDensity = value)
        calcRestriction()
    }

    fun setRestrictionDensityUnit(unit: ConversionUnit) {
        val s = _pumpState.value
        val old = s.restrictionDensityUnit
        if (old == unit) return
        _pumpState.value = s.copy(
            restrictionDensityUnit = unit,
            restrictionDensity = convertValue(s.restrictionDensity, old, unit)
        )
        calcRestriction()
    }

    fun setRestrictionPressUnit(unit: ConversionUnit) {
        val s = _pumpState.value
        val old = s.restrictionPressUnit
        if (old == unit) return
        _pumpState.value = s.copy(
            restrictionPressUnit = unit,
            restrictionDeltaP = convertValue(s.restrictionDeltaP, old, unit)
        )
        calcRestriction()
    }

    fun setRestrictionDiameterUnit(unit: ConversionUnit) {
        val s = _pumpState.value
        val old = s.restrictionDiameterUnit
        if (old == unit) return
        _pumpState.value = s.copy(
            restrictionDiameterUnit = unit,
            restrictionPipeId = convertValue(s.restrictionPipeId, old, unit),
            restrictionOrificeId = convertValue(s.restrictionOrificeId, old, unit)
        )
        calcRestriction()
    }

    fun setRestrictionType(rt: RestrictionType) {
        _pumpState.value = _pumpState.value.copy(restrictionType = rt)
        calcRestriction()
    }

    fun setRestrictionPipeId(value: String) {
        _pumpState.value = _pumpState.value.copy(restrictionPipeId = value)
        calcRestriction()
    }

    fun setRestrictionOrificeId(value: String) {
        _pumpState.value = _pumpState.value.copy(restrictionOrificeId = value)
        calcRestriction()
    }

    fun setRestrictionDeltaP(value: String) {
        _pumpState.value = _pumpState.value.copy(restrictionDeltaP = value)
        calcRestriction()
    }

    fun setTapType(tt: TapType) {
        _pumpState.value = _pumpState.value.copy(tapType = tt)
        calcRestriction()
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

    fun setFlowMedium(medium: FlowMedium) {
        val s = _state.value
        val currentPreset = s.presets.find { it.name == s.selectedPresetName }
        val isGas = currentPreset?.isGas ?: (s.selectedPresetName == "Custom")
        val newPresetName = when (medium) {
            FlowMedium.GAS -> if (isGas) s.selectedPresetName else FluidDefaults.gasPresets.first().name
            FlowMedium.LIQUID -> if (!isGas) s.selectedPresetName else FluidDefaults.liquidPresets.first().name
            FlowMedium.TWO_PHASE -> FluidDefaults.liquidPresets.first().name
        }
        _state.value = s.copy(flowMedium = medium, selectedPresetName = newPresetName,
            tpLiquidPresetName = if (s.tpLiquidPresetName.isEmpty()) FluidDefaults.liquidPresets.first().name else s.tpLiquidPresetName,
            tpGasPresetName = if (s.tpGasPresetName.isEmpty()) FluidDefaults.gasPresets.first().name else s.tpGasPresetName)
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

    fun setRoughnessPreset(name: String) {
        _state.value = _state.value.copy(roughnessPresetName = name)
        recalculate()
    }

    fun setPipeNominalSize(value: String) {
        _state.value = _state.value.copy(pipeNominalSize = value)
        recalculate()
    }

    fun setPipeSchedule(value: String) {
        _state.value = _state.value.copy(pipeSchedule = value)
        recalculate()
    }

    fun setUseSchedule(use: Boolean) {
        _state.value = _state.value.copy(useSchedule = use)
        recalculate()
    }

    fun setUseExplicitColebrook(use: Boolean) {
        _state.value = _state.value.copy(useExplicitColebrook = use)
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

    fun setGasInletPressure(value: String) {
        _state.value = _state.value.copy(gasInletPressure = value)
        recalculate()
    }

    fun setGasInletPressureUnit(unit: ConversionUnit) {
        _state.value = _state.value.copy(gasInletPressureUnit = unit)
        recalculate()
    }

    fun setGasOutletPressure(value: String) {
        _state.value = _state.value.copy(gasOutletPressure = value)
        recalculate()
    }

    fun setGasGammaOverride(value: String) {
        _state.value = _state.value.copy(gasGammaOverride = value)
        recalculate()
    }

    fun setTpQuality(value: String) {
        _state.value = _state.value.copy(tpQuality = value)
        recalculate()
    }

    fun setTpLiquidPreset(preset: FluidPreset) {
        _state.value = _state.value.copy(
            tpLiquidPresetName = preset.name,
            tpCustomLiquidDensity = if (preset.name == "Custom") preset.density.takeIf { it > 0 }?.toString() ?: "" else "",
            tpCustomLiquidViscosity = if (preset.name == "Custom") preset.viscosity.takeIf { it > 0 }?.toString() ?: "" else ""
        )
        recalculate()
    }

    fun setTpGasPreset(preset: FluidPreset) {
        _state.value = _state.value.copy(
            tpGasPresetName = preset.name,
            tpCustomGasDensity = if (preset.name == "Custom") preset.density.takeIf { it > 0 }?.toString() ?: "" else "",
            tpCustomGasViscosity = if (preset.name == "Custom") preset.viscosity.takeIf { it > 0 }?.toString() ?: "" else ""
        )
        recalculate()
    }

    fun setTpCustomLiquidDensity(value: String) {
        _state.value = _state.value.copy(tpCustomLiquidDensity = value)
        recalculate()
    }

    fun setTpCustomLiquidViscosity(value: String) {
        _state.value = _state.value.copy(tpCustomLiquidViscosity = value)
        recalculate()
    }

    fun setTpCustomGasDensity(value: String) {
        _state.value = _state.value.copy(tpCustomGasDensity = value)
        recalculate()
    }

    fun setTpCustomGasViscosity(value: String) {
        _state.value = _state.value.copy(tpCustomGasViscosity = value)
        recalculate()
    }

    fun setGasZOverride(value: String) {
        _state.value = _state.value.copy(gasZOverride = value)
        recalculate()
    }

    fun setGasTempOverride(value: String) {
        _state.value = _state.value.copy(gasTempOverride = value)
        recalculate()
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
        val rho = getEffectiveDensity(s)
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
        val rho = getEffectiveDensity(s)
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
        val rho = getEffectiveDensity(s)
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

    private fun getRoughnessMm(s: FlowUiState): Double {
        if (s.roughnessPresetName == "Custom") return s.pipeRoughness.toDoubleOrNull() ?: 0.0
        return com.chemeng.app.data.flow.RoughnessTable.entries.find { it.name == s.roughnessPresetName }?.roughnessMm ?: 0.0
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
        val v = toBase(s.velocity, s.velocityUnit)
        val Dm = getDiameterM(s)
        if (v == null || Dm == null) {
            _state.value = s.copy(reynoldsNumber = "", frictionFactor = "", pressureDrop = "", flowRegime = null,
                gasChokedFlag = "", gasMachExit = "", gasExpansionY = "", gasMassResult = "", gasOutletPressure = "",
                tpLiquidOnlyDP = "", tpGasOnlyDP = "", tpTwoPhaseDP = "", tpChisholmC = "", tpLiquidRe = "", tpGasRe = "", tpRegimeLabel = "", tpTwoPhaseMultiplier = "")
            return
        }
        val rho = getEffectiveDensity(s)
        val mu = getViscosity(s)
        if (mu <= 0 || Dm <= 0) {
            _state.value = s.copy(reynoldsNumber = "", frictionFactor = "", pressureDrop = "", flowRegime = null,
                gasChokedFlag = "", gasMachExit = "", gasExpansionY = "", gasMassResult = "",
                tpLiquidOnlyDP = "", tpGasOnlyDP = "", tpTwoPhaseDP = "", tpChisholmC = "", tpLiquidRe = "", tpGasRe = "", tpRegimeLabel = "", tpTwoPhaseMultiplier = "")
            return
        }
        val Re = rho * v * Dm / mu
        val regime = when {
            Re < 2100 -> FlowRegime.LAMINAR
            Re < 4000 -> FlowRegime.TRANSITIONAL
            else -> FlowRegime.TURBULENT
        }
        val roughnessMm = getRoughnessMm(s)
        val f = Colebrook.frictionFactor(Re, roughnessMm, Dm * 1000.0, s.useExplicitColebrook)
        val length = s.pipeLength.toDoubleOrNull() ?: 1.0

        if (s.flowMedium == FlowMedium.TWO_PHASE) {
            val A = PI * Dm * Dm / 4.0
            val x = s.tpQuality.toDoubleOrNull() ?: run {
                _state.value = s.copy(reynoldsNumber = formatSci(Re), frictionFactor = "", pressureDrop = "",
                    flowRegime = regime, tpLiquidOnlyDP = "", tpGasOnlyDP = "", tpTwoPhaseDP = "",
                    tpChisholmC = "", tpLiquidRe = "", tpGasRe = "", tpRegimeLabel = "", tpTwoPhaseMultiplier = "")
                return@calcRe
            }
            val rhoL = getTPLiquidDensity(s)
            val rhoG = getTPGasDensity(s)
            val muL = getTPLiquidViscosity(s)
            val muG = getTPGasViscosity(s)
            if (rhoL <= 0 || rhoG <= 0 || muL <= 0 || muG <= 0) {
                _state.value = s.copy(reynoldsNumber = formatSci(Re), frictionFactor = "", pressureDrop = "",
                    flowRegime = regime, tpLiquidOnlyDP = "", tpGasOnlyDP = "", tpTwoPhaseDP = "",
                    tpChisholmC = "", tpLiquidRe = "", tpGasRe = "", tpRegimeLabel = "", tpTwoPhaseMultiplier = "")
                return
            }
            val mDot = rho * v * A
            val mDotL = mDot * (1.0 - x)
            val mDotG = mDot * x

            val vL = mDotL / (rhoL * A)
            val ReL = rhoL * vL * Dm / muL
            val fL = Colebrook.frictionFactor(ReL, roughnessMm, Dm * 1000.0, s.useExplicitColebrook)

            val vG = mDotG / (rhoG * A)
            val ReG = rhoG * vG * Dm / muG
            val fG = Colebrook.frictionFactor(ReG, roughnessMm, Dm * 1000.0, s.useExplicitColebrook)

            val liqTurb = ReL > 2000
            val gasTurb = ReG > 2000
            val regimeLabel = when {
                liqTurb && gasTurb -> "Turbulent-Turbulent"
                !liqTurb && gasTurb -> "Laminar-Turbulent"
                liqTurb && !gasTurb -> "Turbulent-Laminar"
                else -> "Laminar-Laminar"
            }
            val C = when {
                liqTurb && gasTurb -> 20.0
                !liqTurb && gasTurb -> 12.0
                liqTurb && !gasTurb -> 10.0
                else -> 5.0
            }

            val dpLBar = singlePhaseDP(fL, length, Dm, rhoL, vL) ?: 0.0
            val dpGBar = singlePhaseDP(fG, length, Dm, rhoG, vG) ?: 0.0
            val twoPhaseDP: Double
            var multi = ""

            if (dpLBar > 0 && dpGBar > 0) {
                val X = kotlin.math.sqrt(dpLBar / dpGBar)
                val phiL2 = 1.0 + C / X + 1.0 / (X * X)
                twoPhaseDP = phiL2 * dpLBar
                multi = "%.3f".format(phiL2)
            } else if (dpLBar > 0) {
                twoPhaseDP = dpLBar
            } else {
                twoPhaseDP = dpGBar
            }

            _state.value = s.copy(
                reynoldsNumber = formatSci(Re),
                frictionFactor = "",
                pressureDrop = "%.4f".format(twoPhaseDP),
                flowRegime = regime,
                tpLiquidRe = formatSci(ReL),
                tpGasRe = formatSci(ReG),
                tpLiquidOnlyDP = if (dpLBar > 0) formatSci(dpLBar) else "",
                tpGasOnlyDP = if (dpGBar > 0) formatSci(dpGBar) else "",
                tpTwoPhaseDP = "%.4f".format(twoPhaseDP),
                tpChisholmC = "%.0f".format(C),
                tpRegimeLabel = regimeLabel,
                tpTwoPhaseMultiplier = multi
            )
        } else if (s.flowMedium == FlowMedium.GAS) {
            val p1Bar = s.gasInletPressure.toDoubleOrNull()
            if (p1Bar == null || p1Bar <= 0) {
                _state.value = s.copy(reynoldsNumber = formatSci(Re),
                    frictionFactor = if (f > 0) "%.6f".format(f) else "", pressureDrop = "", flowRegime = regime,
                    gasChokedFlag = "", gasMachExit = "", gasExpansionY = "", gasMassResult = "")
                return
            }
            val p1Pa = p1Bar * 1e5
            val gamma = getGasGamma(s)
            val z = getGasZ(s)
            val A = PI * Dm * Dm / 4.0
            val massFlow = rho * v * A
            val R = getGasRSpecific(s) ?: return
            val tK = if (s.gasTempOverride.isNotEmpty()) s.gasTempOverride.toDoubleOrNull()!! + 273.15
                     else (s.presets.find { it.name == s.selectedPresetName }?.temperatureC ?: 20.0) + 273.15

            val p2Entered = s.gasOutletPressure.toDoubleOrNull()
            var p2Pa: Double
            var deltaPBar: Double
            var choked = ""
            var mach = ""
            var expansionY = ""

            if (p2Entered != null && p2Entered < p1Bar) {
                p2Pa = p2Entered * 1e5
                deltaPBar = p1Bar - p2Entered
            } else {
                val rhs = f * length * z * R * tK * (massFlow / A).pow(2) / Dm
                val p2Sq = p1Pa * p1Pa - rhs
                if (p2Sq <= 0) {
                    choked = "Choked flow (\u0394P/P\u2081 > 0.5)"
                    p2Pa = 0.0
                    deltaPBar = p1Bar
                } else {
                    p2Pa = kotlin.math.sqrt(p2Sq)
                    deltaPBar = (p1Pa - p2Pa) / 1e5
                }
            }

            val speedOfSound = kotlin.math.sqrt(gamma * R * tK)
            if (p2Pa > 0) {
                val rho2 = p2Pa / (z * R * tK)
                val v2 = massFlow / (rho2 * A)
                val ma = v2 / speedOfSound
                mach = "%.3f".format(ma)
                if (ma >= 1.0) {
                    choked = "Choked (Ma \u2265 1 at exit)"
                } else if (ma > 0.8) {
                    if (choked.isEmpty()) choked = "Near choked (Ma > 0.8)"
                }
            }

            val dpRatio = if (p1Bar > 0) deltaPBar / p1Bar else 0.0
            if (dpRatio <= 0.5) {
                expansionY = "%.4f".format(1.0 - (0.41) * dpRatio / gamma)
            } else {
                expansionY = "%.4f (Y invalid > 0.5)".format(1.0 - (0.41) * 0.5 / gamma)
            }

            _state.value = s.copy(
                reynoldsNumber = formatSci(Re),
                frictionFactor = if (f > 0) "%.6f".format(f) else "",
                pressureDrop = formatSci(deltaPBar),
                flowRegime = regime,
                gasChokedFlag = choked,
                gasMachExit = mach,
                gasExpansionY = expansionY,
                gasMassResult = formatSci(massFlow),
                gasOutletPressure = if (p2Entered == null) "%.4f".format(p2Pa / 1e5) else s.gasOutletPressure
            )
        } else {
            val dP = singlePhaseDP(f, length, Dm, rho, v)
            _state.value = s.copy(
                reynoldsNumber = formatSci(Re),
                frictionFactor = if (f > 0) "%.6f".format(f) else "",
                pressureDrop = if (dP != null) formatSci(dP) else "",
                flowRegime = regime
            )
            calcHeadLoss()
        }
    }

    private fun recalculate() {
        _state.value = _state.value.copy(
            reynoldsNumber = "", frictionFactor = "", pressureDrop = "", flowRegime = null,
            headLoss = "", headLossPer100m = "", headLossPer100ft = "",
            gasChokedFlag = "", gasMachExit = "", gasExpansionY = "", gasMassResult = "",
            gasOutletPressure = if (_state.value.gasOutletPressure.isEmpty()) "" else _state.value.gasOutletPressure,
            tpLiquidOnlyDP = "", tpGasOnlyDP = "", tpTwoPhaseDP = "", tpChisholmC = "",
            tpLiquidRe = "", tpGasRe = "", tpRegimeLabel = "", tpTwoPhaseMultiplier = ""
        )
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

    private fun getTPLiquidDensity(s: FlowUiState): Double {
        if (s.tpLiquidPresetName == "Custom") return s.tpCustomLiquidDensity.toDoubleOrNull() ?: 0.0
        return FluidDefaults.liquidPresets.find { it.name == s.tpLiquidPresetName }?.density ?: 0.0
    }

    private fun getTPLiquidViscosity(s: FlowUiState): Double {
        if (s.tpLiquidPresetName == "Custom") return s.tpCustomLiquidViscosity.toDoubleOrNull() ?: 0.0
        return FluidDefaults.liquidPresets.find { it.name == s.tpLiquidPresetName }?.viscosity ?: 0.0
    }

    private fun getTPGasDensity(s: FlowUiState): Double {
        if (s.tpGasPresetName == "Custom") return s.tpCustomGasDensity.toDoubleOrNull() ?: 0.0
        return FluidDefaults.gasPresets.find { it.name == s.tpGasPresetName }?.density ?: 0.0
    }

    private fun getTPGasViscosity(s: FlowUiState): Double {
        if (s.tpGasPresetName == "Custom") return s.tpCustomGasViscosity.toDoubleOrNull() ?: 0.0
        return FluidDefaults.gasPresets.find { it.name == s.tpGasPresetName }?.viscosity ?: 0.0
    }

    private fun getEffectiveDensity(s: FlowUiState): Double {
        if (s.flowMedium == FlowMedium.TWO_PHASE) {
            val rhoL = getTPLiquidDensity(s)
            val rhoG = getTPGasDensity(s)
            val x = s.tpQuality.toDoubleOrNull() ?: 0.0
            if (rhoL <= 0 || rhoG <= 0) return if (rhoL > 0) rhoL else if (rhoG > 0) rhoG else 0.0
            return 1.0 / (x / rhoG + (1.0 - x) / rhoL)
        }
        val base = getDensity(s)
        if (s.flowMedium != FlowMedium.GAS) return base
        if (base <= 0) return 0.0
        
        val p1Bar = s.gasInletPressure.toDoubleOrNull() ?: 1.01325
        val pRefBar = 1.01325
        val preset = s.presets.find { it.name == s.selectedPresetName }
        val tRefC = preset?.temperatureC ?: 20.0
        val tActualC = s.gasTempOverride.toDoubleOrNull() ?: tRefC
        val tRefK = tRefC + 273.15
        val tActualK = tActualC + 273.15
        val z = getGasZ(s)
        
        return base * (p1Bar / pRefBar) * (tRefK / tActualK) / z
    }

    private fun getViscosity(s: FlowUiState): Double {
        if (s.selectedPresetName == "Custom") return s.customViscosity.toDoubleOrNull() ?: 0.0
        return s.presets.find { it.name == s.selectedPresetName }?.viscosity ?: 0.0
    }

    private fun getGasGamma(s: FlowUiState): Double {
        if (s.gasGammaOverride.isNotEmpty()) return s.gasGammaOverride.toDoubleOrNull() ?: 1.4
        val preset = s.presets.find { it.name == s.selectedPresetName }
        return preset?.gamma ?: 1.4
    }

    private fun getGasZ(s: FlowUiState): Double {
        if (s.gasZOverride.isNotEmpty()) return s.gasZOverride.toDoubleOrNull() ?: 1.0
        val preset = s.presets.find { it.name == s.selectedPresetName }
        return preset?.zFactor ?: 1.0
    }

    private fun getGasRSpecific(s: FlowUiState): Double? {
        val preset = s.presets.find { it.name == s.selectedPresetName } ?: return null
        if (preset.density <= 0) return null
        val tRefK = preset.temperatureC + 273.15
        return 101325.0 / (preset.density * tRefK)
    }

    private fun calcPump() {
        val s = _pumpState.value
        val Q = s.flowRate.toDoubleOrNull()
        val H = s.totalHead.toDoubleOrNull()
        if (Q == null || H == null) {
            _pumpState.value = s.copy(hydraulicPower = "", shaftPower = "", npsha = "", error = null)
            return
        }
        val Qm3s = UnitConverter.convert(Q, s.flowRateUnit, FlowUnits.baseVolumetric)
        val Hm = UnitConverter.convert(H, s.headUnit, PumpUnits.baseHead)
        val rho = getPumpDensity(s)
        val eta = (s.efficiency.toDoubleOrNull() ?: 75.0) / 100.0
        val g = 9.81

        if (rho <= 0) {
            _pumpState.value = s.copy(error = "Check fluid density")
            return
        }

        val P_hyd = PumpFormulas.hydraulicPower(rho, g, Qm3s, Hm)
        val P_shaft = PumpFormulas.shaftPower(P_hyd, eta)
        val pAtmBar = s.atmosphericPressure.toDoubleOrNull() ?: 1.01325
        val pVapBar = getVaporPressureBar(s)
        val z = s.suctionElevation.toDoubleOrNull() ?: 0.0
        val hf = s.suctionFrictionLoss.toDoubleOrNull() ?: 0.0
        val pAtmPa = pAtmBar * 1e5
        val pVapPa = pVapBar * 1e5
        val npshaVal = PumpFormulas.npsha(pAtmPa, pVapPa, rho, g, z, hf)

        _pumpState.value = s.copy(
            hydraulicPower = formatSci(P_hyd),
            shaftPower = formatSci(P_shaft),
            npsha = formatSci(npshaVal),
            error = if (npshaVal < 0) "NPSHa negative — check suction conditions" else null
        )
    }

    private fun calcCompressor() {
        val s = _pumpState.value
        val Q = s.cmpFlowRate.toDoubleOrNull()
        val P1 = s.inletPressure.toDoubleOrNull()
        val P2 = s.outletPressure.toDoubleOrNull()
        val T1 = s.inletTemperature.toDoubleOrNull()
        if (Q == null || P1 == null || P2 == null || T1 == null) {
            _pumpState.value = s.copy(dischargeTemperature = "", compressorPower = "", error = null)
            return
        }
        val Qm3s = UnitConverter.convert(Q, s.cmpFlowUnit, FlowUnits.baseVolumetric)
        val P1Bar = UnitConverter.convert(P1, s.pressureUnit, PumpUnits.basePress)
        val P2Bar = UnitConverter.convert(P2, s.pressureUnit, PumpUnits.basePress)
        val P1Pa = P1Bar * 1e5
        val P2Pa = P2Bar * 1e5
        if (P1Pa <= 0 || P2Pa <= P1Pa) {
            _pumpState.value = s.copy(error = "P2 must exceed P1")
            return
        }
        val PR = P2Pa / P1Pa
        val gamma = s.gamma.toDoubleOrNull() ?: 1.4
        val Z = s.compressibilityZ.toDoubleOrNull() ?: 1.0
        val eta = (s.isentropicEff.toDoubleOrNull() ?: 85.0) / 100.0
        val T1K = when {
            s.tempUnit.name == "K" -> T1
            s.tempUnit.symbol.contains("F") -> (T1 - 32.0) * 5.0 / 9.0 + 273.15
            else -> T1 + 273.15
        }
        val T2K = CompressorFormulas.dischargeTemperature(T1K, PR, gamma)

        val powerW = CompressorFormulas.isentropicPower(Z, P1Pa, Qm3s, gamma, eta, PR)
        val powerKW = powerW / 1000.0

        val t2Fmt = when {
            s.tempUnit.name == "K" -> T2K
            s.tempUnit.symbol.contains("F") -> (T2K - 273.15) * 9.0 / 5.0 + 32.0
            else -> T2K - 273.15
        }
        _pumpState.value = s.copy(
            dischargeTemperature = formatSci(t2Fmt),
            compressorPower = formatSci(powerKW),
            error = null
        )
    }

    private fun calcCv() {
        val s = _pumpState.value
        val Q = s.valveFlowRate.toDoubleOrNull() ?: run { _pumpState.value = s.copy(cvResult = ""); return }
        val dP = s.valveDeltaP.toDoubleOrNull() ?: run { _pumpState.value = s.copy(cvResult = ""); return }
        if (dP <= 0) return
        val sg = s.valveSg.toDoubleOrNull() ?: 1.0

        val dP_bar = UnitConverter.convert(dP, s.valvePressUnit, PumpUnits.basePress)
        val dPsi = dP_bar * 14.5038

        val qM3s = UnitConverter.convert(Q, s.valveFlowUnit, FlowUnits.baseVolumetric)
        val qGpm = qM3s / 0.00006309
        val cv = if (dPsi <= 0) null else ValveFormulas.cvLiquid(qGpm, sg, dPsi)
        if (cv != null) {
            _pumpState.value = s.copy(cvResult = formatSci(cv), error = null)
        }
    }

    private fun calcRestriction() {
        val s = _pumpState.value
        val pipeIdRaw = s.restrictionPipeId.toDoubleOrNull()
        val orificeIdRaw = s.restrictionOrificeId.toDoubleOrNull()
        val dPRaw = s.restrictionDeltaP.toDoubleOrNull()
        if (pipeIdRaw == null || orificeIdRaw == null || dPRaw == null || pipeIdRaw <= 0 || orificeIdRaw <= 0 || dPRaw <= 0) {
            _pumpState.value = s.copy(restrictionResult = "", error = null); return
        }
        val pipeIdMm = UnitConverter.convert(pipeIdRaw, s.restrictionDiameterUnit, ConversionUnit("mm", "mm", 1.0, isSi = true))
        val orificeIdMm = UnitConverter.convert(orificeIdRaw, s.restrictionDiameterUnit, ConversionUnit("mm", "mm", 1.0, isSi = true))
        val beta = orificeIdMm / pipeIdMm
        if (beta <= 0 || beta >= 1) return
        val dPbar = UnitConverter.convert(dPRaw, s.restrictionPressUnit, PumpUnits.basePress)
        val dPpa = dPbar * 1e5
        val rho = s.restrictionDensity.toDoubleOrNull() ?: 1000.0
        val rhoConverted = UnitConverter.convert(rho, s.restrictionDensityUnit, ConversionUnit("kg/m\u00b3", "kg/m\u00b3", 1.0, isSi = true))
        val A2 = PI * (orificeIdMm / 2000.0).pow(2)
        val Cd = RestrictionFormulas.orificeCd(beta, pipeIdMm)
        val qm3s = RestrictionFormulas.massFlow(Cd, A2, beta, dPpa, rhoConverted)
        val flow = qm3s * 3600.0
        _pumpState.value = s.copy(
            restrictionResult = formatSci(flow) + " m\u00b3/h",
            error = null
        )
    }

    private fun getPumpDensity(s: PumpUiState): Double {
        if (s.selectedPresetName == "Custom") return s.customDensity.toDoubleOrNull() ?: 0.0
        return FluidDefaults.presets.find { it.name == s.selectedPresetName }?.density ?: 0.0
    }

    private fun getVaporPressureBar(s: PumpUiState): Double {
        if (s.vaporPressure.isNotEmpty()) {
            val p = s.vaporPressure.toDoubleOrNull()
            if (p != null) return UnitConverter.convert(p, s.vaporPressureUnit, PumpUnits.basePress)
        }
        val preset = FluidDefaults.presets.find { it.name == s.selectedPresetName } ?: return 0.0
        val t = preset.temperatureC
        return antoineWaterBar(t)
    }

    private fun antoineWaterBar(tempC: Double): Double {
        val A = 8.07131; val B = 1730.63; val C = 233.426
        val pMmHg = 10.0.pow(A - B / (C + tempC))
        return pMmHg * 0.00133322
    }

    private fun convertValue(value: String, fromUnit: ConversionUnit, toUnit: ConversionUnit): String {
        val num = value.toDoubleOrNull() ?: return value
        val converted = UnitConverter.convert(num, fromUnit, toUnit)
        return formatSci(converted)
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
