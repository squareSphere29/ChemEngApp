package com.chemeng.app.ui.flow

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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chemeng.app.R
import com.chemeng.app.data.conversion.ConversionUnit
import com.chemeng.app.data.flow.ValvePresets
import com.chemeng.app.data.fluid.FluidDefaults
import com.chemeng.app.data.fluid.FluidPreset
import com.chemeng.app.navigation.LocalFlowSubMode
import com.chemeng.app.ui.components.FlowResultCard
import com.chemeng.app.ui.components.FluidPresetSelector
import com.chemeng.app.ui.components.NumberField
import com.chemeng.app.ui.components.UnitDropdown

@Composable
fun FlowScreen(
    subMode: FlowSubMode = LocalFlowSubMode.current,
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

        val tpLiquidPresets = remember(state.customPresets) { FluidDefaults.liquidPresets + state.customPresets.filter { !it.isGas } }
        val tpGasPresets = remember(state.customPresets) { FluidDefaults.gasPresets + state.customPresets.filter { it.isGas } }
        val singlePresets = remember(state.customPresets) { if (state.flowMedium == FlowMedium.GAS) FluidDefaults.gasPresets + state.customPresets.filter { it.isGas } else FluidDefaults.liquidPresets + state.customPresets.filter { !it.isGas } }

        // Phase-specific Inputs
        if (state.flowMedium == FlowMedium.TWO_PHASE) {
            Text("Gas Mass Fraction (Quality)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            NumberField(state.tpQuality, { viewModel.setTpQuality(it) }, "Quality x", modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Liquid Phase", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Column(Modifier.fillMaxWidth()) {
                        FluidPresetSelector(tpLiquidPresets, state.tpLiquidPresetName, { viewModel.setTpLiquidPreset(it) })
                    }
                    if (state.tpLiquidPresetName == "Custom") {
                        Spacer(Modifier.height(8.dp))
                        NumberField(state.tpCustomLiquidDensity, { viewModel.setTpCustomLiquidDensity(it) }, "Density", suffix = "kg/m\u00b3")
                        NumberField(state.tpCustomLiquidViscosity, { viewModel.setTpCustomLiquidViscosity(it) }, "Viscosity", suffix = "Pa\u00b7s")
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text("Gas Phase", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Column(Modifier.fillMaxWidth()) {
                        FluidPresetSelector(tpGasPresets, state.tpGasPresetName, { viewModel.setTpGasPreset(it) })
                    }
                    if (state.tpGasPresetName == "Custom") {
                        Spacer(Modifier.height(8.dp))
                        NumberField(state.tpCustomGasDensity, { viewModel.setTpCustomGasDensity(it) }, "Density", suffix = "kg/m\u00b3")
                        NumberField(state.tpCustomGasViscosity, { viewModel.setTpCustomGasViscosity(it) }, "Viscosity", suffix = "Pa\u00b7s")
                    }
                }
            }
        } else {
            FluidPresetSelector(singlePresets, state.selectedPresetName, { viewModel.selectPreset(it) })
            if (state.selectedPresetName == "Custom") {
                NumberField(state.customDensity, { viewModel.setCustomDensity(it) }, "Density", suffix = "kg/m\u00b3")
                NumberField(state.customViscosity, { viewModel.setCustomViscosity(it) }, "Viscosity", suffix = "Pa\u00b7s")
                if (state.customDensity.isNotEmpty() && state.customViscosity.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        NumberField(state.customFluidSaveName, { viewModel.setCustomFluidSaveName(it) }, "Save as...", Modifier.weight(1f))
                        FilledTonalButton(onClick = { viewModel.saveCustomFluid() }) { Text("Save") }
                    }
                }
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

        // Saved custom fluids
        if (state.customPresets.isNotEmpty()) {
            Spacer(Modifier.height(10.dp)); Text("Saved Fluids", style = MaterialTheme.typography.titleMedium)
            state.customPresets.filter { it.isGas == (state.flowMedium == FlowMedium.GAS) || state.flowMedium == FlowMedium.TWO_PHASE }.forEach { p ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${p.name} (\u03C1=${p.density}, \u03BC=${p.viscosity})", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    IconButton(onClick = { viewModel.deleteCustomFluid(p.name) }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Close, "Delete ${p.name}", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp)) }
                }
            }
        }

        // Shared Geometry
        Spacer(Modifier.height(10.dp)); Text("Pipe Geometry", style = MaterialTheme.typography.titleMedium)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            NumberField(state.pipeDiameter, { viewModel.setPipeDiameter(it) }, "Diameter", Modifier.weight(1f))
            UnitDropdown(state.diameterUnit, FlowUnits.diameterUnits, { viewModel.setDiameterUnit(it) }, "Unit", Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(state.pipeLength, { viewModel.setPipeLength(it) }, "Length", Modifier.weight(1f), "m")
            NumberField(state.pipeRoughness, { viewModel.setPipeRoughness(it) }, "Roughness", Modifier.weight(1f), "mm")
        }
        Text("Defaults: L = 1 m, ε = 0 mm", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, top = 2.dp))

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
            val units = when (state.inputMode) {
                FlowInputMode.VELOCITY -> FlowUnits.velocityUnits
                FlowInputMode.VOLUMETRIC -> if (state.flowMedium == FlowMedium.GAS) FlowUnits.gasVolumetricUnits else FlowUnits.volumetricUnits
                else -> FlowUnits.massUnits
            }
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
    val mainState by viewModel.state.collectAsState()
    Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(selected = ps.medium == PumpMedium.PUMP, onClick = { viewModel.setPumpMedium(PumpMedium.PUMP) }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("Pump") }
            SegmentedButton(selected = ps.medium == PumpMedium.COMPRESSOR, onClick = { viewModel.setPumpMedium(PumpMedium.COMPRESSOR) }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("Compressor") }
        }
        Spacer(Modifier.height(10.dp))
        if (ps.medium == PumpMedium.PUMP) PumpInputs(ps, viewModel, mainState.customPresets) else CompressorInputs(ps, viewModel, mainState.customPresets)
        ps.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp)) }
    }
}

@Composable
private fun PumpInputs(ps: PumpUiState, viewModel: FlowViewModel, customPresets: List<FluidPreset> = emptyList()) {
    if (ps.hydraulicPower.isNotEmpty()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowResultCard("Hydraulic Power", "${ps.hydraulicPower} kW", "", Modifier.weight(1f))
            FlowResultCard("Shaft Power", "${ps.shaftPower} kW", "", Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        FlowResultCard("NPSH Available", "${ps.npsha} m", "", Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
    }
    val pumpLiquidPresets = remember(customPresets) { FluidDefaults.liquidPresets + customPresets.filter { !it.isGas } }
    Text("Fluid", style = MaterialTheme.typography.titleMedium)
    FluidPresetSelector(pumpLiquidPresets, ps.selectedPresetName, { viewModel.setPumpPreset(it) })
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
private fun CompressorInputs(ps: PumpUiState, viewModel: FlowViewModel, customPresets: List<FluidPreset> = emptyList()) {
    if (ps.compressorPower.isNotEmpty()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FlowResultCard("Power Required", "${ps.compressorPower} kW", "", Modifier.weight(1f))
            FlowResultCard("Discharge Temp", "${ps.dischargeTemperature} ${if (ps.tempUnit.symbol.contains("F")) "\u00b0F" else "\u00b0C"}", "", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
    }
    val cmpGasPresets = remember(customPresets) { FluidDefaults.gasPresets + customPresets.filter { it.isGas } }
    FluidPresetSelector(cmpGasPresets, ps.cmpSelectedPresetName, { viewModel.setCmpPreset(it) })
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(ps.cmpFlowRate, { viewModel.setCmpFlowRate(it) }, "Flow Rate", Modifier.weight(1f))
        UnitDropdown(ps.cmpFlowUnit, FlowUnits.gasVolumetricUnits, { viewModel.setCmpFlowUnit(it) }, "Unit", Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(ps.inletPressure, { viewModel.setInletPressure(it) }, "Inlet P1", Modifier.weight(1f))
        NumberField(ps.outletPressure, { viewModel.setOutletPressure(it) }, "Outlet P2", Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(ps.inletTemperature, { viewModel.setInletTemperature(it) }, "Temp T1", Modifier.weight(1f))
        Column(Modifier.weight(1f)) {
            Spacer(Modifier.height(4.dp))
            SingleChoiceSegmentedButtonRow {
                PumpUnits.tempUnits.forEachIndexed { index, unit ->
                    SegmentedButton(
                        selected = ps.tempUnit.name == unit.name,
                        onClick = { viewModel.setCmpTempUnit(unit) },
                        shape = SegmentedButtonDefaults.itemShape(index, PumpUnits.tempUnits.size)
                    ) { Text(unit.name) }
                }
            }
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(ps.gamma, { viewModel.setGamma(it) }, "\u03B3", Modifier.weight(1f))
        NumberField(ps.compressibilityZ, { viewModel.setCompressibilityZ(it) }, "Z", Modifier.weight(1f))
    }
    NumberField(ps.isentropicEff, { viewModel.setIsentropicEff(it) }, "Efficiency", suffix = "%")
}

@Composable
private fun ValveScreenContent(viewModel: FlowViewModel, padding: PaddingValues) {
    val vs by viewModel.valveState.collectAsState()
    LaunchedEffect(Unit) { viewModel.carryOverFromPipeFlow() }
    Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
        // Liquid / Gas
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(selected = !vs.isGas, onClick = { viewModel.setValveMedium(false) }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("Liquid") }
            SegmentedButton(selected = vs.isGas, onClick = { viewModel.setValveMedium(true) }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("Gas") }
        }
        Spacer(Modifier.height(10.dp))
        // K / Cv
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(selected = vs.inputMode == ValveInputMode.K_FACTOR, onClick = { viewModel.setValveInputMode(ValveInputMode.K_FACTOR) }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("K-factor") }
            SegmentedButton(selected = vs.inputMode == ValveInputMode.CV, onClick = { viewModel.setValveInputMode(ValveInputMode.CV) }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("Cv") }
        }
        Spacer(Modifier.height(10.dp))
        // Valve preset dropdown
        var presetExpanded by remember { mutableStateOf(false) }
        var presetWidth by remember { mutableIntStateOf(0) }
        val pDensity = LocalDensity.current
        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().onSizeChanged { presetWidth = it.width }) {
                OutlinedButton(onClick = { presetExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(vs.selectedValvePresetName ?: "Select valve...", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                }
            }
            DropdownMenu(presetExpanded, { presetExpanded = false }, modifier = Modifier.width(with(pDensity) { presetWidth.toDp() })) {
                ValvePresets.valves.sortedBy { it.name }.forEach { v ->
                    DropdownMenuItem(text = { Text("${v.name} (K=${v.baseK}${if (v.typicalCv != null) ", Cv~${v.typicalCv}" else ""})") }, onClick = { viewModel.setValvePreset(v.name); presetExpanded = false })
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        // Direct K
        if (vs.inputMode == ValveInputMode.K_FACTOR) {
            NumberField(vs.directK, { viewModel.setValveDirectK(it) }, "K (if no preset)", Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(10.dp))
        // Volumetric flow + unit
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(vs.volumetricFlow, { viewModel.setValveFlowRate(it) }, "Flow rate", Modifier.weight(1f))
            UnitDropdown(vs.flowUnit, if (vs.isGas) FlowUnits.gasVolumetricUnits else FlowUnits.volumetricUnits, { viewModel.setValveFlowUnit(it) }, "Unit", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        // Density + Viscosity
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(vs.density, { viewModel.setValveDensity(it) }, "Density (kg/m\u00b3)", Modifier.weight(1f))
            NumberField(vs.viscosity, { viewModel.setValveViscosity(it) }, "Viscosity (Pa\u00b7s)", Modifier.weight(1f))
        }
        Text("Set fluid in Pipe Flow then switch tab to carry over", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp))
        Spacer(Modifier.height(10.dp))
        // Pipe diameter + unit
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(vs.pipeDiameter, { viewModel.setValveDiameter(it) }, "Pipe Diameter", Modifier.weight(1f))
            UnitDropdown(vs.diameterUnit, FlowUnits.diameterUnits, { viewModel.setValveDiameterUnit(it) }, "Unit", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        // Cv mode: Cv/Kv unit + SG
        if (vs.inputMode == ValveInputMode.CV) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(vs.directCv, { viewModel.setValveDirectCv(it) }, "Cv / Kv", Modifier.weight(1f))
                UnitDropdown(vs.valveCvUnit, ValveCvUnits.options, { viewModel.setValveCvUnit(it) }, "", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            NumberField(vs.sg, { viewModel.setValveSg(it) }, "SG", Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
        }
        // Gas: upstream pressure
        if (vs.isGas) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(vs.upstreamPressure, { viewModel.setValveUpstreamPressure(it) }, "Upstream P", Modifier.weight(1f))
                UnitDropdown(vs.pressUnit, PumpUnits.pressUnits, { viewModel.setValvePressUnit(it) }, "", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
        }
        // Results
        if (vs.error != null) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFCDD2))) {
                Text(vs.error!!, color = Color(0xFFB71C1C), modifier = Modifier.padding(12.dp))
            }
            Spacer(Modifier.height(10.dp))
        }
        if (vs.deltaP.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowResultCard("\u0394P", "${vs.deltaP} bar", "", Modifier.weight(1f))
                if (vs.reynolds.isNotEmpty()) {
                    val rc = when { vs.regime == "LAMINAR" -> Color(0xFF2E7D32); vs.regime == "TRANSITIONAL" -> Color(0xFFE65100); else -> Color(0xFFC62828) }
                    ReCard("Reynolds Number", vs.reynolds, vs.regime, rc, Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(6.dp))
            if (vs.effectiveK.isNotEmpty()) {
                FlowResultCard("Effective K", vs.effectiveK, "", Modifier.fillMaxWidth())
                Spacer(Modifier.height(6.dp))
            }
            if (vs.warning != null) {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))) {
                    Text("\u26A0 ${vs.warning!!}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFE65100), modifier = Modifier.padding(12.dp))
                }
            }
        }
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
    var width by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().onSizeChanged { width = it.width }) {
            OutlinedTextField("", {}, readOnly = true, label = { Text("Add Fitting") }, trailingIcon = { Icon(Icons.Default.ArrowDropDown, null, Modifier.clickable { expanded = true }) }, modifier = Modifier.fillMaxWidth(), enabled = false, colors = OutlinedTextFieldDefaults.colors(disabledTextColor = MaterialTheme.colorScheme.onSurface, disabledBorderColor = MaterialTheme.colorScheme.outline))
        }
        DropdownMenu(expanded, { expanded = false }, modifier = Modifier.width(with(density) { width.toDp() })) {
            presets.sortedBy { it.name }.forEach { f -> DropdownMenuItem(text = { Text("${f.name} (K=${f.kFactor})") }, onClick = { onAdd(f.copy(quantity = 1)); expanded = false }) }
        }
    }
    fittings.forEachIndexed { i, f ->
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(f.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text("K=${f.kFactor}", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(f.quantity.toString(), { s -> s.toIntOrNull()?.let { if (it > 0) onQty(i, it) } }, label = { Text("Qty") }, modifier = Modifier.width(72.dp).height(64.dp), singleLine = true)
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
