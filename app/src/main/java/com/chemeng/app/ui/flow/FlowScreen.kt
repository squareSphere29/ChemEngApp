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
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chemeng.app.data.settings.UserPreferences
import com.chemeng.app.ui.components.FlowResultCard
import com.chemeng.app.ui.components.FluidPresetSelector
import com.chemeng.app.ui.components.NumberField
import com.chemeng.app.ui.components.SettingsDialog
import com.chemeng.app.ui.components.UnitDropdown
import kotlinx.coroutines.launch

@Composable
fun FlowScreen(
    viewModel: FlowViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    var showSettings by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val prefs = remember { UserPreferences(context) }
    val sciNotation by prefs.useScientificNotation.collectAsState(initial = false)
    val decPlaces by prefs.decimalPlaces.collectAsState(initial = 4)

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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Flow",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    IconButton(onClick = { showSettings = true }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    ) { padding ->
        if (showSettings) {
            SettingsDialog(
                useScientificNotation = sciNotation,
                decimalPlaces = decPlaces,
                onUseScientificNotationChange = { scope.launch { prefs.setUseScientificNotation(it) } },
                onDecimalPlacesChange = { scope.launch { prefs.setDecimalPlaces(it) } },
                onDismiss = { showSettings = false }
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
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
    }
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
