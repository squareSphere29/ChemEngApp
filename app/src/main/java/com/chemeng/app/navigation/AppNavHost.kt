package com.chemeng.app.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.chemeng.app.ui.converter.ConverterScreen
import com.chemeng.app.ui.flow.FlowScreen
import com.chemeng.app.ui.flow.FlowSubMode
import com.chemeng.app.ui.thermo.ThermoMode
import com.chemeng.app.ui.thermo.ThermoScreen
import com.chemeng.app.ui.tool.ToolScreen
import com.chemeng.app.ui.tool.ToolSubMode

@Composable
fun AppNavHost(
    navController: NavHostController,
    onDrawerOpen: () -> Unit,
    flowSubMode: FlowSubMode,
    thermoMode: ThermoMode,
    toolSubMode: ToolSubMode = ToolSubMode.HEAT_EXCHANGER,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = ROUTE_CONVERTER,
        modifier = modifier,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None }
    ) {
        composable(ROUTE_CONVERTER) { ConverterScreen(onDrawerOpen = onDrawerOpen) }
        composable(route = ROUTE_FLOW_PATTERN) {
            FlowScreen(subMode = flowSubMode, onDrawerOpen = onDrawerOpen)
        }
        composable(route = ROUTE_STEAM_PATTERN) {
            ThermoScreen(initialMode = thermoMode, onDrawerOpen = onDrawerOpen)
        }
        composable(route = ROUTE_TOOL_PATTERN) {
            ToolScreen(onToggleDrawer = onDrawerOpen)
        }
    }
}
