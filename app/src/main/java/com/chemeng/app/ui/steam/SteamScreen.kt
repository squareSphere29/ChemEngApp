package com.chemeng.app.ui.steam

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chemeng.app.data.conversion.ConversionUnit
import com.chemeng.app.data.settings.UserPreferences
import com.chemeng.app.data.steam.SaturatedPoint
import com.chemeng.app.ui.components.NumberField
import com.chemeng.app.ui.components.SettingsDialog
import com.chemeng.app.ui.components.UnitDropdown
import kotlinx.coroutines.launch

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
private const val BAR_TO_PSI = 14.503773773

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SteamScreen(
    viewModel: SteamViewModel = viewModel()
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
                        text = "Steam Properties",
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
            ModeSelector(mode = state.mode, onModeSelected = { viewModel.setMode(it) })

            Spacer(Modifier.height(16.dp))

            when (state.mode) {
                SteamMode.SATURATED -> {
                    SatInputSelector(
                        mode = state.satInputMode,
                        onModeSelected = { viewModel.setSatInputMode(it) }
                    )
                    Spacer(Modifier.height(12.dp))

                    if (state.satInputMode == SatInputMode.TEMPERATURE) {
                        TemperatureInputRow(
                            value = state.inputValue,
                            unit = state.inputUnit,
                            onValueChange = { viewModel.setInputValue(it) },
                            onToggleUnit = { viewModel.toggleTempUnit() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NumberField(
                                value = state.inputValue,
                                onValueChange = { viewModel.setInputValue(it) },
                                label = "Pressure",
                                modifier = Modifier.weight(1f)
                            )
                            UnitDropdown(
                                selected = pressureOptions.first { it.name == "${state.pressureUnit.label} ${if (state.isGauge) "g" else "abs"}" },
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
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    val errMsg = state.error
                    if (errMsg != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = errMsg,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }

                    state.result?.let { point ->
                        Spacer(Modifier.height(16.dp))
                        Text("Quality Calculator", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NumberField(
                                value = state.qualityInput,
                                onValueChange = { viewModel.setQualityInput(it) },
                                label = "Given Enthalpy (h)",
                                modifier = Modifier.weight(1f)
                            )
                            UnitDropdown(
                                selected = if (state.enthalpyUnit == EnthalpyUnit.KJ_KG) kJUnit else btuUnit,
                                units = listOf(kJUnit, btuUnit),
                                onSelected = {
                                    viewModel.setEnthalpyUnit(
                                        if (it == kJUnit) EnthalpyUnit.KJ_KG else EnthalpyUnit.BTU_LB
                                    )
                                },
                                label = "Unit",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        val qErr = state.qualityError
                        if (qErr != null) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = qErr,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                        SaturatedPropertiesGrid(
                            point, state.precision, state.satInputMode,
                            state.pressureUnit, state.isGauge,
                            state.qualityResult,
                            useScientificNotation = state.useScientificNotation,
                            onToggleGauge = { viewModel.toggleGauge() }
                        )
                    }
                }
                SteamMode.SUPERHEATED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NumberField(
                            value = state.inputValue,
                            onValueChange = { viewModel.setInputValue(it) },
                            label = "Temperature",
                            suffix = state.inputUnit,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { viewModel.toggleTempUnit() }) {
                            Icon(
                                imageVector = Icons.Default.Thermostat,
                                contentDescription = "Toggle temperature unit",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NumberField(
                            value = state.secondaryValue,
                            onValueChange = { viewModel.setSecondaryValue(it) },
                            label = "Pressure",
                            modifier = Modifier.weight(1f)
                        )
                        UnitDropdown(
                            selected = pressureOptions.first { it.name == "${state.pressureUnit.label} ${if (state.isGauge) "g" else "abs"}" },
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
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val errMsg = state.error
                    if (errMsg != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = errMsg,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }

                    if (state.isSuperheated) {
                        state.superheated?.let { sh ->
                            Spacer(Modifier.height(16.dp))
                            SuperheatedPropertiesGrid(
                                sh, state.precision,
                                state.pressureUnit, state.isGauge,
                                useScientificNotation = state.useScientificNotation,
                                onToggleGauge = { viewModel.toggleGauge() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeSelector(mode: SteamMode, onModeSelected: (SteamMode) -> Unit) {
    val activeBg = MaterialTheme.colorScheme.primary
    val activeFg = MaterialTheme.colorScheme.onPrimary
    val inactiveBg = MaterialTheme.colorScheme.surfaceVariant
    val inactiveFg = MaterialTheme.colorScheme.onSurfaceVariant
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = mode == SteamMode.SATURATED,
            onClick = { onModeSelected(SteamMode.SATURATED) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            colors = SegmentedButtonDefaults.colors(
                activeContainerColor = activeBg,
                activeContentColor = activeFg,
                inactiveContainerColor = inactiveBg,
                inactiveContentColor = inactiveFg
            )
        ) { Text("Saturated") }
        SegmentedButton(
            selected = mode == SteamMode.SUPERHEATED,
            onClick = { onModeSelected(SteamMode.SUPERHEATED) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            colors = SegmentedButtonDefaults.colors(
                activeContainerColor = activeBg,
                activeContentColor = activeFg,
                inactiveContainerColor = inactiveBg,
                inactiveContentColor = inactiveFg
            )
        ) { Text("Superheated") }
    }
}

@Composable
private fun SatInputSelector(
    mode: SatInputMode,
    onModeSelected: (SatInputMode) -> Unit
) {
    val activeBg = MaterialTheme.colorScheme.primary
    val activeFg = MaterialTheme.colorScheme.onPrimary
    val inactiveBg = MaterialTheme.colorScheme.surfaceVariant
    val inactiveFg = MaterialTheme.colorScheme.onSurfaceVariant
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = mode == SatInputMode.TEMPERATURE,
            onClick = { onModeSelected(SatInputMode.TEMPERATURE) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            colors = SegmentedButtonDefaults.colors(
                activeContainerColor = activeBg,
                activeContentColor = activeFg,
                inactiveContainerColor = inactiveBg,
                inactiveContentColor = inactiveFg
            )
        ) { Text("By Temperature") }
        SegmentedButton(
            selected = mode == SatInputMode.PRESSURE,
            onClick = { onModeSelected(SatInputMode.PRESSURE) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            colors = SegmentedButtonDefaults.colors(
                activeContainerColor = activeBg,
                activeContentColor = activeFg,
                inactiveContainerColor = inactiveBg,
                inactiveContentColor = inactiveFg
            )
        ) { Text("By Pressure") }
    }
}

@Composable
private fun TemperatureInputRow(
    value: String,
    unit: String,
    onValueChange: (String) -> Unit,
    onToggleUnit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        NumberField(
            value = value,
            onValueChange = onValueChange,
            label = "Temperature",
            suffix = unit,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        IconButton(onClick = onToggleUnit) {
            Icon(
                imageVector = Icons.Default.Thermostat,
                contentDescription = "Toggle temperature unit",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SuperheatedPropertiesGrid(
    sh: SuperheatedState,
    precision: Int,
    pressureUnit: PressureUnit,
    isGauge: Boolean,
    useScientificNotation: Boolean = false,
    onToggleGauge: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Superheated Steam", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.width(8.dp))
        Text(
            text = "SUPERHEATED",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFE65100),
            modifier = Modifier
                .background(Color(0xFFFFE0B2), RoundedCornerShape(4.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
    Spacer(Modifier.height(8.dp))

    val prec = precision.coerceIn(0, 6)
    val fmt = { v: Double ->
        if (useScientificNotation) "%.${prec}e".format(v)
        else "%.${prec}f".format(v)
    }
    val rows = listOf(
        "Specific Volume" to "${fmt(sh.v)} m\u00b3/kg" to imperial(sh.v * M3KG_TO_FT3LB, "ft\u00b3/lb"),
        "Specific Enthalpy" to "${fmt(sh.h)} kJ/kg" to imperial(sh.h * KJKG_TO_BTULB, "Btu/lb"),
        "Specific Entropy" to "${fmt(sh.s)} kJ/(kg\u00b7K)" to imperial(sh.s * KJKGK_TO_BTULBR, "Btu/(lb\u00b7\u00b0R)")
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

private fun imperial(v: Double, unit: String): String = "%.4f %s".format(v, unit)

private data class PropEntry(val label: String, val value: String, val imperial: String? = null)

@Composable
private fun SaturatedPropertiesGrid(
    point: SaturatedPoint,
    precision: Int,
    inputMode: SatInputMode,
    pressureUnit: PressureUnit,
    isGauge: Boolean,
    qualityResult: com.chemeng.app.ui.steam.QualityResult? = null,
    useScientificNotation: Boolean = false,
    onToggleGauge: () -> Unit = {}
) {
    Text("Saturated Steam Properties", style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(8.dp))

    val prec = precision.coerceIn(0, 6)
    val fmt = { v: Double ->
        if (useScientificNotation) "%.${prec}e".format(v)
        else "%.${prec}f".format(v)
    }
    val allRows = mutableListOf<PropEntry>()

    if (inputMode != SatInputMode.TEMPERATURE) {
        val f = point.temperatureC * 9.0 / 5.0 + 32.0
        allRows.add(PropEntry("Temperature", "${fmt(point.temperatureC)} °C", imperial(f, "°F")))
    }
    if (inputMode != SatInputMode.PRESSURE) {
        val pIn = point.pressureBar / pressureUnit.toBar
        val pDisplay = if (isGauge) pIn - 1.01325 / pressureUnit.toBar else pIn
        val gaugeLabel = if (isGauge) "g" else "abs"
        val psiDisplay = if (isGauge) (point.pressureBar - 1.01325) * BAR_TO_PSI else point.pressureBar * BAR_TO_PSI
        allRows.add(PropEntry("Pressure [$gaugeLabel]", "${fmt(pDisplay)} ${pressureUnit.label}", imperial(psiDisplay, "psi")))
    }
    qualityResult?.let {
        allRows.add(PropEntry("Quality (x)", "${fmt(it.quality)}%"))
    }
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
                        onClick = if (entry.label.startsWith("Pressure")) onToggleGauge else null,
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
