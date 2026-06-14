package com.chemeng.app.ui.thermo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chemeng.app.data.conversion.ConversionUnit
import com.chemeng.app.data.thermo.IAPWSIF97
import com.chemeng.app.data.thermo.PsychroResult
import com.chemeng.app.data.thermo.Psychrometrics
import com.chemeng.app.data.thermo.SaturatedPoint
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThermoScreen(
    onDrawerOpen: () -> Unit = {},
    initialMode: ThermoMode = ThermoMode.STEAM,
    viewModel: ThermoViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.setThermoMode(initialMode)
    }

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
                        text = "Thermodynamics",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            if (state.thermoMode == ThermoMode.PSYCHRO) {
                PsychroInputSection(state = state, viewModel = viewModel)
                PsychroResultsSection(state = state)
            } else {
                UnifiedInputSection(state = state, viewModel = viewModel)

                val errMsg = state.error
                if (errMsg != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = errMsg,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                state.condition?.let { condition ->
                    Spacer(Modifier.height(16.dp))
                    when (condition) {
                        SteamCondition.SATURATED -> {
                            SaturatedResultsSection(
                                point = state.saturatedResult,
                                condition = condition,
                                precision = state.decimalPlaces,
                                useScientificNotation = state.useScientificNotation,
                                pressureUnit = state.pressureUnit,
                                isGauge = state.isGauge,
                                showQuality = state.isSaturatedEnabled,
                                qualityInput = state.qualityInput,
                                qualityResult = state.qualityResult,
                                qualityError = state.qualityError,
                                enthalpyUnit = state.enthalpyUnit,
                                qualityMode = state.qualityMode,
                                onQualityChange = { viewModel.setQualityInput(it) },
                                onEnthalpyUnitChange = { viewModel.setEnthalpyUnit(it) },
                                onQualityModeChange = { viewModel.setQualityMode(it) },
                                onToggleGauge = { viewModel.toggleGauge() }
                            )
                        }
                        else -> {
                            RegionResultsSection(
                                props = state.regionResult,
                                condition = condition,
                                precision = state.decimalPlaces,
                                useScientificNotation = state.useScientificNotation
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnifiedInputSection(state: SteamUiState, viewModel: ThermoViewModel) {
    val tEnabled = !(state.isSaturatedEnabled && state.lastEdited == LastEdited.PRESSURE)
    val pEnabled = !(state.isSaturatedEnabled && state.lastEdited == LastEdited.TEMPERATURE)

    val tDisplay = if (!tEnabled && state.computedTemperatureC != null) {
        "%.2f".format(convertTempDisplay(state.computedTemperatureC!!, TempUnit.C, state.tempUnit))
    } else {
        state.temperature
    }
    val pDisplay = if (!pEnabled && state.computedPressureBar != null) {
        "%.4f".format(state.computedPressureBar!! / state.pressureUnit.toBar)
    } else {
        state.pressure
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NumberField(
                value = tDisplay,
                onValueChange = { viewModel.setTemperature(it) },
                label = "Temperature",
                suffix = viewModel.tempUnitLabel(state.tempUnit),
                enabled = tEnabled,
                modifier = Modifier.weight(1f)
            )
            TempUnitSelector(
                currentUnit = state.tempUnit,
                onSelect = { viewModel.setTempUnit(it) }
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Checkbox(
                    checked = state.isSaturatedEnabled,
                    onCheckedChange = { viewModel.setSaturatedEnabled(it) }
                )
                Text("Sat", style = MaterialTheme.typography.labelSmall)
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NumberField(
                value = pDisplay,
                onValueChange = { viewModel.setPressure(it) },
                label = "Pressure",
                enabled = pEnabled,
                modifier = Modifier.weight(1f)
            )
            UnitDropdown(
                selected = pressureOptions.first { it.name.startsWith(state.pressureUnit.label) && it.name.endsWith(if (state.isGauge) "g" else "abs") },
                units = pressureOptions,
                onSelected = {
                    viewModel.setPressureUnit(
                        unit = when {
                            it.name.startsWith("kPa") -> PressureUnit.KPA
                            it.name.startsWith("psi") -> PressureUnit.PSI
                            else -> PressureUnit.BAR
                        },
                        gauge = it.name.endsWith("g")
                    )
                },
                label = "Unit",
                modifier = Modifier.weight(0.8f)
            )
        }
    }
}

private fun convertTempDisplay(value: Double, from: TempUnit, to: TempUnit): Double = when (from) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TempUnitSelector(currentUnit: TempUnit, onSelect: (TempUnit) -> Unit) {
    val activeBg = MaterialTheme.colorScheme.primary
    val activeFg = MaterialTheme.colorScheme.onPrimary
    val inactiveBg = MaterialTheme.colorScheme.surfaceVariant
    val inactiveFg = MaterialTheme.colorScheme.onSurfaceVariant
    val borderColor = MaterialTheme.colorScheme.outline
    Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
        TempUnit.entries.forEachIndexed { index, unit ->
            val label = when (unit) {
                TempUnit.C -> "\u00b0C"
                TempUnit.F -> "\u00b0F"
                TempUnit.K -> "K"
            }
            val selected = currentUnit == unit
            val bg = if (selected) activeBg else inactiveBg
            val fg = if (selected) activeFg else inactiveFg
            Box(
                modifier = Modifier
                    .clickable(onClick = { onSelect(unit) })
                    .background(bg, SegmentedButtonDefaults.itemShape(index = index, count = TempUnit.entries.size))
                    .border(BorderStroke(1.dp, borderColor), SegmentedButtonDefaults.itemShape(index = index, count = TempUnit.entries.size))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = fg,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

private fun conditionBadgeColors(condition: SteamCondition): Pair<Color, Color> = when (condition) {
    SteamCondition.SATURATED -> Pair(Color(0xFFB3D4FC), Color(0xFF004A99))
    SteamCondition.SUPERHEATED -> Pair(Color(0xFFFFE0B2), Color(0xFFE65100))
    SteamCondition.COMPRESSED_LIQUID -> Pair(Color(0xFFB2DFDB), Color(0xFF004D40))
    SteamCondition.SUPERCRITICAL -> Pair(Color(0xFFE1BEE7), Color(0xFF4A148C))
}

@Composable
private fun ConditionBadge(condition: SteamCondition) {
    val (bg, fg) = conditionBadgeColors(condition)
    Text(
        text = condition.label.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = fg,
        modifier = Modifier
            .background(bg, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@Composable
private fun SaturatedResultsSection(
    point: SaturatedPoint?,
    condition: SteamCondition,
    precision: Int,
    useScientificNotation: Boolean,
    pressureUnit: PressureUnit,
    isGauge: Boolean,
    showQuality: Boolean,
    qualityInput: String,
    qualityResult: QualityResult?,
    qualityError: String?,
    enthalpyUnit: EnthalpyUnit,
    qualityMode: QualityMode = QualityMode.ENTHALPY,
    onQualityChange: (String) -> Unit,
    onEnthalpyUnitChange: (EnthalpyUnit) -> Unit,
    onQualityModeChange: (QualityMode) -> Unit = {},
    onToggleGauge: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Thermodynamics", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.width(8.dp))
        ConditionBadge(condition)
    }
    Spacer(Modifier.height(8.dp))

    val prec = precision.coerceIn(0, 6)
    val fmt = { v: Double ->
        if (useScientificNotation) "%.${prec}e".format(v)
        else "%.${prec}f".format(v)
    }

    if (point != null) {
        val allRows = mutableListOf<PropEntry>()
        allRows.addAll(listOf(
            PropEntry("Specific Volume (Liquid)", "${fmt(point.vf)} m\u00b3/kg", imperial(point.vf * M3KG_TO_FT3LB, "ft\u00b3/lb")),
            PropEntry("Specific Volume (Vapor)", "${fmt(point.vg)} m\u00b3/kg", imperial(point.vg * M3KG_TO_FT3LB, "ft\u00b3/lb")),
            PropEntry("Specific Enthalpy (Liquid)", "${fmt(point.hf)} kJ/kg", imperial(point.hf * KJKG_TO_BTULB, "Btu/lb")),
            PropEntry("Specific Enthalpy (Vapor)", "${fmt(point.hg)} kJ/kg", imperial(point.hg * KJKG_TO_BTULB, "Btu/lb")),
            PropEntry("Specific Entropy (Liquid)", "${fmt(point.sf)} kJ/(kg\u00b7K)", imperial(point.sf * KJKGK_TO_BTULBR, "Btu/(lb\u00b7\u00b0R)")),
            PropEntry("Specific Entropy (Vapor)", "${fmt(point.sg)} kJ/(kg\u00b7K)", imperial(point.sg * KJKGK_TO_BTULBR, "Btu/(lb\u00b7\u00b0R)"))
        ))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            allRows.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { entry ->
                        SteamPropCard(
                            label = entry.label,
                            value = entry.value,
                            imperial = entry.imperial,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    if (row.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showQuality) {
        Spacer(Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Steam Quality", style = MaterialTheme.typography.titleLarge)
            qualityResult?.let { qr ->
                Spacer(Modifier.width(8.dp))
                SteamPropCard(
                    label = "Quality (x)",
                    value = "%",
                    modifier = Modifier
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            val activeBg = MaterialTheme.colorScheme.primary
            val activeFg = MaterialTheme.colorScheme.onPrimary
            val inactiveBg = MaterialTheme.colorScheme.surfaceVariant
            val inactiveFg = MaterialTheme.colorScheme.onSurfaceVariant
            val borderColor = MaterialTheme.colorScheme.outline
            Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                QualityMode.entries.forEachIndexed { index, mode ->
                    val selected = qualityMode == mode
                    val bg = if (selected) activeBg else inactiveBg
                    val fg = if (selected) activeFg else inactiveFg
                    Box(
                        modifier = Modifier
                            .clickable(onClick = { onQualityModeChange(mode) })
                            .background(bg, SegmentedButtonDefaults.itemShape(index, QualityMode.entries.size))
                            .border(BorderStroke(1.dp, borderColor), SegmentedButtonDefaults.itemShape(index, QualityMode.entries.size))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (mode) {
                                QualityMode.ENTHALPY -> "By Enthalpy"
                                QualityMode.FRACTION -> "By Fraction"
                                QualityMode.ENTROPY -> "By Entropy"
                            },
                            color = fg,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (qualityMode == QualityMode.ENTHALPY) {
                NumberField(
                    value = qualityInput,
                    onValueChange = onQualityChange,
                    label = "Given Enthalpy (h)",
                    modifier = Modifier.weight(1f)
                )
                UnitDropdown(
                    selected = if (enthalpyUnit == EnthalpyUnit.KJ_KG) kJUnit else btuUnit,
                    units = listOf(kJUnit, btuUnit),
                    onSelected = {
                        onEnthalpyUnitChange(
                            if (it == kJUnit) EnthalpyUnit.KJ_KG else EnthalpyUnit.BTU_LB
                        )
                    },
                    label = "Unit",
                    modifier = Modifier.weight(1f)
                )
            } else if (qualityMode == QualityMode.FRACTION) {
                NumberField(
                    value = qualityInput,
                    onValueChange = onQualityChange,
                    label = "Quality (x)",
                    suffix = "%",
                    modifier = Modifier.weight(1f)
                )
            } else {
                NumberField(
                    value = qualityInput,
                    onValueChange = onQualityChange,
                    label = "Given Entropy (s)",
                    modifier = Modifier.weight(1f)
                )
                UnitDropdown(
                    selected = if (enthalpyUnit == EnthalpyUnit.KJ_KG) kJUnit else btuUnit,
                    units = listOf(kJUnit, btuUnit),
                    onSelected = {
                        onEnthalpyUnitChange(
                            if (it == kJUnit) EnthalpyUnit.KJ_KG else EnthalpyUnit.BTU_LB
                        )
                    },
                    label = "Unit",
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (qualityError != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = qualityError,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyLarge
            )
        }
        qualityResult?.let { qr ->
            if (qualityInput.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SteamPropCard(
                        label = "Mixture Enthalpy",
                        value = "${fmt(qr.h)} kJ/kg",
                        imperial = imperial(qr.h * KJKG_TO_BTULB, "Btu/lb"),
                        modifier = Modifier.weight(1f)
                    )
                    SteamPropCard(
                        label = "Mixture Volume",
                        value = "${fmt(qr.v)} m\u00b3/kg",
                        imperial = imperial(qr.v * M3KG_TO_FT3LB, "ft\u00b3/lb"),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun RegionResultsSection(
    props: IAPWSIF97.SteamProperties?,
    condition: SteamCondition,
    precision: Int,
    useScientificNotation: Boolean
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Thermodynamics", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.width(8.dp))
        ConditionBadge(condition)
    }
    Spacer(Modifier.height(8.dp))

    if (props != null) {
        val prec = precision.coerceIn(0, 6)
        val fmt = { v: Double ->
            if (useScientificNotation) "%.${prec}e".format(v)
            else "%.${prec}f".format(v)
        }
        val rows = listOf(
            "Specific Volume" to "${fmt(props.v)} m\u00b3/kg" to imperial(props.v * M3KG_TO_FT3LB, "ft\u00b3/lb"),
            "Specific Enthalpy" to "${fmt(props.h)} kJ/kg" to imperial(props.h * KJKG_TO_BTULB, "Btu/lb"),
            "Specific Entropy" to "${fmt(props.s)} kJ/(kg\u00b7K)" to imperial(props.s * KJKGK_TO_BTULBR, "Btu/(lb\u00b7\u00b0R)")
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { (labelValue, imp) ->
                        SteamPropCard(
                            label = labelValue.first,
                            value = labelValue.second,
                            imperial = imp,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    if (row.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private fun imperial(v: Double, unit: String): String = "%.4f %s".format(v, unit)

private data class PropEntry(val label: String, val value: String, val imperial: String? = null)

@Composable
private fun PsychroInputSection(state: SteamUiState, viewModel: ThermoViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = state.psychroInputMode == PsychroInputMode.RH,
                onClick = { viewModel.setPsychroInputMode(PsychroInputMode.RH) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primary,
                    activeContentColor = MaterialTheme.colorScheme.onPrimary,
                    inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) { Text("Use RH") }
            SegmentedButton(
                selected = state.psychroInputMode == PsychroInputMode.WBT,
                onClick = { viewModel.setPsychroInputMode(PsychroInputMode.WBT) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primary,
                    activeContentColor = MaterialTheme.colorScheme.onPrimary,
                    inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) { Text("Use wet bulb") }
        }

        // DBT
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NumberField(
                value = state.psychroDbt,
                onValueChange = { viewModel.setPsychroDbt(it) },
                label = "Dry Bulb Temp",
                suffix = viewModel.tempUnitLabel(state.psychroTempUnit),
                modifier = Modifier.weight(1f)
            )
            TempUnitSelector(
                currentUnit = state.psychroTempUnit,
                onSelect = { viewModel.setPsychroTempUnit(it) }
            )
        }

        // RH or WBT
        if (state.psychroInputMode == PsychroInputMode.RH) {
            NumberField(
                value = state.psychroRh,
                onValueChange = { viewModel.setPsychroRh(it) },
                label = "Relative Humidity",
                suffix = "%",
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            NumberField(
                value = state.psychroWbt,
                onValueChange = { viewModel.setPsychroWbt(it) },
                label = "Wet Bulb Temp",
                suffix = viewModel.tempUnitLabel(state.psychroTempUnit),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Atmospheric pressure
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NumberField(
                value = state.psychroPAtm,
                onValueChange = { viewModel.setPsychroPAtm(it) },
                label = "Atm Pressure",
                modifier = Modifier.weight(1f)
            )
            UnitDropdown(
                selected = ConversionUnit(state.psychroPAtmUnit.label, state.psychroPAtmUnit.label, 1.0),
                units = PsychroPressUnit.entries.map { ConversionUnit(it.label, it.label, 1.0) },
                onSelected = {
                    val unit = PsychroPressUnit.entries.first { u -> u.label == it.name }
                    viewModel.setPsychroPAtmUnit(unit)
                },
                label = "Unit",
                modifier = Modifier.weight(0.8f)
            )
        }

        if (state.psychroError != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = state.psychroError,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun PsychroResultsSection(state: SteamUiState) {
    val result = state.psychroResult ?: return
    Spacer(Modifier.height(16.dp))
    Text("Psychrometric Properties", style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(8.dp))

    val prec = state.decimalPlaces.coerceIn(0, 6)
    val fmt = { v: Double ->
        if (state.useScientificNotation) "%.${prec}e".format(v)
        else "%.${prec}f".format(v)
    }

    val rows = buildList {
        add("Humidity Ratio (W)" to "${fmt(result.w)} kg/kg" to imperial(result.w * 7000.0, "gr/lb"))
        add("Dew Point" to "${fmt(result.dpt_C)}\u00b0C" to imperial(result.dpt_C * 9.0 / 5.0 + 32.0, "\u00b0F"))
        if (state.psychroInputMode != PsychroInputMode.WBT) {
            add("Wet Bulb" to "${fmt(result.twb_C)}\u00b0C" to null)
        }
        add("Specific Volume (v)" to "${fmt(result.v)} m\u00b3/kg" to imperial(result.v * 16.0185, "ft\u00b3/lb"))
        add("Specific Enthalpy (h)" to "${fmt(result.h)} kJ/kg" to imperial(result.h * 0.4299, "Btu/lb"))
        add("Vapor Pressure (p_v)" to "${fmt(result.p_v_kPa)} kPa" to imperial(result.p_v_kPa * 0.145038, "psi"))
        add("Degree of Saturation (\u03bc)" to "${fmt(result.mu)}" to null)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { (labelValue, imp) ->
                    SteamPropCard(
                        label = labelValue.first,
                        value = labelValue.second,
                        imperial = imp,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Psychrometric Chart", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))

        val pAtmPa = (state.psychroPAtm.toDoubleOrNull() ?: 101.325) * state.psychroPAtmUnit.toPa
        PsychrometricChart(
            result = result,
            pAtmPa = pAtmPa,
            modifier = Modifier.padding(bottom = 8.dp)
        )
    }
}

@Composable
private fun SteamPropCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    imperial: String? = null,
    onClick: (() -> Unit)? = null
) {
    val cardBlue = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primaryContainer else Color(0xFFB3D4FC)
    Card(
        onClick = onClick ?: {},
        enabled = onClick != null,
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = cardBlue,
            disabledContainerColor = cardBlue
        )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            if (imperial != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = imperial,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
