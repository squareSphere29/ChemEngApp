package com.chemeng.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Science

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.chemeng.app.navigation.AppNavHost
import com.chemeng.app.navigation.LocalFlowSubMode
import com.chemeng.app.navigation.LocalThermoMode
import com.chemeng.app.navigation.LocalToolSubMode
import com.chemeng.app.navigation.ROUTE_CONVERTER
import com.chemeng.app.navigation.ROUTE_FLOW
import com.chemeng.app.navigation.ROUTE_STEAM
import com.chemeng.app.navigation.ROUTE_TOOL
import com.chemeng.app.navigation.ROUTE_FLOW_PIPE
import com.chemeng.app.navigation.ROUTE_FLOW_PUMP
import com.chemeng.app.navigation.ROUTE_FLOW_VALVES
import com.chemeng.app.navigation.ROUTE_STEAM_SUB
import com.chemeng.app.navigation.ROUTE_FLUID_EST
import com.chemeng.app.navigation.ROUTE_PSYCHRO
import com.chemeng.app.navigation.ROUTE_HEX
import com.chemeng.app.navigation.SubModeItem
import com.chemeng.app.ui.flow.FlowSubMode
import com.chemeng.app.ui.thermo.ThermoMode
import com.chemeng.app.ui.tool.ToolSubMode
import com.chemeng.app.data.settings.UserPreferences
import com.chemeng.app.ui.components.SettingsDialog
import com.chemeng.app.ui.theme.ChemEngTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ChemEngTheme {
                ChemEngAppMain()
            }
        }
    }
}

@Composable
fun ChemEngAppMain() {
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route
    var flowSubMode by remember { mutableStateOf(FlowSubMode.PIPE) }
    var thermoMode by remember { mutableStateOf(ThermoMode.STEAM) }
    var toolSubMode by remember { mutableStateOf(ToolSubMode.HEAT_EXCHANGER) }
    val context = LocalContext.current
    val prefs = remember { UserPreferences(context) }
    val sciNotation by prefs.useScientificNotation.collectAsState(initial = false)
    val decPlaces by prefs.decimalPlaces.collectAsState(initial = 4)
    var showSettings by remember { mutableStateOf(false) }
    var flowExpanded by remember { mutableStateOf(false) }
    var thermoExpanded by remember { mutableStateOf(false) }
    var toolExpanded by remember { mutableStateOf(false) }

    val currentTab = when {
        currentRoute == null -> ROUTE_CONVERTER
        currentRoute.startsWith(ROUTE_FLOW) -> ROUTE_FLOW
        currentRoute.startsWith(ROUTE_STEAM) -> ROUTE_STEAM
        currentRoute.startsWith(ROUTE_TOOL) -> ROUTE_TOOL
        else -> ROUTE_CONVERTER
    }

    val onDrawerOpen: () -> Unit = remember { { scope.launch { drawerState.open() } } }

    val subModeItems = remember(currentTab) {
        when (currentTab) {
            ROUTE_FLOW -> listOf(
                SubModeItem("Pipe Flow", { Icon(painterResource(R.drawable.ic_pipe), contentDescription = "Pipe Flow") }, ROUTE_FLOW_PIPE),
                SubModeItem("Valves", { Icon(painterResource(R.drawable.ic_valve), contentDescription = "Valves") }, ROUTE_FLOW_VALVES),
                SubModeItem("Pump Sizing", { Icon(painterResource(R.drawable.ic_water_pump), contentDescription = "Pump Sizing") }, ROUTE_FLOW_PUMP)
            )
            ROUTE_STEAM -> listOf(
                SubModeItem("Steam", { Icon(Icons.Default.DeviceThermostat, contentDescription = "Steam") }, ROUTE_STEAM_SUB),
                SubModeItem("Psychrometrics", { Icon(Icons.Default.Air, contentDescription = "Psychrometrics") }, ROUTE_PSYCHRO),
                SubModeItem("Fluid Est.", { Icon(Icons.Default.Science, contentDescription = "Fluid Property Estimation") }, ROUTE_FLUID_EST)
            )
            ROUTE_TOOL -> listOf(
                SubModeItem("Heat Exchanger", { Icon(painterResource(R.drawable.ic_heat_exchanger), contentDescription = "Heat Exchanger") }, ROUTE_HEX)
            )
            else -> emptyList()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                ) {
                    Text(
                        text = "ChemEng",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp)
                    )
                    Spacer(Modifier.height(16.dp))

                    // Converter
                    NavigationDrawerItem(
                        label = { Text("Converter") },
                        selected = currentTab == ROUTE_CONVERTER,
                        onClick = {
                            scope.launch { drawerState.close() }
                            navController.navigateWithState(ROUTE_CONVERTER, currentRoute)
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    // Flow
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                flowExpanded = !flowExpanded
                                if (flowExpanded) { thermoExpanded = false; toolExpanded = false }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Flow",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (currentTab == ROUTE_FLOW) FontWeight.Bold else FontWeight.Normal,
                            color = if (currentTab == ROUTE_FLOW) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f).padding(start = 16.dp)
                        )
                        Icon(
                            imageVector = if (flowExpanded) Icons.Default.KeyboardArrowDown
                                          else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = if (flowExpanded) "Collapse Flow section" else "Expand Flow section",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(
                        visible = flowExpanded,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        Column {
                            listOf(
                                Pair("Pipe Flow", ROUTE_FLOW_PIPE),
                                Pair("Valves", ROUTE_FLOW_VALVES),
                                Pair("Pump Sizing", ROUTE_FLOW_PUMP)
                            ).forEach { (label, route) ->
                                val mode = when (route) {
                                    ROUTE_FLOW_PIPE -> FlowSubMode.PIPE
                                    ROUTE_FLOW_PUMP -> FlowSubMode.PUMP
                                    ROUTE_FLOW_VALVES -> FlowSubMode.VALVES
                                    else -> null
                                }
                                val subSelected = currentTab == ROUTE_FLOW && mode != null && flowSubMode == mode
                                NavigationDrawerItem(
                                    label = { Text(label) },
                                    selected = subSelected,
                                    onClick = {
                                        mode?.let { flowSubMode = it }
                                        scope.launch { drawerState.close() }
                                        if (currentTab != ROUTE_FLOW) {
                                            navController.navigateWithState(route, currentRoute)
                                        }
                                    },
                                    modifier = Modifier.padding(start = 40.dp, end = 12.dp)
                                )
                            }
                        }
                    }

                    // Thermo
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                thermoExpanded = !thermoExpanded
                                if (thermoExpanded) { flowExpanded = false; toolExpanded = false }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Thermo",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (currentTab == ROUTE_STEAM) FontWeight.Bold else FontWeight.Normal,
                            color = if (currentTab == ROUTE_STEAM) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f).padding(start = 16.dp)
                        )
                        Icon(
                            imageVector = if (thermoExpanded) Icons.Default.KeyboardArrowDown
                                          else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = if (thermoExpanded) "Collapse Thermo section" else "Expand Thermo section",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(
                        visible = thermoExpanded,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        Column {
                            listOf(
                                Pair("Steam", ROUTE_STEAM_SUB),
                                Pair("Psychrometrics", ROUTE_PSYCHRO),
                                Pair("Fluid Prop. Est.", ROUTE_FLUID_EST)
                            ).forEach { (label, route) ->
                                val mode = when (route) {
                                    ROUTE_STEAM_SUB -> ThermoMode.STEAM
                                    ROUTE_PSYCHRO -> ThermoMode.PSYCHRO
                                    ROUTE_FLUID_EST -> ThermoMode.FLUID_EST
                                    else -> null
                                }
                                val subSelected = currentTab == ROUTE_STEAM && mode != null && thermoMode == mode
                                NavigationDrawerItem(
                                    label = { Text(label) },
                                    selected = subSelected,
                                    onClick = {
                                        mode?.let { thermoMode = it }
                                        scope.launch { drawerState.close() }
                                        if (currentTab != ROUTE_STEAM) {
                                            navController.navigateWithState(route, currentRoute)
                                        }
                                    },
                                    modifier = Modifier.padding(start = 40.dp, end = 12.dp)
                                )
                            }
                        }
                    }
                    // Tool
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                toolExpanded = !toolExpanded
                                if (toolExpanded) { flowExpanded = false; thermoExpanded = false }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Tool",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (currentTab == ROUTE_TOOL) FontWeight.Bold else FontWeight.Normal,
                            color = if (currentTab == ROUTE_TOOL) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f).padding(start = 16.dp)
                        )
                        Icon(
                            imageVector = if (toolExpanded) Icons.Default.KeyboardArrowDown
                                          else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = if (toolExpanded) "Collapse Tool section" else "Expand Tool section",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(
                        visible = toolExpanded,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        Column {
                            listOf(
                                Pair("Heat Exchanger", ROUTE_HEX)
                            ).forEach { (label, route) ->
                                val mode = when (route) {
                                    ROUTE_HEX -> ToolSubMode.HEAT_EXCHANGER
                                    else -> null
                                }
                                val subSelected = currentTab == ROUTE_TOOL && mode != null && toolSubMode == mode
                                NavigationDrawerItem(
                                    label = { Text(label) },
                                    selected = subSelected,
                                    onClick = {
                                        mode?.let { toolSubMode = it }
                                        scope.launch { drawerState.close() }
                                        if (currentTab != ROUTE_TOOL) {
                                            navController.navigateWithState(route, currentRoute)
                                        }
                                    },
                                    modifier = Modifier.padding(start = 40.dp, end = 12.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 28.dp, vertical = 12.dp))
                    NavigationDrawerItem(
                        label = { Text("Settings") },
                        selected = false,
                        onClick = {
                            showSettings = true
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                if (subModeItems.isNotEmpty()) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        subModeItems.forEach { item ->
                            val selected = when (currentTab) {
                                ROUTE_FLOW -> when (item.route) {
                                    ROUTE_FLOW_PIPE -> flowSubMode == FlowSubMode.PIPE
                                    ROUTE_FLOW_PUMP -> flowSubMode == FlowSubMode.PUMP
                                    ROUTE_FLOW_VALVES -> flowSubMode == FlowSubMode.VALVES
                                    else -> false
                                }
                                ROUTE_STEAM -> when (item.route) {
                                    ROUTE_STEAM_SUB -> thermoMode == ThermoMode.STEAM
                                    ROUTE_PSYCHRO -> thermoMode == ThermoMode.PSYCHRO
                                    ROUTE_FLUID_EST -> thermoMode == ThermoMode.FLUID_EST
                                    else -> false
                                }
                                ROUTE_TOOL -> when (item.route) {
                                    ROUTE_HEX -> toolSubMode == ToolSubMode.HEAT_EXCHANGER
                                    else -> false
                                }
                                else -> false
                            }
                            NavigationItem(
                                label = item.label,
                                icon = item.icon,
                                route = item.route,
                                selected = selected,
                                    onClick = { route ->
                                        when (currentTab) {
                                            ROUTE_FLOW -> when (route) {
                                                ROUTE_FLOW_PIPE -> flowSubMode = FlowSubMode.PIPE
                                                ROUTE_FLOW_PUMP -> flowSubMode = FlowSubMode.PUMP
                                                ROUTE_FLOW_VALVES -> flowSubMode = FlowSubMode.VALVES
                                                else -> {}
                                            }
                                            ROUTE_STEAM -> when (route) {
                                                ROUTE_STEAM_SUB -> thermoMode = ThermoMode.STEAM
                                                ROUTE_PSYCHRO -> thermoMode = ThermoMode.PSYCHRO
                                                ROUTE_FLUID_EST -> thermoMode = ThermoMode.FLUID_EST
                                                else -> {}
                                            }
                                            ROUTE_TOOL -> when (route) {
                                                ROUTE_HEX -> toolSubMode = ToolSubMode.HEAT_EXCHANGER
                                                else -> {}
                                            }
                                        }
                                    }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            CompositionLocalProvider(
                LocalFlowSubMode provides flowSubMode,
                LocalThermoMode provides thermoMode,
                LocalToolSubMode provides toolSubMode
            ) {
                AppNavHost(
                    navController = navController,
                    onDrawerOpen = onDrawerOpen,
                    modifier = Modifier.padding(
                        top = innerPadding.calculateTopPadding(),
                        bottom = innerPadding.calculateBottomPadding()
                    )
                )
            }
        }

        if (showSettings) {
            SettingsDialog(
                useScientificNotation = sciNotation,
                decimalPlaces = decPlaces,
                onUseScientificNotationChange = { scope.launch { prefs.setUseScientificNotation(it) } },
                onDecimalPlacesChange = { scope.launch { prefs.setDecimalPlaces(it) } },
                onDismiss = { showSettings = false }
            )
        }
    }
}

private fun NavController.navigateWithState(route: String, currentRoute: String?) {
    val sameTab = when {
        currentRoute?.startsWith("flow") == true && route.startsWith("flow") -> true
        currentRoute?.startsWith("steam") == true && route.startsWith("steam") -> true
        currentRoute?.startsWith("tool") == true && route.startsWith("tool") -> true
        else -> false
    }
    navigate(route) {
        if (!sameTab) {
            popUpTo(graph.findStartDestination().id) {
                saveState = true
            }
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun RowScope.NavigationItem(
    label: String,
    icon: @Composable () -> Unit,
    route: String,
    selected: Boolean,
    onClick: (String) -> Unit
) {
    NavigationBarItem(
        selected = selected,
        onClick = { onClick(route) },
        icon = icon,
        label = { Text(label) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = MaterialTheme.colorScheme.primary,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            indicatorColor = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primaryContainer else Color(0xFFB3D4FC)
        )
    )
}
