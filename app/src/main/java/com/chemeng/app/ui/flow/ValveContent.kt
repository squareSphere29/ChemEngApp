package com.chemeng.app.ui.flow

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.chemeng.app.data.conversion.ConversionUnit
import com.chemeng.app.data.fluid.FluidPreset
import com.chemeng.app.ui.components.FluidPresetSelector
import com.chemeng.app.ui.components.NumberField
import com.chemeng.app.ui.components.UnitDropdown

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ValveContent(
    viewModel: FlowViewModel,
    padding: androidx.compose.foundation.layout.PaddingValues
) {
    val state by viewModel.state.collectAsState()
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
                selected = pumpState.valveMode == ValveMode.CV,
                onClick = { viewModel.setValveMode(ValveMode.CV) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primary,
                    activeContentColor = MaterialTheme.colorScheme.onPrimary,
                    inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) { Text("Cv Sizing") }
            SegmentedButton(
                selected = pumpState.valveMode == ValveMode.RESTRICTION,
                onClick = { viewModel.setValveMode(ValveMode.RESTRICTION) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primary,
                    activeContentColor = MaterialTheme.colorScheme.onPrimary,
                    inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) { Text("Restrictions") }
        }

        Spacer(Modifier.height(12.dp))

        when (pumpState.valveMode) {
            ValveMode.CV -> CvSizingContent(pumpState, viewModel)
            ValveMode.RESTRICTION -> RestrictionContent(pumpState, viewModel)
        }
    }
}

@Composable
private fun CvSizingContent(
    ps: PumpUiState,
    viewModel: FlowViewModel
) {
    val cardBlue = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primaryContainer else Color(0xFFB3D4FC)

    if (ps.cvResult.isNotEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = cardBlue)
        ) {
            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Flow Coeff (Cv)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(ps.cvResult, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(Modifier.height(12.dp))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Text(
            text = "Liquid only \u2014 Cv per Crane TP-410 is defined for water at 60\u00b0F, \u0394P = 1 psi",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(12.dp)
        )
    }
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NumberField(
            value = ps.valveFlowRate,
            onValueChange = { viewModel.setValveFlowRate(it) },
            label = "Flow Rate",
            modifier = Modifier.weight(1f)
        )
        UnitDropdown(
            selected = ps.valveFlowUnit,
            units = FlowUnits.volumetricUnits,
            onSelected = { viewModel.setValveFlowUnit(it) },
            label = "Unit",
            modifier = Modifier.weight(1f)
        )
    }

    val pressUnits = PumpUnits.pressUnits

    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        NumberField(value = ps.valveSg, onValueChange = { viewModel.setValveSg(it) }, label = "SG", modifier = Modifier.weight(1f))
        NumberField(value = ps.valveDeltaP, onValueChange = { viewModel.setValveDeltaP(it) }, label = "\u0394P", modifier = Modifier.weight(1f))
        UnitDropdown(selected = ps.valvePressUnit, units = pressUnits, onSelected = { viewModel.setValvePressUnit(it) }, label = "", modifier = Modifier.weight(0.7f))
    }
}

@Composable
private fun RestrictionContent(
    ps: PumpUiState,
    viewModel: FlowViewModel
) {
    val cardBlue = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primaryContainer else Color(0xFFB3D4FC)

    if (ps.restrictionResult.isNotEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = cardBlue)
        ) {
            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Flow Rate", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(4.dp))
                Text(ps.restrictionResult, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(Modifier.height(12.dp))
    }

    Spacer(Modifier.height(8.dp))
    Text("Restriction Type", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        RestrictionType.entries.forEachIndexed { i, rt ->
            SegmentedButton(
                selected = ps.restrictionType == rt,
                onClick = { viewModel.setRestrictionType(rt) },
                shape = SegmentedButtonDefaults.itemShape(index = i, count = RestrictionType.entries.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primary,
                    activeContentColor = MaterialTheme.colorScheme.onPrimary,
                    inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) { Text(rt.name.lowercase().replaceFirstChar { it.uppercase() }) }
        }
    }

    val pressUnits = PumpUnits.pressUnits
    val diameterUnits = listOf(
        ConversionUnit("mm", "mm", 1.0, isSi = true),
        ConversionUnit("in", "in", 25.4)
    )

    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NumberField(value = ps.restrictionPipeId, onValueChange = { viewModel.setRestrictionPipeId(it) }, label = "Pipe ID", modifier = Modifier.weight(1f))
        NumberField(value = ps.restrictionOrificeId, onValueChange = { viewModel.setRestrictionOrificeId(it) }, label = "Orifice ID", modifier = Modifier.weight(1f))
        UnitDropdown(selected = ps.restrictionDiameterUnit, units = diameterUnits, onSelected = { viewModel.setRestrictionDiameterUnit(it) }, label = "", modifier = Modifier.weight(0.7f))
    }

    if (ps.restrictionType == RestrictionType.ORIFICE) {
        Spacer(Modifier.height(8.dp))
        Text("Tap Type", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            TapType.entries.forEachIndexed { i, tt ->
                SegmentedButton(
                    selected = ps.tapType == tt,
                    onClick = { viewModel.setTapType(tt) },
                    shape = SegmentedButtonDefaults.itemShape(index = i, count = TapType.entries.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.primary,
                        activeContentColor = MaterialTheme.colorScheme.onPrimary,
                        inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Text(
                        when (tt) {
                            TapType.CORNER -> "Corner"
                            TapType.FLANGE -> "Flange"
                            TapType.D_D2 -> "D-D/2"
                        }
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
        NumberField(value = ps.restrictionDeltaP, onValueChange = { viewModel.setRestrictionDeltaP(it) }, label = "\u0394P", modifier = Modifier.weight(1f))
        UnitDropdown(selected = ps.restrictionPressUnit, units = pressUnits, onSelected = { viewModel.setRestrictionPressUnit(it) }, label = "", modifier = Modifier.weight(0.7f))
        NumberField(value = ps.restrictionDensity, onValueChange = { viewModel.setRestrictionDensity(it) }, label = "Density", modifier = Modifier.weight(1f))
        UnitDropdown(
            selected = ps.restrictionDensityUnit,
            units = listOf(
                ConversionUnit("kg/m\u00b3", "kg/m\u00b3", 1.0, isSi = true),
                ConversionUnit("lb/ft\u00b3", "lb/ft\u00b3", 16.0185)
            ),
            onSelected = { viewModel.setRestrictionDensityUnit(it) },
            label = "",
            modifier = Modifier.weight(0.7f)
        )
    }
}
