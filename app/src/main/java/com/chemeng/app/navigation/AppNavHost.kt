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
import com.chemeng.app.ui.thermo.ThermoScreen
import com.chemeng.app.ui.tool.ToolScreen

@Composable
fun AppNavHost(
    navController: NavHostController,
    onDrawerOpen: () -> Unit,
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
            FlowScreen(onDrawerOpen = onDrawerOpen)
        }
        composable(route = ROUTE_STEAM_PATTERN) {
            ThermoScreen(onDrawerOpen = onDrawerOpen)
        }
        composable(route = ROUTE_TOOL_PATTERN) {
            ToolScreen(onToggleDrawer = onDrawerOpen)
        }
    }
}

