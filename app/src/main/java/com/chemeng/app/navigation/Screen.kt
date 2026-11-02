package com.chemeng.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.chemeng.app.ui.flow.FlowSubMode
import com.chemeng.app.ui.thermo.ThermoMode
import com.chemeng.app.ui.tool.ToolSubMode

const val ROUTE_CONVERTER = "converter"
const val ROUTE_FLOW = "flow"
const val ROUTE_STEAM = "steam"
const val ROUTE_TOOL = "tool"
const val ROUTE_FLOW_PATTERN = "flow/{subMode}"
const val ROUTE_STEAM_PATTERN = "steam/{subMode}"
const val ROUTE_TOOL_PATTERN = "tool/{subMode}"
const val ROUTE_FLOW_PIPE = "flow/pipe"
const val ROUTE_FLOW_PUMP = "flow/pump"
const val ROUTE_FLOW_VALVES = "flow/valves"
const val ROUTE_STEAM_SUB = "steam/steam"
const val ROUTE_PSYCHRO = "steam/psychro"
const val ROUTE_FLUID_EST = "steam/fluid_est"
const val ROUTE_HEX = "tool/hex"

val LocalFlowSubMode = compositionLocalOf { FlowSubMode.PIPE }
val LocalThermoMode = compositionLocalOf { ThermoMode.STEAM }
val LocalToolSubMode = compositionLocalOf { ToolSubMode.HEAT_EXCHANGER }

data class SubModeItem(
    val label: String,
    val icon: @Composable () -> Unit,
    val route: String
)

