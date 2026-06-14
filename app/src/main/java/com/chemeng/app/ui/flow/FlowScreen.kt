package com.chemeng.app.ui.flow

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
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
            Surface(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDrawerOpen) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Open navigation",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Text(
                        text = "Flow",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    ) { padding ->
        when (subMode) {
            FlowSubMode.PIPE -> PipeFlowContent(viewModel, padding)
            FlowSubMode.PUMP -> PumpSizingContent(viewModel, padding)
            FlowSubMode.VALVES -> ValveContent(viewModel, padding)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PipeFlowContent(
    viewModel: FlowViewModel,
    padding: androidx.compose.foundation.layout.PaddingValues
) {
    val state by viewModel.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            FlowMedium.entries.forEachIndexed { i, fm ->
                SegmentedButton(
                    selected = state.flowMedium == fm,
                    onClick = { viewModel.setFlowMedium(fm) },
                    shape = SegmentedButtonDefaults.itemShape(index = i, count = FlowMedium.entries.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.primary,
                        activeContentColor = MaterialTheme.colorScheme.onPrimary,
                        inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) { Text(fm.name.replace("_", "-").lowercase().replaceFirstChar { it.uppercase() }) }
            }
        }

        Spacer(Modifier.height(12.dp))

        when (state.flowMedium) {
            FlowMedium.LIQUID -> LiquidContent(state, viewModel)
            FlowMedium.GAS -> GasContent(state, viewModel)
            FlowMedium.TWO_PHASE -> TwoPhaseContent(state, viewModel)
        }
    }
}

private fun getGammaFromPreset(state: FlowUiState): Double {
    val preset = FluidDefaults.gasPresets.find { it.name == state.selectedPresetName }
    if (state.gasGammaOverride.isNotEmpty()) {
        return state.gasGammaOverride.toDoubleOrNull() ?: preset?.gamma ?: 1.4
    }
    return preset?.gamma ?: 1.4
}

private fun getZFromPreset(state: FlowUiState): Double {
    val preset = FluidDefaults.gasPresets.find { it.name == state.selectedPresetName }
    if (state.gasZOverride.isNotEmpty()) {
        return state.gasZOverride.toDoubleOrNull() ?: preset?.zFactor ?: 1.0
    }
    return preset?.zFactor ?: 1.0
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GasContent(
    state: FlowUiState,
    viewModel: FlowViewModel
) {
        val regime = state.flowRegime
        if (state.reynoldsNumber.isNotEmpty() && regime != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReCard(
                    label = "Reynolds Number (Re)",
                    value = state.reynoldsNumber,
                    flowRegime = regime.name,
                    regimeColor = when (regime) {
                        FlowRegime.LAMINAR -> Color(0xFF2E7D32)
                        FlowRegime.TRANSITIONAL -> Color(0xFFE65100)
                        FlowRegime.TURBULENT -> Color(0xFFC62828)
                    },
                    modifier = Modifier.weight(1f)
                )
                val dpValue = if (state.pressureDrop.isNotEmpty()) state.pressureDrop else "0"
                FlowResultCard(
                    label = "Pressure Drop (\u0394P)",
                    value = "$dpValue bar",
                    flowRegime = "",
                    modifier = Modifier.weight(1f)
                )
            }
            if (state.gasChokedFlag.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFFFCDD2)
                    )
                ) {
                    Text(
                        text = "\u26A0 ${state.gasChokedFlag}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFB71C1C),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.gasMassResult.isNotEmpty()) {
                    FlowResultCard(
                        label = "Mass Flow (\u1e41)",
                        value = "${state.gasMassResult} kg/s",
                        flowRegime = "",
                        modifier = Modifier.weight(1f)
                    )
                }
                if (state.gasMachExit.isNotEmpty()) {
                    FlowResultCard(
                        label = "Exit Mach (Ma)",
                        value = state.gasMachExit,
                        flowRegime = "",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (state.gasExpansionY.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                FlowResultCard(
                    label = "Expansion Factor (Y)",
                    value = state.gasExpansionY,
                    flowRegime = ""
                )
            }
            Spacer(Modifier.height(24.dp))
        }

        FluidPresetSelector(
            presets = FluidDefaults.gasPresets,
            selectedName = state.selectedPresetName,
            onSelected = { viewModel.selectPreset(it) }
        )

        if (state.selectedPresetName != "Custom") {
            val fluid = FluidDefaults.gasPresets.find { it.name == state.selectedPresetName }
            if (fluid != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "\u03C1 = ${fluid.density} kg/m\u00b3  \u03BC = ${fluid.viscosity} Pa\u00b7s  \u03B3 = ${fluid.gamma ?: "—"}  Z = ${fluid.zFactor ?: "—"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (state.selectedPresetName == "Custom") {
            Spacer(Modifier.height(8.dp))
            NumberField(
                value = state.customDensity,
                onValueChange = { viewModel.setCustomDensity(it) },
                label = "Density",
                suffix = "kg/m\u00b3"
            )
            Spacer(Modifier.height(8.dp))
            NumberField(
                value = state.customViscosity,
                onValueChange = { viewModel.setCustomViscosity(it) },
                label = "Dynamic Viscosity",
                suffix = "Pa\u00b7s"
            )
        }

        Spacer(Modifier.height(12.dp))
        Text("Inlet Conditions", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NumberField(
                value = state.gasInletPressure,
                onValueChange = { viewModel.setGasInletPressure(it) },
                label = "Inlet Pressure P\u2081",
                suffix = "bar abs",
                modifier = Modifier.weight(1f),
                supportingText = "required"
            )
            NumberField(
                value = state.gasOutletPressure,
                onValueChange = { viewModel.setGasOutletPressure(it) },
                label = "Outlet P\u2082 (opt)",
                suffix = "bar abs",
                modifier = Modifier.weight(1f),
                supportingText = "omit to calc"
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NumberField(
                value = state.gasGammaOverride,
                onValueChange = { viewModel.setGasGammaOverride(it) },
                label = "\u03B3 (Cp/Cv)",
                modifier = Modifier.weight(1f),
                supportingText = if (state.gasGammaOverride.isEmpty()) "preset: ${"%.2f".format(getGammaFromPreset(state))}" else null
            )
            NumberField(
                value = state.gasZOverride,
                onValueChange = { viewModel.setGasZOverride(it) },
                label = "Z-factor",
                modifier = Modifier.weight(1f),
                supportingText = if (state.gasZOverride.isEmpty()) "preset: ${"%.3f".format(getZFromPreset(state))}" else null
            )
        }

        Spacer(Modifier.height(16.dp))
        Text("Pipe Geometry", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NumberField(
                value = state.pipeDiameter,
                onValueChange = { viewModel.setPipeDiameter(it) },
                label = "Diameter",
                modifier = Modifier.weight(1f)
            )
            UnitDropdown(
                selected = state.diameterUnit,
                units = FlowUnits.diameterUnits,
                onSelected = { viewModel.setDiameterUnit(it) },
                label = "Unit",
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NumberField(
                value = state.pipeLength,
                onValueChange = { viewModel.setPipeLength(it) },
                label = "Length",
                suffix = "m",
                modifier = Modifier.weight(1f),
                supportingText = if (state.pipeLength.isEmpty()) "default: 1 m" else null
            )
            NumberField(
                value = state.pipeRoughness,
                onValueChange = { viewModel.setPipeRoughness(it) },
                label = "Roughness",
                suffix = "mm",
                modifier = Modifier.weight(1f),
                supportingText = if (state.pipeRoughness.isEmpty()) "default: 0 mm" else null
            )
        }

        Spacer(Modifier.height(16.dp))
        Text("Flow Input", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        FlowInputSelector(
            selected = state.inputMode,
            onSelected = { viewModel.setInputMode(it) }
        )
        Spacer(Modifier.height(8.dp))
        when (state.inputMode) {
            FlowInputMode.VELOCITY -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NumberField(
                        value = state.velocity,
                        onValueChange = { viewModel.setVelocity(it) },
                        label = "Velocity (actual)",
                        modifier = Modifier.weight(1f)
                    )
                    UnitDropdown(
                        selected = state.velocityUnit,
                        units = FlowUnits.velocityUnits,
                        onSelected = { viewModel.setVelocityUnit(it) },
                        label = "Unit",
                        modifier = Modifier.weight(1f)
                    )
                }
                if (state.derivedVolFlow.isNotEmpty() && state.derivedMassFlow.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "\u2192 Q = ${state.derivedVolFlow} ${state.derivedVolumetricUnit.symbol}, \u1e41 = ${state.derivedMassFlow} ${state.derivedMassUnit.symbol}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            FlowInputMode.VOLUMETRIC -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NumberField(
                        value = state.volumetricFlow,
                        onValueChange = { viewModel.setVolumetricFlow(it) },
                        label = "Volumetric Flow (actual)",
                        modifier = Modifier.weight(1f)
                    )
                    UnitDropdown(
                        selected = state.volumetricUnit,
                        units = FlowUnits.volumetricUnits,
                        onSelected = { viewModel.setVolumetricUnit(it) },
                        label = "Unit",
                        modifier = Modifier.weight(1f)
                    )
                }
                if (state.derivedVelocity.isNotEmpty() && state.derivedMassFlow.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "\u2192 v = ${state.derivedVelocity} ${state.derivedVelocityUnit.symbol}, \u1e41 = ${state.derivedMassFlow} ${state.derivedMassUnit.symbol}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            FlowInputMode.MASS -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NumberField(
                        value = state.massFlow,
                        onValueChange = { viewModel.setMassFlow(it) },
                        label = "Mass Flow",
                        modifier = Modifier.weight(1f)
                    )
                    UnitDropdown(
                        selected = state.massUnit,
                        units = FlowUnits.massUnits,
                        onSelected = { viewModel.setMassUnit(it) },
                        label = "Unit",
                        modifier = Modifier.weight(1f)
                    )
                }
                if (state.derivedVelocity.isNotEmpty() && state.derivedVolFlow.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "\u2192 v = ${state.derivedVelocity} ${state.derivedVelocityUnit.symbol}, Q = ${state.derivedVolFlow} ${state.derivedVolumetricUnit.symbol}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TwoPhaseContent(
    state: FlowUiState,
    viewModel: FlowViewModel
) {
    val regime = state.flowRegime
    if (state.reynoldsNumber.isNotEmpty() && regime != null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReCard(
                label = "Reynolds Number (Re)",
                value = state.reynoldsNumber,
                flowRegime = regime.name,
                regimeColor = when (regime) {
                    FlowRegime.LAMINAR -> Color(0xFF2E7D32)
                    FlowRegime.TRANSITIONAL -> Color(0xFFE65100)
                    FlowRegime.TURBULENT -> Color(0xFFC62828)
                },
                modifier = Modifier.weight(1f)
            )
            val dpValue = if (state.pressureDrop.isNotEmpty()) state.pressureDrop else "0"
            FlowResultCard(
                label = "Two-Phase \u0394P",
                value = "$dpValue bar",
                flowRegime = "",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (state.tpLiquidRe.isNotEmpty()) {
                FlowResultCard(
                    label = "Re (liquid alone)",
                    value = state.tpLiquidRe,
                    flowRegime = "",
                    modifier = Modifier.weight(1f)
                )
            }
            if (state.tpGasRe.isNotEmpty()) {
                FlowResultCard(
                    label = "Re (gas alone)",
                    value = state.tpGasRe,
                    flowRegime = "",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (state.tpLiquidOnlyDP.isNotEmpty()) {
                FlowResultCard(
                    label = "\u0394P_L  (liquid alone)",
                    value = "${state.tpLiquidOnlyDP} bar",
                    flowRegime = "",
                    modifier = Modifier.weight(1f)
                )
            }
            if (state.tpGasOnlyDP.isNotEmpty()) {
                FlowResultCard(
                    label = "\u0394P_G  (gas alone)",
                    value = "${state.tpGasOnlyDP} bar",
                    flowRegime = "",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.tpTwoPhaseDP.isNotEmpty() || state.tpChisholmC.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.tpRegimeLabel.isNotEmpty()) {
                    FlowResultCard(
                        label = "Flow Regimes",
                        value = state.tpRegimeLabel,
                        flowRegime = "",
                        modifier = Modifier.weight(1f)
                    )
                }
                if (state.tpChisholmC.isNotEmpty()) {
                    FlowResultCard(
                        label = "Chisholm C",
                        value = state.tpChisholmC,
                        flowRegime = "",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.tpTwoPhaseMultiplier.isNotEmpty()) {
                    FlowResultCard(
                        label = "\u03C6\u2097\u00B2",
                        value = state.tpTwoPhaseMultiplier,
                        flowRegime = "",
                        modifier = Modifier.weight(1f)
                    )
                }
                if (state.tpTwoPhaseDP.isNotEmpty()) {
                    FlowResultCard(
                        label = "\u0394P_TP (two-phase)",
                        value = "${state.tpTwoPhaseDP} bar",
                        flowRegime = "",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    Text("Gas Mass Fraction (Quality)", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    NumberField(
        value = state.tpQuality,
        onValueChange = { viewModel.setTpQuality(it) },
        label = "Quality x",
        suffix = "(0 = all liquid, 1 = all gas)",
        supportingText = if (state.tpQuality.isEmpty()) "required" else null
    )

    Spacer(Modifier.height(16.dp))
    Text("Liquid Phase", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    FluidPresetSelector(
        presets = FluidDefaults.liquidPresets,
        selectedName = state.tpLiquidPresetName,
        onSelected = { viewModel.setTpLiquidPreset(it) }
    )
    if (state.tpLiquidPresetName == "Custom") {
        Spacer(Modifier.height(8.dp))
        NumberField(
            value = state.tpCustomLiquidDensity,
            onValueChange = { viewModel.setTpCustomLiquidDensity(it) },
            label = "Density",
            suffix = "kg/m\u00b3"
        )
        Spacer(Modifier.height(8.dp))
        NumberField(
            value = state.tpCustomLiquidViscosity,
            onValueChange = { viewModel.setTpCustomLiquidViscosity(it) },
            label = "Dynamic Viscosity",
            suffix = "Pa\u00b7s"
        )
    } else {
        val fluid = FluidDefaults.liquidPresets.find { it.name == state.tpLiquidPresetName }
        if (fluid != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                "\u03C1 = ${fluid.density} kg/m\u00b3  \u03BC = ${fluid.viscosity} Pa\u00b7s",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Spacer(Modifier.height(16.dp))
    Text("Gas Phase", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    FluidPresetSelector(
        presets = FluidDefaults.gasPresets,
        selectedName = state.tpGasPresetName,
        onSelected = { viewModel.setTpGasPreset(it) }
    )
    if (state.tpGasPresetName == "Custom") {
        Spacer(Modifier.height(8.dp))
        NumberField(
            value = state.tpCustomGasDensity,
            onValueChange = { viewModel.setTpCustomGasDensity(it) },
            label = "Density",
            suffix = "kg/m\u00b3"
        )
        Spacer(Modifier.height(8.dp))
        NumberField(
            value = state.tpCustomGasViscosity,
            onValueChange = { viewModel.setTpCustomGasViscosity(it) },
            label = "Dynamic Viscosity",
            suffix = "Pa\u00b7s"
        )
    } else {
        val fluid = FluidDefaults.gasPresets.find { it.name == state.tpGasPresetName }
        if (fluid != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                "\u03C1 = ${fluid.density} kg/m\u00b3  \u03BC = ${fluid.viscosity} Pa\u00b7s  \u03B3 = ${fluid.gamma ?: "—"}  Z = ${fluid.zFactor ?: "—"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Spacer(Modifier.height(16.dp))
    Text("Pipe Geometry", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NumberField(
            value = state.pipeDiameter,
            onValueChange = { viewModel.setPipeDiameter(it) },
            label = "Diameter",
            modifier = Modifier.weight(1f)
        )
        UnitDropdown(
            selected = state.diameterUnit,
            units = FlowUnits.diameterUnits,
            onSelected = { viewModel.setDiameterUnit(it) },
            label = "Unit",
            modifier = Modifier.weight(1f)
        )
    }
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        NumberField(
            value = state.pipeLength,
            onValueChange = { viewModel.setPipeLength(it) },
            label = "Length",
            suffix = "m",
            modifier = Modifier.weight(1f),
            supportingText = if (state.pipeLength.isEmpty()) "default: 1 m" else null
        )
        NumberField(
            value = state.pipeRoughness,
            onValueChange = { viewModel.setPipeRoughness(it) },
            label = "Roughness",
            suffix = "mm",
            modifier = Modifier.weight(1f),
            supportingText = if (state.pipeRoughness.isEmpty()) "default: 0 mm" else null
        )
    }

    Spacer(Modifier.height(16.dp))
    Text("Flow Input", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    FlowInputSelector(
        selected = state.inputMode,
        onSelected = { viewModel.setInputMode(it) }
    )
    Spacer(Modifier.height(8.dp))
    when (state.inputMode) {
        FlowInputMode.VELOCITY -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NumberField(
                    value = state.velocity,
                    onValueChange = { viewModel.setVelocity(it) },
                    label = "Velocity (total)",
                    modifier = Modifier.weight(1f)
                )
                UnitDropdown(
                    selected = state.velocityUnit,
                    units = FlowUnits.velocityUnits,
                    onSelected = { viewModel.setVelocityUnit(it) },
                    label = "Unit",
                    modifier = Modifier.weight(1f)
                )
            }
            if (state.derivedVolFlow.isNotEmpty() && state.derivedMassFlow.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "\u2192 Q = ${state.derivedVolFlow} ${state.derivedVolumetricUnit.symbol}, \u1e41 = ${state.derivedMassFlow} ${state.derivedMassUnit.symbol}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        FlowInputMode.VOLUMETRIC -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NumberField(
                    value = state.volumetricFlow,
                    onValueChange = { viewModel.setVolumetricFlow(it) },
                    label = "Volumetric Flow (total)",
                    modifier = Modifier.weight(1f)
                )
                UnitDropdown(
                    selected = state.volumetricUnit,
                    units = FlowUnits.volumetricUnits,
                    onSelected = { viewModel.setVolumetricUnit(it) },
                    label = "Unit",
                    modifier = Modifier.weight(1f)
                )
            }
            if (state.derivedVelocity.isNotEmpty() && state.derivedMassFlow.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "\u2192 v = ${state.derivedVelocity} ${state.derivedVelocityUnit.symbol}, \u1e41 = ${state.derivedMassFlow} ${state.derivedMassUnit.symbol}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        FlowInputMode.MASS -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NumberField(
                    value = state.massFlow,
                    onValueChange = { viewModel.setMassFlow(it) },
                    label = "Mass Flow (total)",
                    modifier = Modifier.weight(1f)
                )
                UnitDropdown(
                    selected = state.massUnit,
                    units = FlowUnits.massUnits,
                    onSelected = { viewModel.setMassUnit(it) },
                    label = "Unit",
                    modifier = Modifier.weight(1f)
                )
            }
            if (state.derivedVelocity.isNotEmpty() && state.derivedVolFlow.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "\u2192 v = ${state.derivedVelocity} ${state.derivedVelocityUnit.symbol}, Q = ${state.derivedVolFlow} ${state.derivedVolumetricUnit.symbol}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LiquidContent(
    state: FlowUiState,
    viewModel: FlowViewModel
) {
        val regime = state.flowRegime
        if (state.reynoldsNumber.isNotEmpty() && regime != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReCard(
                        label = "Reynolds Number (Re)",
                        value = state.reynoldsNumber,
                        flowRegime = regime.name,
                        regimeColor = when (regime) {
                            FlowRegime.LAMINAR -> Color(0xFF2E7D32)
                            FlowRegime.TRANSITIONAL -> Color(0xFFE65100)
                            FlowRegime.TURBULENT -> Color(0xFFC62828)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    val dpValue = if (state.pressureDrop.isNotEmpty()) state.pressureDrop else "0"
                    FlowResultCard(
                        label = "Pressure Drop (\u0394P)",
                        value = "$dpValue bar",
                        flowRegime = "",
                        modifier = Modifier.weight(1f)
                    )
                }
                if (state.headLoss.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    val sumK = state.fittings.sumOf { it.kFactor * it.quantity }
                    val cardBlue = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primaryContainer else Color(0xFFB3D4FC)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBlue)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Total Head Loss (h\u209c)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "${state.headLoss} m",
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "K_total = ${"%.2f".format(sumK)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }

            FluidPresetSelector(
                presets = state.presets,
                selectedName = state.selectedPresetName,
                onSelected = { viewModel.selectPreset(it) }
            )

            if (state.selectedPresetName != "Custom") {
                val fluid = state.presets.find { it.name == state.selectedPresetName }
                if (fluid != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "\u03C1 = ${fluid.density} kg/m\u00b3  \u03BC = ${fluid.viscosity} Pa\u00b7s",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (state.selectedPresetName == "Custom") {
                Spacer(Modifier.height(8.dp))
                NumberField(
                    value = state.customDensity,
                    onValueChange = { viewModel.setCustomDensity(it) },
                    label = "Density",
                    suffix = "kg/m\u00b3"
                )
                Spacer(Modifier.height(8.dp))
                NumberField(
                    value = state.customViscosity,
                    onValueChange = { viewModel.setCustomViscosity(it) },
                    label = "Dynamic Viscosity",
                    suffix = "Pa\u00b7s"
                )
            }

            Spacer(Modifier.height(16.dp))
            Text("Pipe Geometry", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NumberField(
                    value = state.pipeDiameter,
                    onValueChange = { viewModel.setPipeDiameter(it) },
                    label = "Diameter",
                    modifier = Modifier.weight(1f)
                )
                UnitDropdown(
                    selected = state.diameterUnit,
                    units = FlowUnits.diameterUnits,
                    onSelected = { viewModel.setDiameterUnit(it) },
                    label = "Unit",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NumberField(
                    value = state.pipeLength,
                    onValueChange = { viewModel.setPipeLength(it) },
                    label = "Length",
                    suffix = "m",
                    modifier = Modifier.weight(1f),
                    supportingText = if (state.pipeLength.isEmpty()) "default: 1 m" else null
                )
                NumberField(
                    value = state.pipeRoughness,
                    onValueChange = { viewModel.setPipeRoughness(it) },
                    label = "Roughness",
                    suffix = "mm",
                    modifier = Modifier.weight(1f),
                    supportingText = if (state.pipeRoughness.isEmpty()) "default: 0 mm" else null
                )
            }

            Spacer(Modifier.height(16.dp))
            val totalK = state.fittings.sumOf { it.kFactor * it.quantity }
            Text(
                text = "Fittings (Minor Losses)  K = ${"%.2f".format(totalK)}",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))

            FittingSelector(
                fittingPresets = fittingPresets,
                fittings = state.fittings,
                onAddFitting = { viewModel.addFitting(it) },
                onRemoveFitting = { viewModel.removeFitting(it) },
                onUpdateQuantity = { index, qty -> viewModel.updateFittingQuantity(index, qty) }
            )

            Spacer(Modifier.height(16.dp))
            Text("Flow Input", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))

            FlowInputSelector(
                selected = state.inputMode,
                onSelected = { viewModel.setInputMode(it) }
            )

            Spacer(Modifier.height(8.dp))

            when (state.inputMode) {
                FlowInputMode.VELOCITY -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NumberField(
                            value = state.velocity,
                            onValueChange = { viewModel.setVelocity(it) },
                            label = "Velocity",
                            modifier = Modifier.weight(1f)
                        )
                        UnitDropdown(
                            selected = state.velocityUnit,
                            units = FlowUnits.velocityUnits,
                            onSelected = { viewModel.setVelocityUnit(it) },
                            label = "Unit",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (state.derivedVolFlow.isNotEmpty() && state.derivedMassFlow.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "\u2192 Q = ${state.derivedVolFlow} ${state.derivedVolumetricUnit.symbol}, \u1e41 = ${state.derivedMassFlow} ${state.derivedMassUnit.symbol}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FlowInputMode.VOLUMETRIC -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NumberField(
                            value = state.volumetricFlow,
                            onValueChange = { viewModel.setVolumetricFlow(it) },
                            label = "Volumetric Flow",
                            modifier = Modifier.weight(1f)
                        )
                        UnitDropdown(
                            selected = state.volumetricUnit,
                            units = FlowUnits.volumetricUnits,
                            onSelected = { viewModel.setVolumetricUnit(it) },
                            label = "Unit",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (state.derivedVelocity.isNotEmpty() && state.derivedMassFlow.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "\u2192 v = ${state.derivedVelocity} ${state.derivedVelocityUnit.symbol}, \u1e41 = ${state.derivedMassFlow} ${state.derivedMassUnit.symbol}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FlowInputMode.MASS -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NumberField(
                            value = state.massFlow,
                            onValueChange = { viewModel.setMassFlow(it) },
                            label = "Mass Flow",
                            modifier = Modifier.weight(1f)
                        )
                        UnitDropdown(
                            selected = state.massUnit,
                            units = FlowUnits.massUnits,
                            onSelected = { viewModel.setMassUnit(it) },
                            label = "Unit",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (state.derivedVelocity.isNotEmpty() && state.derivedVolFlow.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "\u2192 v = ${state.derivedVelocity} ${state.derivedVelocityUnit.symbol}, Q = ${state.derivedVolFlow} ${state.derivedVolumetricUnit.symbol}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PumpSizingContent(
    viewModel: FlowViewModel,
    padding: androidx.compose.foundation.layout.PaddingValues
) {
    val pumpState by viewModel.pumpState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = pumpState.medium == PumpMedium.PUMP,
                onClick = { viewModel.setPumpMedium(PumpMedium.PUMP) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primary,
                    activeContentColor = MaterialTheme.colorScheme.onPrimary,
                    inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) { Text("Pump") }
            SegmentedButton(
                selected = pumpState.medium == PumpMedium.COMPRESSOR,
                onClick = { viewModel.setPumpMedium(PumpMedium.COMPRESSOR) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primary,
                    activeContentColor = MaterialTheme.colorScheme.onPrimary,
                    inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) { Text("Compressor") }
        }

        Spacer(Modifier.height(12.dp))

        when (pumpState.medium) {
            PumpMedium.PUMP -> PumpContent(pumpState, viewModel)
            PumpMedium.COMPRESSOR -> CompressorContent(pumpState, viewModel)
        }

        val err = pumpState.error
        if (err != null) {
            Spacer(Modifier.height(12.dp))
            Text(
                err,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun PumpContent(
    pumpState: PumpUiState,
    viewModel: FlowViewModel
) {
    // Results at top
    if (pumpState.hydraulicPower.isNotEmpty() || pumpState.shaftPower.isNotEmpty() || pumpState.npsha.isNotEmpty()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (pumpState.hydraulicPower.isNotEmpty()) {
                FlowResultCard(
                    label = "Hydraulic Power",
                    value = "${pumpState.hydraulicPower} kW",
                    flowRegime = "",
                    modifier = Modifier.weight(1f)
                )
            }
            if (pumpState.shaftPower.isNotEmpty()) {
                FlowResultCard(
                    label = "Shaft Power",
                    value = "${pumpState.shaftPower} kW",
                    flowRegime = "",
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (pumpState.npsha.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            FlowResultCard(
                label = "NPSH Available",
                value = "${pumpState.npsha} m",
                flowRegime = "",
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(24.dp))
    }

    Spacer(Modifier.height(8.dp))
    Text("Fluid", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))

    FluidPresetSelector(
        presets = FluidDefaults.liquidPresets,
        selectedName = pumpState.selectedPresetName,
        onSelected = { viewModel.setPumpPreset(it) }
    )
    if (pumpState.selectedPresetName != "Custom") {
        val fluid = FluidDefaults.presets.find { it.name == pumpState.selectedPresetName }
        if (fluid != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                "\u03C1 = ${fluid.density} kg/m\u00b3  T = ${fluid.temperatureC} \u00b0C",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    if (pumpState.selectedPresetName == "Custom") {
        Spacer(Modifier.height(8.dp))
        NumberField(
            value = pumpState.customDensity,
            onValueChange = { viewModel.setPumpCustomDensity(it) },
            label = "Density",
            suffix = "kg/m\u00b3"
        )
    }

    Spacer(Modifier.height(16.dp))
    Text("Flow Rate", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NumberField(
            value = pumpState.flowRate,
            onValueChange = { viewModel.setPumpFlowRate(it) },
            label = "Flow Rate",
            modifier = Modifier.weight(1f)
        )
        UnitDropdown(
            selected = pumpState.flowRateUnit,
            units = FlowUnits.volumetricUnits,
            onSelected = { viewModel.setPumpFlowRateUnit(it) },
            label = "Unit",
            modifier = Modifier.weight(1f)
        )
    }
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NumberField(
            value = pumpState.totalHead,
            onValueChange = { viewModel.setPumpTotalHead(it) },
            label = "Total Head",
            modifier = Modifier.weight(1f)
        )
        UnitDropdown(
            selected = pumpState.headUnit,
            units = PumpUnits.headUnits,
            onSelected = { viewModel.setPumpHeadUnit(it) },
            label = "Unit",
            modifier = Modifier.weight(1f)
        )
    }
    Spacer(Modifier.height(8.dp))
    NumberField(
        value = pumpState.efficiency,
        onValueChange = { viewModel.setPumpEfficiency(it) },
        label = "Efficiency",
        suffix = "%"
    )

    Spacer(Modifier.height(16.dp))
    Text("NPSH Available", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))

    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NumberField(
            value = pumpState.suctionElevation,
            onValueChange = { viewModel.setSuctionElevation(it) },
            label = "Suction Elevation",
            suffix = "m",
            modifier = Modifier.weight(1f),
            supportingText = if (pumpState.suctionElevation.isEmpty()) "neg = lift" else null
        )
        NumberField(
            value = pumpState.suctionFrictionLoss,
            onValueChange = { viewModel.setSuctionFrictionLoss(it) },
            label = "Friction Loss",
            suffix = "m",
            modifier = Modifier.weight(1f),
            supportingText = if (pumpState.suctionFrictionLoss.isEmpty()) "default: 0" else null
        )
    }

    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NumberField(
            value = pumpState.vaporPressure,
            onValueChange = { viewModel.setVaporPressure(it) },
            label = "Vapor Pressure",
            modifier = Modifier.weight(1f)
        )
        UnitDropdown(
            selected = pumpState.vaporPressureUnit,
            units = PumpUnits.pressUnits,
            onSelected = { viewModel.setVaporPressureUnit(it) },
            label = "Unit",
            modifier = Modifier.weight(1f)
        )
    }
    Spacer(Modifier.height(8.dp))
    NumberField(
        value = pumpState.atmosphericPressure,
        onValueChange = { viewModel.setAtmosphericPressure(it) },
        label = "Atmospheric Pressure",
        suffix = "bar",
        supportingText = if (pumpState.atmosphericPressure == "1.01325") "default: 1.01325 bar" else null
    )
}

@Composable
private fun CompressorContent(
    pumpState: PumpUiState,
    viewModel: FlowViewModel
) {
    // Results at top
    if (pumpState.compressorPower.isNotEmpty() || pumpState.dischargeTemperature.isNotEmpty()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (pumpState.compressorPower.isNotEmpty()) {
                FlowResultCard(
                    label = "Power Required",
                    value = "${pumpState.compressorPower} kW",
                    flowRegime = "",
                    modifier = Modifier.weight(1f)
                )
            }
            if (pumpState.dischargeTemperature.isNotEmpty()) {
                val unit = if (pumpState.tempUnit.symbol.contains("F")) "\u00b0F" else "\u00b0C"
                FlowResultCard(
                    label = "Discharge Temperature",
                    value = "${pumpState.dischargeTemperature} $unit",
                    flowRegime = "",
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    Spacer(Modifier.height(8.dp))
    Text("Fluid", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))

    FluidPresetSelector(
        presets = FluidDefaults.gasPresets,
        selectedName = pumpState.cmpSelectedPresetName,
        onSelected = { viewModel.setCmpPreset(it) }
    )
    if (pumpState.cmpSelectedPresetName != "Custom") {
        val fluid = FluidDefaults.presets.find { it.name == pumpState.cmpSelectedPresetName }
        if (fluid != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                "\u03C1 = ${fluid.density} kg/m\u00b3  \u03BC = ${fluid.viscosity} Pa\u00b7s",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Spacer(Modifier.height(16.dp))
    Text("Flow Rate", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NumberField(
            value = pumpState.cmpFlowRate,
            onValueChange = { viewModel.setCmpFlowRate(it) },
            label = "Flow Rate",
            modifier = Modifier.weight(1f)
        )
        UnitDropdown(
            selected = pumpState.cmpFlowUnit,
            units = FlowUnits.volumetricUnits,
            onSelected = { viewModel.setCmpFlowUnit(it) },
            label = "Unit",
            modifier = Modifier.weight(1f)
        )
    }

    Spacer(Modifier.height(16.dp))
    Text("Pressure", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NumberField(
            value = pumpState.inletPressure,
            onValueChange = { viewModel.setInletPressure(it) },
            label = "Inlet",
            modifier = Modifier.weight(1f)
        )
        UnitDropdown(
            selected = pumpState.pressureUnit,
            units = PumpUnits.pressUnits,
            onSelected = { viewModel.setPressureUnit(it) },
            label = "Unit",
            modifier = Modifier.weight(1f)
        )
    }
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NumberField(
            value = pumpState.outletPressure,
            onValueChange = { viewModel.setOutletPressure(it) },
            label = "Outlet",
            modifier = Modifier.weight(1f)
        )
        UnitDropdown(
            selected = pumpState.pressureUnit,
            units = PumpUnits.pressUnits,
            onSelected = { viewModel.setPressureUnit(it) },
            label = "Unit",
            modifier = Modifier.weight(1f)
        )
    }

    Spacer(Modifier.height(16.dp))
    Text("Inlet Conditions", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NumberField(
            value = pumpState.inletTemperature,
            onValueChange = { viewModel.setInletTemperature(it) },
            label = "Temperature",
            modifier = Modifier.weight(1f)
        )
        UnitDropdown(
            selected = pumpState.tempUnit,
            units = PumpUnits.tempUnits,
            onSelected = { viewModel.setCmpTempUnit(it) },
            label = "Unit",
            modifier = Modifier.weight(1f)
        )
    }
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NumberField(
            value = pumpState.gamma,
            onValueChange = { viewModel.setGamma(it) },
            label = "\u03B3 (Cp/Cv)",
            modifier = Modifier.weight(1f)
        )
        NumberField(
            value = pumpState.compressibilityZ,
            onValueChange = { viewModel.setCompressibilityZ(it) },
            label = "Z Factor",
            modifier = Modifier.weight(1f)
        )
    }
    Spacer(Modifier.height(8.dp))
    NumberField(
        value = pumpState.isentropicEff,
        onValueChange = { viewModel.setIsentropicEff(it) },
        label = "Isentropic Efficiency",
        suffix = "%"
    )
}

@Composable
private fun ReCard(
    label: String,
    value: String,
    flowRegime: String,
    regimeColor: Color,
    modifier: Modifier = Modifier
) {
    val cardBlue = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primaryContainer else Color(0xFFB3D4FC)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = cardBlue)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = regimeColor,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = flowRegime,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = regimeColor,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun FittingSelector(
    fittingPresets: List<FittingEntry>,
    fittings: List<FittingEntry>,
    onAddFitting: (FittingEntry) -> Unit,
    onRemoveFitting: (Int) -> Unit,
    onUpdateQuantity: (Int, Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val sortedPresets = fittingPresets.sortedBy { it.name }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                OutlinedTextField(
                    value = "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Add Fitting") },
                    trailingIcon = {
                        Icon(
                            Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            modifier = Modifier.clickable { expanded = true }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = false) { }
                )
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier.fillMaxWidth(0.9f)
                ) {
                    sortedPresets.forEach { fitting ->
                        DropdownMenuItem(
                            text = {
                                Text("${fitting.name}  (K = ${fitting.kFactor})")
                            },
                            onClick = {
                                onAddFitting(fitting.copy(quantity = 1))
                                expanded = false
                            }
                        )
                    }
                }
            }
        }

        if (fittings.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            fittings.forEachIndexed { index, fitting ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = fitting.name,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "K=${fitting.kFactor}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = fitting.quantity.toString(),
                        onValueChange = { s ->
                            val q = s.toIntOrNull()
                            if (q != null && q > 0) onUpdateQuantity(index, q)
                        },
                        label = { Text("Qty") },
                        modifier = Modifier.width(72.dp),
                        singleLine = true
                    )
                    IconButton(onClick = { onRemoveFitting(index) }) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Remove",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FlowInputSelector(
    selected: FlowInputMode,
    onSelected: (FlowInputMode) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        FlowInputMode.entries.forEach { mode ->
            val label = when (mode) {
                FlowInputMode.VELOCITY -> "Velocity (v)"
                FlowInputMode.VOLUMETRIC -> "Volumetric (Q)"
                FlowInputMode.MASS -> "Mass (\u1e41)"
            }
            Row(
                modifier = Modifier
                    .selectable(
                        selected = mode == selected,
                        onClick = { onSelected(mode) },
                        role = Role.RadioButton
                    )
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = mode == selected,
                    onClick = null
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
    }
}
