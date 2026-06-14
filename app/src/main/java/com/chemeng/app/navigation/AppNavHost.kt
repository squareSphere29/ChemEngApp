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

@Composable
fun AppNavHost(
    navController: NavHostController,
    onDrawerOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Converter.route,
        modifier = modifier,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None }
    ) {
        composable(Screen.Converter.route) { ConverterScreen(onDrawerOpen = onDrawerOpen) }
        composable(ROUTE_FLOW_PIPE) { FlowScreen(subMode = FlowSubMode.PIPE, onDrawerOpen = onDrawerOpen) }
        composable(ROUTE_FLOW_PUMP) { FlowScreen(subMode = FlowSubMode.PUMP, onDrawerOpen = onDrawerOpen) }
        composable(ROUTE_FLOW_VALVES) { FlowScreen(subMode = FlowSubMode.VALVES, onDrawerOpen = onDrawerOpen) }
        composable(Screen.Thermo.route) { ThermoScreen(onDrawerOpen = onDrawerOpen, initialMode = ThermoMode.STEAM) }
        composable(ROUTE_PSYCHRO) { ThermoScreen(onDrawerOpen = onDrawerOpen, initialMode = ThermoMode.PSYCHRO) }
    }
}
