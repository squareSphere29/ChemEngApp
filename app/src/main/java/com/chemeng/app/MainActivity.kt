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

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.chemeng.app.navigation.AppNavHost
import com.chemeng.app.navigation.ROUTE_FLOW_PIPE
import com.chemeng.app.navigation.ROUTE_FLOW_PUMP
import com.chemeng.app.navigation.ROUTE_FLOW_VALVES
import com.chemeng.app.navigation.ROUTE_PSYCHRO
import com.chemeng.app.navigation.Screen
import com.chemeng.app.navigation.SubModeItem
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
    val context = LocalContext.current
    val prefs = remember { UserPreferences(context) }
    val sciNotation by prefs.useScientificNotation.collectAsState(initial = false)
    val decPlaces by prefs.decimalPlaces.collectAsState(initial = 4)
    var showSettings by remember { mutableStateOf(false) }
    var flowExpanded by remember { mutableStateOf(false) }
    var thermoExpanded by remember { mutableStateOf(false) }

    val isFlowRoute = currentRoute?.startsWith("flow") == true
    val isThermoRoute = currentRoute?.startsWith("steam") == true

    val currentScreen = Screen.tabs.find { screen ->
        currentDestination?.hierarchy?.any { it.route?.startsWith(screen.route) == true } == true
    }

    val subModeItems = when {
        currentRoute?.startsWith("flow") == true -> listOf(
            SubModeItem("Pipe Flow", { Icon(painterResource(R.drawable.ic_pipe), contentDescription = "Pipe Flow") }, ROUTE_FLOW_PIPE),
            SubModeItem("Pump Sizing", { Icon(painterResource(R.drawable.ic_water_pump), contentDescription = "Pump Sizing") }, ROUTE_FLOW_PUMP),
            SubModeItem("Valves", { Icon(painterResource(R.drawable.ic_valve), contentDescription = "Valves") }, ROUTE_FLOW_VALVES)
        )
        currentRoute?.startsWith("steam") == true -> listOf(
            SubModeItem("Steam", { Icon(Icons.Default.DeviceThermostat, contentDescription = "Steam") }, Screen.Thermo.route),
            SubModeItem("Psychrometrics", { Icon(Icons.Default.Air, contentDescription = "Psychrometrics") }, ROUTE_PSYCHRO)
        )
        else -> emptyList()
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
                        label = { Text(Screen.Converter.label) },
                        selected = currentScreen == Screen.Converter,
                        onClick = {
                            navController.navigate(Screen.Converter.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    // Flow
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                flowExpanded = !flowExpanded
                                if (flowExpanded) thermoExpanded = false
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            Screen.Flow.label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isFlowRoute) FontWeight.Bold else FontWeight.Normal,
                            color = if (isFlowRoute) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f).padding(start = 16.dp)
                        )
                        Icon(
                            imageVector = if (flowExpanded) Icons.Default.KeyboardArrowDown
                                          else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = if (flowExpanded) "Collapse" else "Expand",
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
                                Pair("Pump Sizing", ROUTE_FLOW_PUMP),
                                Pair("Valves", ROUTE_FLOW_VALVES)
                            ).forEach { (label, route) ->
                                val subSelected = currentRoute == route
                                NavigationDrawerItem(
                                    label = { Text(label) },
                                    selected = subSelected,
                                    onClick = {
                                        navController.navigate(route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                        scope.launch { drawerState.close() }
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
                                if (thermoExpanded) flowExpanded = false
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            Screen.Thermo.label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isThermoRoute) FontWeight.Bold else FontWeight.Normal,
                            color = if (isThermoRoute) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f).padding(start = 16.dp)
                        )
                        Icon(
                            imageVector = if (thermoExpanded) Icons.Default.KeyboardArrowDown
                                          else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = if (thermoExpanded) "Collapse" else "Expand",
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
                                Pair("Steam", Screen.Thermo.route),
                                Pair("Psychrometrics", ROUTE_PSYCHRO)
                            ).forEach { (label, route) ->
                                val subSelected = currentRoute == route
                                NavigationDrawerItem(
                                    label = { Text(label) },
                                    selected = subSelected,
                                    onClick = {
                                        navController.navigate(route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                        scope.launch { drawerState.close() }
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
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = item.icon,
                                label = { Text(item.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primaryContainer else Color(0xFFB3D4FC)
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            AppNavHost(
                navController = navController,
                onDrawerOpen = { scope.launch { drawerState.open() } },
                modifier = Modifier.padding(
                    top = innerPadding.calculateTopPadding(),
                    bottom = innerPadding.calculateBottomPadding()
                )
            )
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
