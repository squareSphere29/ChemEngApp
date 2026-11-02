package com.chemeng.app.ui.thermo

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chemeng.app.data.conversion.ConversionUnit
import com.chemeng.app.data.thermo.IAPWSIF97
import com.chemeng.app.data.thermo.FluidEstimator
import com.chemeng.app.data.thermo.VpMethod
import com.chemeng.app.navigation.LocalThermoMode
import com.chemeng.app.ui.components.NumberField
import com.chemeng.app.ui.components.UnitDropdown

private val kJUnit = ConversionUnit("kJ/kg", "kJ/kg", 1.0, isSi = true)
private val btuUnit = ConversionUnit("Btu/lb", "Btu/lb", 0.429923)
private val pressureOptions = listOf(
    ConversionUnit("bar abs", "bar", 1.0, isSi = true),
    ConversionUnit("bar g", "bar", 1.0),
    ConversionUnit("kPa abs", "kPa", 0.01),
    ConversionUnit("kPa g", "kPa", 0.01),
    ConversionUnit("psi abs", "psi", 0.0689476),
    ConversionUnit("psi g", "psi", 0.0689476)
)
private const val M3KG_TO_FT3LB = 16.018463
private const val KJKG_TO_BTULB = 0.429923
private const val KJKGK_TO_BTULBR = 0.238846

@Composable
fun ThermoScreen(
    onDrawerOpen: () -> Unit = {},
    initialMode: ThermoMode = LocalThermoMode.current,
    viewModel: ThermoViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDrawerOpen) {
                        Icon(Icons.Default.Menu, "Menu", tint = MaterialTheme.colorScheme.onPrimary)
                    }
                    Text(
                        text = when (initialMode) {
                            ThermoMode.STEAM -> "Steam Properties"
                            ThermoMode.PSYCHRO -> "Psychrometrics"
                            ThermoMode.FLUID_EST -> "Fluid Property Estimation"
                        },
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)
        ) {
            when (initialMode) {
                ThermoMode.STEAM -> {
                    UnifiedInputSection(state, viewModel)
                    state.error?.let { ErrorText(it) }
                    state.condition?.let { cond ->
                        Spacer(Modifier.height(10.dp))
                        if (cond == SteamCondition.SATURATED) {
                            SaturatedResultsSection(state, viewModel)
                        } else {
                            RegionResultsSection(state.regionResult, cond, state.decimalPlaces, state.useScientificNotation)
                        }
                    }
                }
                ThermoMode.PSYCHRO -> {
                    PsychroInputSection(state, viewModel)
                    state.psychroError?.let { ErrorText(it) }
                    state.psychroResult?.let { PsychroResultsSection(state) }
                }
                ThermoMode.FLUID_EST -> {
                    FluidEstInputSection(state, viewModel)
                    state.fluidEstError?.let { ErrorText(it) }
                    state.fluidEstResult?.let { FluidEstResultsSection(state) }
                }
            }
        }
    }
}

@Composable
private fun ErrorText(msg: String) {
    Spacer(Modifier.height(8.dp))
    Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge)
}

private fun formatVal(v: Double, prec: Int, sci: Boolean): String {
    return if (sci) "%.${prec}e".format(v) else "%.${prec}f".format(v)
}

@Composable
private fun ResultGrid(items: List<PropEntry>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { entry ->
                    SteamPropCard(entry.label, entry.value, Modifier.weight(1f).fillMaxHeight(), entry.imperial)
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun FluidEstInputSection(state: SteamUiState, viewModel: ThermoViewModel) {
    Text("Select Fluid", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))

    val categoryOptions = remember { FluidEstimator.categories + "Custom" }
    var catExpanded by remember { mutableStateOf(false) }
    var catWidth by remember { mutableIntStateOf(0) }
    var fluExpanded by remember { mutableStateOf(false) }
    var fluWidth by remember { mutableIntStateOf(0) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    val density = LocalDensity.current

    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .onSizeChanged { catWidth = it.width }
                    .clickable { catExpanded = true }
            ) {
                OutlinedTextField(
                    value = state.fluidEstCategory, onValueChange = {}, readOnly = true, label = { Text("Category") },
                    modifier = Modifier.fillMaxWidth().height(64.dp), enabled = false,
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledContainerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
            DropdownMenu(
                expanded = catExpanded,
                onDismissRequest = { catExpanded = false },
                modifier = Modifier.width(with(density) { catWidth.toDp() })
            ) {
                categoryOptions.forEach { cat ->
                    DropdownMenuItem(text = { Text(cat) }, onClick = { viewModel.setFluidEstCategory(cat); catExpanded = false })
                }
            }
        }
        val fluidEnabled = !state.fluidEstIsCustom
        val fluidDisplayValue = when {
            state.fluidEstIsCustom -> "Custom..."
            state.fluidEstSelectedFluid != null -> state.fluidEstSelectedFluid.name
            else -> "Select..."
        }
        Column(Modifier.weight(1f)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .onSizeChanged { fluWidth = it.width }
                    .then(if (fluidEnabled) Modifier.clickable { fluExpanded = true } else Modifier)
            ) {
                OutlinedTextField(
                    value = fluidDisplayValue, onValueChange = {}, readOnly = true, label = { Text("Fluid") },
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                    enabled = false,
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = if (state.fluidEstIsCustom) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledContainerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
            if (fluidEnabled) {
                DropdownMenu(
                    expanded = fluExpanded,
                    onDismissRequest = { fluExpanded = false },
                    modifier = Modifier.width(with(density) { fluWidth.toDp() })
                ) {
                    if (state.fluidEstCategory == "Custom") {
                        DropdownMenuItem(text = { Text("New Custom...") }, onClick = { viewModel.setFluidEstCustom(true); fluExpanded = false })
                        if (state.customFluids.isNotEmpty()) {
                            state.customFluids.forEach { f ->
                                DropdownMenuItem(text = { Text(f.name) }, onClick = { viewModel.setFluidEstFluid(f); fluExpanded = false })
                            }
                        }
                    } else {
                        FluidEstimator.fluidsByCategory(state.fluidEstCategory).forEach { f ->
                            DropdownMenuItem(text = { Text("${f.name} (${f.formula})") }, onClick = { viewModel.setFluidEstFluid(f); fluExpanded = false })
                        }
                    }
                }
            }
        }
    }

    if (state.fluidEstIsCustom) {
        Spacer(Modifier.height(10.dp))
        Text("Custom Fluid Data", style = MaterialTheme.typography.titleMedium)
        NumberField(state.fluidEstCustomName, { viewModel.setFluidEstCustomField("name", it) }, "Name", modifier = Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            NumberField(state.fluidEstCustomTc, { viewModel.setFluidEstCustomField("tc", it) }, "Crit Temp, Tc", Modifier.weight(1f), "K")
            NumberField(state.fluidEstCustomPc, { viewModel.setFluidEstCustomField("pc", it) }, "Crit Press, Pc", Modifier.weight(1f), "bar")
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            NumberField(state.fluidEstCustomOmega, { viewModel.setFluidEstCustomField("omega", it) }, "Acentric Factor, \u03c9", modifier = Modifier.weight(1f))
            NumberField(state.fluidEstCustomMw, { viewModel.setFluidEstCustomField("mw", it) }, "Mol Weight, Mw", Modifier.weight(1f), "g/mol")
        }
        NumberField(state.fluidEstCustomTb, { viewModel.setFluidEstCustomField("tb", it) }, "Normal Boiling Point, Tb", modifier = Modifier.fillMaxWidth(), suffix = "K")
        Text("Antoine Coeffs (log\u2081\u2080 P [bar])", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            NumberField(state.fluidEstCustomAntoineA, { viewModel.setFluidEstCustomField("antoineA", it) }, "A", modifier = Modifier.weight(1f))
            NumberField(state.fluidEstCustomAntoineB, { viewModel.setFluidEstCustomField("antoineB", it) }, "B", modifier = Modifier.weight(1f))
            NumberField(state.fluidEstCustomAntoineC, { viewModel.setFluidEstCustomField("antoineC", it) }, "C", modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            Button(onClick = { viewModel.saveCustomFluid() },
                enabled = state.fluidEstCustomTc.isNotEmpty() && state.fluidEstCustomPc.isNotEmpty() && state.fluidEstCustomMw.isNotEmpty()) {
                Text("Save Custom Fluid")
            }
            if (state.customFluids.isNotEmpty()) {
                OutlinedButton(onClick = { showDeleteDialog = true }) { Text("Delete Saved...") }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Saved Custom Fluid") },
            text = {
                Column {
                    state.customFluids.forEach { cf ->
                        Row(Modifier.fillMaxWidth().clickable { viewModel.deleteCustomFluid(cf.name); showDeleteDialog = false }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(cf.name, Modifier.weight(1f))
                            Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } }
        )
    }

    Spacer(Modifier.height(10.dp))
    Text("Conditions", style = MaterialTheme.typography.titleMedium)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        NumberField(state.fluidEstTemp, { viewModel.setFluidEstTemp(it) }, "Temperature", modifier = Modifier.weight(1f))
        TempUnitSelector(state.fluidEstTempUnit, { viewModel.setFluidEstTempUnit(it) })
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        NumberField(state.fluidEstPress, { viewModel.setFluidEstPress(it) }, "Pressure", modifier = Modifier.weight(1f))
        UnitDropdown(pressureOptions.first { it.name.startsWith(state.fluidEstPressUnit.label) && !it.name.endsWith("g") }, pressureOptions.filter { !it.name.endsWith("g") }, { viewModel.setFluidEstPressUnit(if (it.name.startsWith("kPa")) PressureUnit.KPA else if (it.name.startsWith("psi")) PressureUnit.PSI else PressureUnit.BAR) }, "Unit", Modifier.weight(0.8f))
    }

    Spacer(Modifier.height(8.dp))
    Text("Vapor Pressure Method:", style = MaterialTheme.typography.bodyMedium)
    Spacer(Modifier.height(4.dp))
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        VpMethod.entries.forEachIndexed { i, m ->
            SegmentedButton(
                selected = state.fluidEstVpMethod == m,
                onClick = { viewModel.setFluidEstVpMethod(m) },
                shape = SegmentedButtonDefaults.itemShape(i, VpMethod.entries.size)
            ) { Text(m.name.lowercase().replaceFirstChar { it.uppercase() }) }
        }
    }
}

@Composable
private fun FluidEstResultsSection(state: SteamUiState) {
    val res = state.fluidEstResult ?: return
    val p = state.decimalPlaces; val s = state.useScientificNotation
    val items = mutableListOf<PropEntry>()
    res.vaporPressure_bar?.let { items.add(PropEntry("Vapor Pressure", formatVal(it, p, s) + " bar")) }
    res.liquidDensity_kgm3?.let { items.add(PropEntry("Liquid Density", formatVal(it, p, s) + " kg/m\u00b3")) }
    res.gasDensity_kgm3?.let { items.add(PropEntry("Gas Density", formatVal(it, p, s) + " kg/m\u00b3")) }
    res.compressibilityZ?.let { items.add(PropEntry("Z factor", formatVal(it, p, s))) }
    res.liquidViscosity_Pas?.let { items.add(PropEntry("Liquid Viscosity", formatVal(it * 1000.0, p, s) + " cP")) }
    res.gasViscosity_Pas?.let { items.add(PropEntry("Gas Viscosity", formatVal(it * 1e6, p, s) + " \u03bcPa\u00b7s")) }
    res.liquidThermCond_Wmk?.let { items.add(PropEntry("Liquid k", formatVal(it, p, s) + " W/(m\u00b7K)")) }
    res.gasThermCond_Wmk?.let { items.add(PropEntry("Gas k", formatVal(it, p, s) + " W/(m\u00b7K)")) }
    res.surfaceTension_Nm?.let { items.add(PropEntry("Surface Tension", formatVal(it * 1000.0, p, s) + " mN/m")) }
    
    Text("Estimated Properties", style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(8.dp))
    ResultGrid(items)
}

@Composable
private fun UnifiedInputSection(state: SteamUiState, viewModel: ThermoViewModel) {
    val tEnabled = !(state.isSaturatedEnabled && state.lastEdited == LastEdited.PRESSURE)
    val pEnabled = !(state.isSaturatedEnabled && state.lastEdited == LastEdited.TEMPERATURE)

    val tDisplay = if (!tEnabled && state.computedTemperatureC != null) {
        "%.2f".format(viewModel.convertTemp(state.computedTemperatureC, TempUnit.C, state.tempUnit))
    } else state.temperature

    val pDisplay = if (!pEnabled && state.computedPressureBar != null) {
        "%.4f".format(state.computedPressureBar / state.pressureUnit.toBar)
    } else state.pressure

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(tDisplay, { viewModel.setTemperature(it) }, "Temperature", suffix = viewModel.tempUnitLabel(state.tempUnit), enabled = tEnabled, modifier = Modifier.weight(1f))
            TempUnitSelector(state.tempUnit, { viewModel.setTempUnit(it) })
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Checkbox(checked = state.isSaturatedEnabled, onCheckedChange = { viewModel.setSaturatedEnabled(it) })
                Text("Sat", style = MaterialTheme.typography.labelSmall)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(pDisplay, { viewModel.setPressure(it) }, "Pressure", enabled = pEnabled, modifier = Modifier.weight(1f))
            UnitDropdown(pressureOptions.first { it.name.startsWith(state.pressureUnit.label) && it.name.endsWith(if (state.isGauge) "g" else "abs") }, pressureOptions, { viewModel.setPressureUnit(if (it.name.startsWith("kPa")) PressureUnit.KPA else if (it.name.startsWith("psi")) PressureUnit.PSI else PressureUnit.BAR, it.name.endsWith("g")) }, "Unit", Modifier.weight(0.8f))
        }
    }
}

@Composable
private fun TempUnitSelector(currentUnit: TempUnit, onSelect: (TempUnit) -> Unit) {
    SingleChoiceSegmentedButtonRow {
        TempUnit.entries.forEachIndexed { index, unit ->
            val label = when (unit) { TempUnit.C -> "\u00b0C"; TempUnit.F -> "\u00b0F"; TempUnit.K -> "K" }
            SegmentedButton(
                selected = currentUnit == unit,
                onClick = { onSelect(unit) },
                shape = SegmentedButtonDefaults.itemShape(index, TempUnit.entries.size)
            ) { Text(label) }
        }
    }
}

@Composable
private fun ConditionBadge(condition: SteamCondition) {
    val (bg, fg) = when (condition) {
        SteamCondition.SATURATED -> Color(0xFFB3D4FC) to Color(0xFF004A99)
        SteamCondition.SUPERHEATED -> Color(0xFFFFE0B2) to Color(0xFFE65100)
        SteamCondition.COMPRESSED_LIQUID -> Color(0xFFB2DFDB) to Color(0xFF004D40)
        SteamCondition.SUPERCRITICAL -> Color(0xFFE1BEE7) to Color(0xFF4A148C)
    }
    Text(condition.label.uppercase(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = fg, modifier = Modifier.background(bg, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 2.dp))
}

@Composable
private fun SaturatedResultsSection(state: SteamUiState, viewModel: ThermoViewModel) {
    val point = state.saturatedResult
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Steam Properties", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.width(8.dp)); state.condition?.let { ConditionBadge(it) }
    }
    Spacer(Modifier.height(8.dp))

    if (point != null) {
        val p = state.decimalPlaces; val s = state.useScientificNotation
        val items = listOf(
            PropEntry("Specific Volume (Liquid)", formatVal(point.vf, p, s) + " m\u00b3/kg", imperial(point.vf * M3KG_TO_FT3LB, "ft\u00b3/lb")),
            PropEntry("Specific Volume (Vapor)", formatVal(point.vg, p, s) + " m\u00b3/kg", imperial(point.vg * M3KG_TO_FT3LB, "ft\u00b3/lb")),
            PropEntry("Specific Enthalpy (Liquid)", formatVal(point.hf, p, s) + " kJ/kg", imperial(point.hf * KJKG_TO_BTULB, "Btu/lb")),
            PropEntry("Specific Enthalpy (Vapor)", formatVal(point.hg, p, s) + " kJ/kg", imperial(point.hg * KJKG_TO_BTULB, "Btu/lb")),
            PropEntry("Specific Entropy (Liquid)", formatVal(point.sf, p, s) + " kJ/(kg\u00b7K)", imperial(point.sf * KJKGK_TO_BTULBR, "Btu/(lb\u00b7\u00b0R)")),
            PropEntry("Specific Entropy (Vapor)", formatVal(point.sg, p, s) + " kJ/(kg\u00b7K)", imperial(point.sg * KJKGK_TO_BTULBR, "Btu/(lb\u00b7\u00b0R)"))
        )
        ResultGrid(items)
    }

    if (state.isSaturatedEnabled) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Steam Quality", style = MaterialTheme.typography.titleLarge)
            state.qualityResult?.let { qr ->
                Spacer(Modifier.width(8.dp))
                SteamPropCard("Quality (x)", formatVal(qr.quality, state.decimalPlaces, state.useScientificNotation) + "%", Modifier)
            }
        }
        Spacer(Modifier.height(8.dp))
        
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            QualityMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(
                    selected = state.qualityMode == mode,
                    onClick = { viewModel.setQualityMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index, QualityMode.entries.size)
                ) { Text(when (mode) { QualityMode.ENTHALPY -> "By Enthalpy"; QualityMode.FRACTION -> "By Fraction"; QualityMode.ENTROPY -> "By Entropy" }) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            if (state.qualityMode == QualityMode.FRACTION) {
                NumberField(state.qualityInput, { viewModel.setQualityInput(it) }, "Quality (x)", suffix = "%", modifier = Modifier.weight(1f))
            } else {
                val isH = state.qualityMode == QualityMode.ENTHALPY
                NumberField(state.qualityInput, { viewModel.setQualityInput(it) }, if (isH) "Given Enthalpy (h)" else "Given Entropy (s)", modifier = Modifier.weight(1f))
                UnitDropdown(if (state.enthalpyUnit == EnthalpyUnit.KJ_KG) kJUnit else btuUnit, listOf(kJUnit, btuUnit), { viewModel.setEnthalpyUnit(if (it == kJUnit) EnthalpyUnit.KJ_KG else EnthalpyUnit.BTU_LB) }, "Unit", Modifier.weight(1f))
            }
        }
        state.qualityError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge) }
        state.qualityResult?.let { qr ->
            if (state.qualityInput.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                    SteamPropCard("Mixture Enthalpy", formatVal(qr.h, state.decimalPlaces, state.useScientificNotation) + " kJ/kg", Modifier.weight(1f), imperial(qr.h * KJKG_TO_BTULB, "Btu/lb"))
                    SteamPropCard("Mixture Volume", formatVal(qr.v, state.decimalPlaces, state.useScientificNotation) + " m\u00b3/kg", Modifier.weight(1f), imperial(qr.v * M3KG_TO_FT3LB, "ft\u00b3/lb"))
                }
            }
        }
    }
}

@Composable
private fun RegionResultsSection(props: IAPWSIF97.SteamProperties?, condition: SteamCondition, p: Int, s: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Steam Properties", style = MaterialTheme.typography.titleLarge); Spacer(Modifier.width(8.dp)); ConditionBadge(condition)
    }
    Spacer(Modifier.height(8.dp))
    if (props != null) {
        ResultGrid(listOf(
            PropEntry("Specific Volume", formatVal(props.v, p, s) + " m\u00b3/kg", imperial(props.v * M3KG_TO_FT3LB, "ft\u00b3/lb")),
            PropEntry("Specific Enthalpy", formatVal(props.h, p, s) + " kJ/kg", imperial(props.h * KJKG_TO_BTULB, "Btu/lb")),
            PropEntry("Specific Entropy", formatVal(props.s, p, s) + " kJ/(kg\u00b7K)", imperial(props.s * KJKGK_TO_BTULBR, "Btu/(lb\u00b7\u00b0R)"))
        ))
    }
}

private fun imperial(v: Double, unit: String): String = "%.4f %s".format(v, unit)

private data class PropEntry(val label: String, val value: String, val imperial: String? = null)

@Composable
private fun PsychroInputSection(state: SteamUiState, viewModel: ThermoViewModel) {
    Text("Conditions", style = MaterialTheme.typography.titleMedium)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        NumberField(state.psychroDbt, { viewModel.setPsychroDbt(it) }, "Dry Bulb Temp", modifier = Modifier.weight(1f))
        TempUnitSelector(state.psychroTempUnit, { viewModel.setPsychroTempUnit(it) })
    }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        NumberField(state.psychroPAtm, { viewModel.setPsychroPAtm(it) }, "Atm. Pressure", modifier = Modifier.weight(1f))
        val units = PsychroPressUnit.entries.map { ConversionUnit(it.label, it.label, 1.0) }
        UnitDropdown(units.first { it.name == state.psychroPAtmUnit.label }, units, { viewModel.setPsychroPAtmUnit(PsychroPressUnit.valueOf(it.name.uppercase())) }, "Unit", Modifier.weight(1f))
    }
    Spacer(Modifier.height(8.dp))
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        PsychroInputMode.entries.forEachIndexed { i, m ->
            SegmentedButton(selected = state.psychroInputMode == m, onClick = { viewModel.setPsychroInputMode(m) }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(if (m == PsychroInputMode.RH) "Rel. Humidity" else "Wet Bulb Temp") }
        }
    }
    Spacer(Modifier.height(8.dp))
    if (state.psychroInputMode == PsychroInputMode.RH) {
        NumberField(state.psychroRh, { viewModel.setPsychroRh(it) }, "Relative Humidity", suffix = "%", modifier = Modifier.fillMaxWidth())
    } else {
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            NumberField(state.psychroWbt, { viewModel.setPsychroWbt(it) }, "Wet Bulb Temp", modifier = Modifier.weight(1f))
            TempUnitSelector(state.psychroTempUnit, { viewModel.setPsychroTempUnit(it) })
        }
    }
}

@Composable
private fun PsychroResultsSection(state: SteamUiState) {
    val res = state.psychroResult ?: return
    val p = state.decimalPlaces; val s = state.useScientificNotation
    Text("Moist Air Properties", style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(8.dp))
    ResultGrid(listOf(
        PropEntry("Humidity Ratio (w)", formatVal(res.w, p, s) + " kg/kg"),
        PropEntry("Rel. Humidity (RH)", formatVal(res.rh, p, s) + " %"),
        PropEntry("Dew Point (Tdp)", formatVal(res.dpt_C, p, s) + " \u00b0C"),
        PropEntry("Enthalpy (h)", formatVal(res.h, p, s) + " kJ/kg"),
        PropEntry("Specific Volume (v)", formatVal(res.v, p, s) + " m\u00b3/kg")
    ))
    val pAtmVal = state.psychroPAtm.toDoubleOrNull() ?: 101.325
    val pAtmPa = pAtmVal * state.psychroPAtmUnit.toPa
    Spacer(Modifier.height(10.dp))
    PsychrometricChart(res, pAtmPa, Modifier.fillMaxWidth().height(260.dp))
}

@Composable
private fun SteamPropCard(label: String, value: String, modifier: Modifier = Modifier, imperial: String? = null, onClick: (() -> Unit)? = null) {
    val bg = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primaryContainer else Color(0xFFB3D4FC)
    Card(onClick = onClick ?: {}, enabled = onClick != null, modifier = modifier, shape = RoundedCornerShape(8.dp), colors = CardDefaults.cardColors(containerColor = bg, disabledContainerColor = bg)) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            imperial?.let { Spacer(Modifier.height(2.dp)); Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) }
        }
    }
}
