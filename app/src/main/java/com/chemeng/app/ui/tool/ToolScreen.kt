package com.chemeng.app.ui.tool

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chemeng.app.data.tool.HexFlowType
import com.chemeng.app.data.tool.SideData
import com.chemeng.app.data.tool.U_PRESETS
import com.chemeng.app.ui.components.NumberField
import androidx.compose.material3.OutlinedTextFieldDefaults

@Composable
fun ToolScreen(
    onToggleDrawer: () -> Unit = {},
    viewModel: ToolViewModel = viewModel()
) {
    val state by viewModel.hexState.collectAsState()
    val result by viewModel.hexResult.collectAsState()
    val sug by viewModel.suggestedU.collectAsState()
    val sci by viewModel.useScientificNotation.collectAsState()
    val dec by viewModel.decimalPlaces.collectAsState()
    val fmt: (Double) -> String = { v ->
        val p = dec.coerceIn(0, 6)
        if (sci) "%.${p}e".format(v)
        else if (v == 0.0) "0"
        else "%.${p}f".format(v)
    }
    var showResults by remember { mutableStateOf(false) }
    val hexFieldColors = OutlinedTextFieldDefaults.colors(
        unfocusedBorderColor = Color.Black,
        focusedBorderColor = Color.Black,
        unfocusedTextColor = Color.Black,
        focusedTextColor = Color.Black,
        unfocusedLabelColor = Color.Black,
        focusedLabelColor = Color.Black,
        unfocusedSuffixColor = Color.Black,
        focusedSuffixColor = Color.Black,
        cursorColor = Color.Black
    )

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
                    IconButton(onClick = onToggleDrawer) {
                        Icon(Icons.Default.Menu, "Menu", tint = MaterialTheme.colorScheme.onPrimary)
                    }
                    Text(
                        "Heat Exchanger",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.titleLarge,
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
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val opts = listOf("SI" to false, "Imperial" to true)
                opts.forEachIndexed { i, (label, imp) ->
                    SegmentedButton(
                        selected = state.useImperial == imp,
                        onClick = { if (state.useImperial != imp) viewModel.toggleUnits() },
                        shape = SegmentedButtonDefaults.itemShape(i, 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = MaterialTheme.colorScheme.primary,
                            activeContentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) { Text(label) }
                }
            }

            Spacer(Modifier.height(10.dp))

            var typeExpanded by remember { mutableStateOf(false) }
            var typeWidth by remember { mutableIntStateOf(0) }
            val typeDensity = LocalDensity.current
            Column(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().onSizeChanged { typeWidth = it.width }) {
                    OutlinedButton(
                        onClick = { typeExpanded = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(state.hexType.label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                DropdownMenu(
                    expanded = typeExpanded,
                    onDismissRequest = { typeExpanded = false },
                    modifier = Modifier.width(with(typeDensity) { typeWidth.toDp() })
                ) {
                    HexFlowType.entries.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type.label) },
                            onClick = {
                                viewModel.setHexType(type)
                                typeExpanded = false
                            }
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("Inputs" to false, "Results" to true).forEachIndexed { i, (label, isRes) ->
                    SegmentedButton(
                        selected = showResults == isRes,
                        onClick = { showResults = isRes },
                        shape = SegmentedButtonDefaults.itemShape(i, 2),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = MaterialTheme.colorScheme.primary,
                            activeContentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) { Text(label) }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (showResults) {
                val imp = state.useImperial
                val entries = buildList<ResultEntry> {
                    result.Q_kW?.let { add(ResultEntry("Heat Duty (Q)", fmt(if (imp) it * 3412.14 else it) + if (imp) " Btu/hr" else " kW")) }
                    result.hotDeltaT?.let { add(ResultEntry("Hot \u0394T", fmt(if (imp) it * 1.8 else it) + if (imp) " \u00B0F" else " \u00B0C")) }
                    result.coldDeltaT?.let { add(ResultEntry("Cold \u0394T", fmt(if (imp) it * 1.8 else it) + if (imp) " \u00B0F" else " \u00B0C")) }
                    result.LMTD?.let { add(ResultEntry("LMTD", fmt(if (imp) it * 1.8 else it) + if (imp) " °F" else " °C")) }
                    result.F?.let { add(ResultEntry("F Correction", fmt(it))) }
                    result.A_m2?.let { add(ResultEntry("Area (A)", fmt(if (imp) it * 10.7639 else it) + if (imp) " ft\u00B2" else " m\u00B2")) }
                }
                if (entries.isNotEmpty()) {
                    ResultGrid(entries)
                    Spacer(Modifier.height(12.dp))
                } else {
                    Text("No results yet", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                }

                result.warning?.let { warn ->
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF9C4))) {
                        Text(warn, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFE65100), modifier = Modifier.padding(12.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                }

                result.error?.let { err ->
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFCDD2))) {
                        Text(err, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFB71C1C), modifier = Modifier.padding(12.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                }

                result.hint?.let { hint ->
                    Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth())
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StreamColumn(
                        label = "Hot Side",
                        data = state.hot,
                        onFieldChange = { f, v -> viewModel.updateHot(f, v) },
                        onReset = { viewModel.resetHot() },
                        useImperial = state.useImperial,
                        bg = Color(0xFFFFEBEE),
                        colors = hexFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    StreamColumn(
                        label = "Cold Side",
                        data = state.cold,
                        onFieldChange = { f, v -> viewModel.updateCold(f, v) },
                        onReset = { viewModel.resetCold() },
                        useImperial = state.useImperial,
                        bg = Color(0xFFE3F2FD),
                        colors = hexFieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))

                NumberField(
                    value = state.Q,
                    onValueChange = { viewModel.setQ(it) },
                    label = "Heat Duty (Q)",
                    suffix = if (state.useImperial) "Btu/hr" else "kW"
                )

                Spacer(Modifier.height(8.dp))

                if (state.hexType != HexFlowType.COUNTERFLOW) {
                    NumberField(
                        value = state.F,
                        onValueChange = { viewModel.setF(it) },
                        label = "F Correction Factor"
                    )
                    Spacer(Modifier.height(8.dp))
                }

                NumberField(
                    value = state.U,
                    onValueChange = { viewModel.updateU(it) },
                    label = "Overall HTC (U)",
                    suffix = if (state.useImperial) "Btu/(hr\u00B7ft\u00B2\u00B7\u00B0F)" else "W/(m\u00B2\u00B7K)"
                )

                Spacer(Modifier.height(8.dp))

                var presetExpanded by remember { mutableStateOf(false) }
                var presetWidth by remember { mutableIntStateOf(0) }
                val presetDensity = LocalDensity.current
                Column(Modifier.fillMaxWidth()) {
                    Box(Modifier.fillMaxWidth().onSizeChanged { presetWidth = it.width }) {
                        OutlinedButton(
                            onClick = { presetExpanded = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Typical U values...", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    DropdownMenu(
                        expanded = presetExpanded,
                        onDismissRequest = { presetExpanded = false },
                        modifier = Modifier.width(with(presetDensity) { presetWidth.toDp() })
                    ) {
                        U_PRESETS.forEach { preset ->
                            DropdownMenuItem(
                                text = { Text(preset.label, style = MaterialTheme.typography.bodySmall) },
                                onClick = {
                                    viewModel.updateU(fmt(preset.uMid))
                                    presetExpanded = false
                                }
                            )
                        }
                    }
                }

                sug?.let { u ->
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = { viewModel.updateU(fmt(u.uMid)) }) {
                        Text(
                            "Suggested U: ${fmt(u.uMid)} W/(m\u00B2\u00B7K) (${u.hotDesc} / ${u.coldDesc})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamColumn(
    label: String,
    data: SideData,
    onFieldChange: (String, String) -> Unit,
    onReset: () -> Unit,
    useImperial: Boolean,
    bg: Color,
    colors: TextFieldColors,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = bg)) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.Black,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onReset) {
                    Icon(Icons.Default.Refresh, "Reset", tint = Color.Black)
                }
            }
            Spacer(Modifier.height(8.dp))
            NumberField(
                value = data.m,
                onValueChange = { onFieldChange("m", it) },
                label = "Mass Flow (m)",
                suffix = if (useImperial) "lb/s" else "kg/s",
                colors = colors
            )
            Spacer(Modifier.height(4.dp))
            NumberField(
                value = data.cp,
                onValueChange = { onFieldChange("cp", it) },
                label = "Specific Heat (Cp)",
                suffix = if (useImperial) "Btu/(lb\u00B7\u00B0F)" else "kJ/(kg\u00B7K)",
                colors = colors
            )
            Spacer(Modifier.height(4.dp))
            NumberField(
                value = data.T_in,
                onValueChange = { onFieldChange("T_in", it) },
                label = "Inlet Temp (Ti)",
                suffix = if (useImperial) "\u00B0F" else "\u00B0C",
                colors = colors
            )
            Spacer(Modifier.height(4.dp))
            NumberField(
                value = data.T_out,
                onValueChange = { onFieldChange("T_out", it) },
                label = "Outlet Temp (To)",
                suffix = if (useImperial) "\u00B0F" else "\u00B0C",
                colors = colors
            )
        }
    }
}

private data class ResultEntry(val label: String, val value: String)

@Composable
private fun ResultGrid(items: List<ResultEntry>) {
    val bg = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primaryContainer
             else Color(0xFFB3D4FC)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { row ->
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { entry ->
                    Card(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = bg)
                    ) {
                        Column(
                            Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                entry.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                entry.value,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ResultGridPreview() {
    ResultGrid(listOf(
        ResultEntry("Heat Duty (Q)", "100 kW"),
        ResultEntry("LMTD", "45.2 \u00B0C"),
        ResultEntry("F Correction", "0.95"),
        ResultEntry("Area (A)", "12.5 m\u00B2")
    ))
}
