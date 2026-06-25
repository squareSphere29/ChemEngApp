package com.chemeng.app.ui.flow

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chemeng.app.R
import com.chemeng.app.data.conversion.ConversionUnit
import com.chemeng.app.data.fluid.FluidDefaults
import com.chemeng.app.ui.components.FlowResultCard
import com.chemeng.app.ui.components.FluidPresetSelector
import com.chemeng.app.ui.components.NumberField
import com.chemeng.app.ui.components.UnitDropdown

@Composable
fun FlowScreen(
    subMode: FlowSubMode = FlowSubMode.PIPE,
    onDrawerOpen: () -> Unit = {},
    viewModel: FlowViewModel = viewModel()
) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDrawerOpen) { Icon(Icons.Default.Menu, "Menu", tint = MaterialTheme.colorScheme.onPrimary) }
                    Text(text = "Flow", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                }
            }
        }
    ) { padding ->
        when (subMode) {
            FlowSubMode.PIPE -> PipeFlowContent(viewModel, padding)
            FlowSubMode.PUMP -> PumpSizingContent(viewModel, padding)
            FlowSubMode.VALVES -> ValveScreenContent(viewModel, padding)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PipeFlowContent(viewModel: FlowViewModel, padding: PaddingValues) {
    val state by viewModel.state.collectAsState()
    Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            FlowMedium.entries.forEachIndexed { i, fm ->
                SegmentedButton(selected = state.flowMedium == fm, onClick = { viewModel.setFlowMedium(fm) }, shape = SegmentedButtonDefaults.itemShape(i, 3), colors = SegmentedButtonDefaults.colors(activeContainerColor = MaterialTheme.colorScheme.primary, activeContentColor = MaterialTheme.colorScheme.onPrimary)) {
                    Text(fm.name.replace("_", "-").lowercase().replaceFirstChar { it.uppercase() })
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        
        // Results Section
        val regime = state.flowRegime
        if (state.reynoldsNumber.isNotEmpty() && regime != null) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReCard("Reynolds Number (Re)", state.reynoldsNumber, regime.name, when (regime) { FlowRegime.LAMINAR -> Color(0xFF2E7D32); FlowRegime.TRANSITIONAL -> Color(0xFFE65100); else -> Color(0xFFC62828) }, Modifier.weight(1f))
                FlowResultCard(if (state.flowMedium == FlowMedium.TWO_PHASE) "Two-Phase \u0394P" else "Pressure Drop (\u0394P)", "${state.pressureDrop.ifEmpty { "0" }} bar", "", Modifier.weight(1f))
            }
            if (state.flowMedium == FlowMedium.GAS && state.gasChokedFlag.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFCDD2))) {
                    Text("\u26A0 ${state.gasChokedFlag}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFB71C1C), modifier = Modifier.padding(12.dp))
                }
            }
            if (state.flowMedium == FlowMedium.LIQUID && state.headLoss.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                HeadLossCard(state.headLoss, state.fittings.sumOf { it.kFactor * it.quantity })
            }
            if (state.flowMedium == FlowMedium.TWO_PHASE) {
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.tpLiquidRe.isNotEmpty()) FlowResultCard("Re (liquid alone)", state.tpLiquidRe, "", Modifier.weight(1f))
                    if (state.tpGasRe.isNotEmpty()) FlowResultCard("Re (gas alone)", state.tpGasRe, "", Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.tpLiquidOnlyDP.isNotEmpty()) FlowResultCard("\u0394P_L (liq alone)", "${state.tpLiquidOnlyDP} bar", "", Modifier.weight(1f))
                    if (state.tpGasOnlyDP.isNotEmpty()) FlowResultCard("\u0394P_G (gas alone)", "${state.tpGasOnlyDP} bar", "", Modifier.weight(1f))
                }
                if (state.tpTwoPhaseDP.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowResultCard("Flow Regimes", state.tpRegimeLabel, "", Modifier.weight(1f))
                        FlowResultCard("Chisholm C", state.tpChisholmC, "", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowResultCard("\u03C6\u2097\u00B2", state.tpTwoPhaseMultiplier, "", Modifier.weight(1f))
                        FlowResultCard("\u0394P_TP (total)", "${state.tpTwoPhaseDP} bar", "", Modifier.weight(1f))
                    }
                }
            }
            if (state.flowMedium == FlowMedium.GAS) {
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.gasMassResult.isNotEmpty()) FlowResultCard("Mass Flow (\u1e41)", "${state.gasMassResult} kg/s", "", Modifier.weight(1f))
                    if (state.gasMachExit.isNotEmpty()) FlowResultCard("Exit Mach (Ma)", state.gasMachExit, "", Modifier.weight(1f))
                }
                if (state.gasExpansionY.isNotEmpty()) { Spacer(Modifier.height(6.dp)); FlowResultCard("Expansion Factor (Y)", state.gasExpansionY, "") }
            }
            Spacer(Modifier.height(10.dp))
        }

        // Phase-specific Inputs
        if (state.flowMedium == FlowMedium.TWO_PHASE) {
            Text("Gas Mass Fraction (Quality)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            NumberField(state.tpQuality, { viewModel.setTpQuality(it) }, "Quality x", modifier = Modifier.fillMaxWidth(), supportingText = "required (0=liq, 1=gas)")
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Liquid Phase", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    FluidPresetSelector(FluidDefaults.liquidPresets, state.tpLiquidPresetName, { viewModel.setTpLiquidPreset(it) })
                    if (state.tpLiquidPresetName == "Custom") {
                        Spacer(Modifier.height(8.dp))
                        NumberField(state.tpCustomLiquidDensity, { viewModel.setTpCustomLiquidDensity(it) }, "Density", suffix = "kg/m\u00b3")
                        NumberField(state.tpCustomLiquidViscosity, { viewModel.setTpCustomLiquidViscosity(it) }, "Viscosity", suffix = "Pa\u00b7s")
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text("Gas Phase", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    FluidPresetSelector(FluidDefaults.gasPresets, state.tpGasPresetName, { viewModel.setTpGasPreset(it) })
                    if (state.tpGasPresetName == "Custom") {
                        Spacer(Modifier.height(8.dp))
                        NumberField(state.tpCustomGasDensity, { viewModel.setTpCustomGasDensity(it) }, "Density", suffix = "kg/m\u00b3")
                        NumberField(state.tpCustomGasViscosity, { viewModel.setTpCustomGasViscosity(it) }, "Viscosity", suffix = "Pa\u00b7s")
                    }
                }
            }
        } else {
            FluidPresetSelector(if (state.flowMedium == FlowMedium.GAS) FluidDefaults.gasPresets else FluidDefaults.liquidPresets, state.selectedPresetName, { viewModel.selectPreset(it) })
            if (state.selectedPresetName == "Custom") {
                NumberField(state.customDensity, { viewModel.setCustomDensity(it) }, "Density", suffix = "kg/m\u00b3")
                NumberField(state.customViscosity, { viewModel.setCustomViscosity(it) }, "Viscosity", suffix = "Pa\u00b7s")
            }
            if (state.flowMedium == FlowMedium.GAS) {
                Spacer(Modifier.height(10.dp)); Text("Inlet Conditions", style = MaterialTheme.typography.titleMedium)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(state.gasInletPressure, { viewModel.setGasInletPressure(it) }, "Inlet P1", Modifier.weight(1f), "bar abs")
                    NumberField(state.gasOutletPressure, { viewModel.setGasOutletPressure(it) }, "Outlet P2 (opt)", Modifier.weight(1f), "bar abs")
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(state.gasGammaOverride, { viewModel.setGasGammaOverride(it) }, "\u03B3 (Cp/Cv)", Modifier.weight(1f))
                    NumberField(state.gasZOverride, { viewModel.setGasZOverride(it) }, "Z-factor", Modifier.weight(1f))
                }
            }
        }

        // Shared Geometry
        Spacer(Modifier.height(10.dp)); Text("Pipe Geometry", style = MaterialTheme.typography.titleMedium)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            NumberField(state.pipeDiameter, { viewModel.setPipeDiameter(it) }, "Diameter", Modifier.weight(1f))
            UnitDropdown(state.diameterUnit, FlowUnits.diameterUnits, { viewModel.setDiameterUnit(it) }, "Unit", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(state.pipeLength, { viewModel.setPipeLength(it) }, "Length", Modifier.weight(1f), "m", supportingText = "default=1m")
            NumberField(state.pipeRoughness, { viewModel.setPipeRoughness(it) }, "Roughness", Modifier.weight(1f), "mm", supportingText = "default=0")
        }

        if (state.flowMedium == FlowMedium.LIQUID) {
            Spacer(Modifier.height(16.dp))
            Text("Fittings (Minor Losses) K=${"%.2f".format(state.fittings.sumOf { it.kFactor * it.quantity })}", style = MaterialTheme.typography.titleMedium)
            FittingSelector(com.chemeng.app.data.flow.FittingPresets.fittings.map { FittingEntry(it.name, it.baseK) }, state.fittings, { viewModel.addFitting(it) }, { viewModel.removeFitting(it) }, { i, q -> viewModel.updateFittingQuantity(i, q) })
        }

        // Shared Flow Input
        Spacer(Modifier.height(16.dp)); Text("Flow Input", style = MaterialTheme.typography.titleMedium)
        FlowInputSelector(state.inputMode, { viewModel.setInputMode(it) })
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            val label = when (state.inputMode) { FlowInputMode.VELOCITY -> "Velocity"; FlowInputMode.VOLUMETRIC -> "Volumetric Flow"; else -> "Mass Flow" }
            val value = when (state.inputMode) { FlowInputMode.VELOCITY -> state.velocity; FlowInputMode.VOLUMETRIC -> state.volumetricFlow; else -> state.massFlow }
            val unit = when (state.inputMode) { FlowInputMode.VELOCITY -> state.velocityUnit; FlowInputMode.VOLUMETRIC -> state.volumetricUnit; else -> state.massUnit }
            val units = when (state.inputMode) { FlowInputMode.VELOCITY -> FlowUnits.velocityUnits; FlowInputMode.VOLUMETRIC -> FlowUnits.volumetricUnits; else -> FlowUnits.massUnits }
            NumberField(value, { v -> when (state.inputMode) { FlowInputMode.VELOCITY -> viewModel.setVelocity(v); FlowInputMode.VOLUMETRIC -> viewModel.setVolumetricFlow(v); else -> viewModel.setMassFlow(v) } }, label, Modifier.weight(1f))
            UnitDropdown(unit, units, { u -> when (state.inputMode) { FlowInputMode.VELOCITY -> viewModel.setVelocityUnit(u); FlowInputMode.VOLUMETRIC -> viewModel.setVolumetricUnit(u); else -> viewModel.setMassUnit(u) } }, "Unit", Modifier.weight(1f))
        }
        if (state.derivedVolFlow.isNotEmpty()) {
            Text("\u2192 Q=${state.derivedVolFlow} ${state.derivedVolumetricUnit.symbol}, \u1e41=${state.derivedMassFlow} ${state.derivedMassUnit.symbol}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun HeadLossCard(headLoss: String, totalK: Double) {
    val bg = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primaryContainer else Color(0xFFB3D4FC)
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = bg)) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Total Head Loss (h\u209c)", style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text("$headLoss m", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Text("K_total = ${"%.2f".format(totalK)}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun PumpSizingContent(viewModel: FlowViewModel, padding: PaddingValues) {
    val ps by viewModel.pumpState.collectAsState()
    Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(selected = ps.medium == PumpMedium.PUMP, onClick = { viewModel.setPumpMedium(PumpMedium.PUMP) }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("Pump") }
            SegmentedButton(selected = ps.medium == PumpMedium.COMPRESSOR, onClick = { viewModel.setPumpMedium(PumpMedium.COMPRESSOR) }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("Compressor") }
        }
        Spacer(Modifier.height(10.dp))
        if (ps.medium == PumpMedium.PUMP) PumpInputs(ps, viewModel) else CompressorInputs(ps, viewModel)
        ps.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp)) }
    }
}

@Composable
private fun PumpInputs(ps: PumpUiState, viewModel: FlowViewModel) {
    if (ps.hydraulicPower.isNotEmpty()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowResultCard("Hydraulic Power", "${ps.hydraulicPower} kW", "", Modifier.weight(1f))
            FlowResultCard("Shaft Power", "${ps.shaftPower} kW", "", Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        FlowResultCard("NPSH Available", "${ps.npsha} m", "", Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
    }
    Text("Fluid", style = MaterialTheme.typography.titleMedium)
    FluidPresetSelector(FluidDefaults.liquidPresets, ps.selectedPresetName, { viewModel.setPumpPreset(it) })
    if (ps.selectedPresetName == "Custom") NumberField(ps.customDensity, { viewModel.setPumpCustomDensity(it) }, "Density", suffix = "kg/m\u00b3")
    
    Spacer(Modifier.height(10.dp)); Text("Performance", style = MaterialTheme.typography.titleMedium)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(ps.flowRate, { viewModel.setPumpFlowRate(it) }, "Flow Rate", Modifier.weight(1f))
        UnitDropdown(ps.flowRateUnit, FlowUnits.volumetricUnits, { viewModel.setPumpFlowRateUnit(it) }, "Unit", Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(ps.totalHead, { viewModel.setPumpTotalHead(it) }, "Total Head", Modifier.weight(1f))
        UnitDropdown(ps.headUnit, PumpUnits.headUnits, { viewModel.setPumpHeadUnit(it) }, "Unit", Modifier.weight(1f))
    }
    NumberField(ps.efficiency, { viewModel.setPumpEfficiency(it) }, "Efficiency", suffix = "%")

    Spacer(Modifier.height(10.dp)); Text("NPSH Conditions", style = MaterialTheme.typography.titleMedium)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(ps.suctionElevation, { viewModel.setSuctionElevation(it) }, "Elevation", Modifier.weight(1f), "m")
        NumberField(ps.suctionFrictionLoss, { viewModel.setSuctionFrictionLoss(it) }, "Friction Loss", Modifier.weight(1f), "m")
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(ps.vaporPressure, { viewModel.setVaporPressure(it) }, "Vapor Pressure", Modifier.weight(1f))
        UnitDropdown(ps.vaporPressureUnit, PumpUnits.pressUnits, { viewModel.setVaporPressureUnit(it) }, "Unit", Modifier.weight(1f))
    }
    NumberField(ps.atmosphericPressure, { viewModel.setAtmosphericPressure(it) }, "Atm. Pressure", suffix = "bar")
}

@Composable
private fun CompressorInputs(ps: PumpUiState, viewModel: FlowViewModel) {
    if (ps.compressorPower.isNotEmpty()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowResultCard("Power Required", "${ps.compressorPower} kW", "", Modifier.weight(1f))
            FlowResultCard("Discharge Temp", "${ps.dischargeTemperature} ${if (ps.tempUnit.symbol.contains("F")) "\u00b0F" else "\u00b0C"}", "", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
    }
    FluidPresetSelector(FluidDefaults.gasPresets, ps.cmpSelectedPresetName, { viewModel.setCmpPreset(it) })
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(ps.cmpFlowRate, { viewModel.setCmpFlowRate(it) }, "Flow Rate", Modifier.weight(1f))
        UnitDropdown(ps.cmpFlowUnit, FlowUnits.volumetricUnits, { viewModel.setCmpFlowUnit(it) }, "Unit", Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(ps.inletPressure, { viewModel.setInletPressure(it) }, "Inlet P1", Modifier.weight(1f))
        NumberField(ps.outletPressure, { viewModel.setOutletPressure(it) }, "Outlet P2", Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(ps.inletTemperature, { viewModel.setInletTemperature(it) }, "Temp T1", Modifier.weight(1f))
        UnitDropdown(ps.tempUnit, PumpUnits.tempUnits, { viewModel.setCmpTempUnit(it) }, "Unit", Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(ps.gamma, { viewModel.setGamma(it) }, "\u03B3", Modifier.weight(1f))
        NumberField(ps.compressibilityZ, { viewModel.setCompressibilityZ(it) }, "Z", Modifier.weight(1f))
    }
    NumberField(ps.isentropicEff, { viewModel.setIsentropicEff(it) }, "Efficiency", suffix = "%")
}

@Composable
private fun ValveScreenContent(viewModel: FlowViewModel, padding: PaddingValues) {
    val ps by viewModel.pumpState.collectAsState()
    Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(selected = ps.valveMode == ValveMode.CV, onClick = { viewModel.setValveMode(ValveMode.CV) }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("Cv Sizing") }
            SegmentedButton(selected = ps.valveMode == ValveMode.RESTRICTION, onClick = { viewModel.setValveMode(ValveMode.RESTRICTION) }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("Restrictions") }
        }
        Spacer(Modifier.height(10.dp))
        if (ps.valveMode == ValveMode.CV) CvSizing(ps, viewModel) else RestrictionSizing(ps, viewModel)
    }
}

@Composable
private fun CvSizing(ps: PumpUiState, viewModel: FlowViewModel) {
    if (ps.cvResult.isNotEmpty()) {
        FlowResultCard("Flow Coeff (Cv)", ps.cvResult, "", Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
    }
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
        Text("Liquid only \u2014 Cv per Crane TP-410 for water at 60\u00b0F, \u0394P=1psi", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
    }
    Spacer(Modifier.height(8.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(ps.valveFlowRate, { viewModel.setValveFlowRate(it) }, "Flow Rate", Modifier.weight(1f))
        UnitDropdown(ps.valveFlowUnit, FlowUnits.volumetricUnits, { viewModel.setValveFlowUnit(it) }, "Unit", Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        NumberField(ps.valveSg, { viewModel.setValveSg(it) }, "SG", Modifier.weight(1f))
        NumberField(ps.valveDeltaP, { viewModel.setValveDeltaP(it) }, "\u0394P", Modifier.weight(1f))
        UnitDropdown(ps.valvePressUnit, PumpUnits.pressUnits, { viewModel.setValvePressUnit(it) }, "", Modifier.weight(0.7f))
    }
}

@Composable
private fun RestrictionSizing(ps: PumpUiState, viewModel: FlowViewModel) {
    if (ps.restrictionResult.isNotEmpty()) {
        FlowResultCard("Flow Rate", ps.restrictionResult, "", Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
    }
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        RestrictionType.entries.forEachIndexed { i, rt ->
            SegmentedButton(selected = ps.restrictionType == rt, onClick = { viewModel.setRestrictionType(rt) }, shape = SegmentedButtonDefaults.itemShape(i, 3)) { Text(rt.name.lowercase().replaceFirstChar { it.uppercase() }) }
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(ps.restrictionPipeId, { viewModel.setRestrictionPipeId(it) }, "Pipe ID", Modifier.weight(1f))
        NumberField(ps.restrictionOrificeId, { viewModel.setRestrictionOrificeId(it) }, "Orifice ID", Modifier.weight(1f))
        UnitDropdown(ps.restrictionDiameterUnit, listOf(ConversionUnit("mm", "mm", 1.0, isSi = true), ConversionUnit("in", "in", 25.4)), { viewModel.setRestrictionDiameterUnit(it) }, "", Modifier.weight(0.7f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(ps.restrictionDeltaP, { viewModel.setRestrictionDeltaP(it) }, "\u0394P", Modifier.weight(1f))
        UnitDropdown(ps.restrictionPressUnit, PumpUnits.pressUnits, { viewModel.setRestrictionPressUnit(it) }, "", Modifier.weight(0.7f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(ps.restrictionDensity, { viewModel.setRestrictionDensity(it) }, "Density", Modifier.weight(1f))
        UnitDropdown(ps.restrictionDensityUnit, listOf(ConversionUnit("kg/m\u00b3", "kg/m\u00b3", 1.0, isSi = true), ConversionUnit("lb/ft\u00b3", "lb/ft\u00b3", 16.0185)), { viewModel.setRestrictionDensityUnit(it) }, "", Modifier.weight(0.7f))
    }
}

@Composable
private fun ReCard(label: String, value: String, flowRegime: String, regimeColor: Color, modifier: Modifier = Modifier) {
    val bg = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primaryContainer else Color(0xFFB3D4FC)
    Card(modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = bg)) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Text(value, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = regimeColor, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Text(flowRegime, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = regimeColor, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun FittingSelector(presets: List<FittingEntry>, fittings: List<FittingEntry>, onAdd: (FittingEntry) -> Unit, onRemove: (Int) -> Unit, onQty: (Int, Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OutlinedTextField("", {}, readOnly = true, label = { Text("Add Fitting") }, trailingIcon = { Icon(Icons.Default.ArrowDropDown, null, Modifier.clickable { expanded = true }) }, modifier = Modifier.fillMaxWidth(), enabled = false, colors = OutlinedTextFieldDefaults.colors(disabledTextColor = MaterialTheme.colorScheme.onSurface, disabledBorderColor = MaterialTheme.colorScheme.outline))
        DropdownMenu(expanded, { expanded = false }) {
            presets.sortedBy { it.name }.forEach { f -> DropdownMenuItem(text = { Text("${f.name} (K=${f.kFactor})") }, onClick = { onAdd(f.copy(quantity = 1)); expanded = false }) }
        }
    }
    fittings.forEachIndexed { i, f ->
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(f.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text("K=${f.kFactor}", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(f.quantity.toString(), { s -> s.toIntOrNull()?.let { if (it > 0) onQty(i, it) } }, label = { Text("Qty") }, modifier = Modifier.width(72.dp), singleLine = true)
            IconButton(onClick = { onRemove(i) }) { Icon(Icons.Default.Close, "Remove", tint = MaterialTheme.colorScheme.error) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FlowInputSelector(selected: FlowInputMode, onSelected: (FlowInputMode) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        FlowInputMode.entries.forEachIndexed { i, mode ->
            SegmentedButton(
                selected = mode == selected,
                onClick = { onSelected(mode) },
                shape = SegmentedButtonDefaults.itemShape(i, FlowInputMode.entries.size)
            ) { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
        }
    }
}
