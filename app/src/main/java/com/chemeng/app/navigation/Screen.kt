package com.chemeng.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.Waves
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

const val ROUTE_FLOW_PIPE = "flow/pipe"
const val ROUTE_FLOW_PUMP = "flow/pump"
const val ROUTE_FLOW_VALVES = "flow/valves"
const val ROUTE_PSYCHRO = "steam/psychro"

data class SubModeItem(
    val label: String,
    val icon: @Composable () -> Unit,
    val route: String
)

sealed class Screen(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Converter : Screen("converter", "Converter", Icons.AutoMirrored.Filled.CompareArrows)
    data object Flow : Screen("flow", "Flow", Icons.Default.Waves)
    data object Thermo : Screen("steam", "Thermo", Icons.Default.DeviceThermostat)

    companion object {
        val tabs = listOf(Converter, Flow, Thermo)
    }
}
