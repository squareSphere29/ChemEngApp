# Investigation: Tab Switching Stutter in ChemEng App

## Overview
This document investigates the stuttering and jank observed when switching between tabs in the ChemEng application.
The analysis traces the root cause across navigation architecture, Jetpack Compose recomposition lifecycles, and layout measurement passes.

## Primary Sources Analyzed
- `app/src/main/java/com/chemeng/app/MainActivity.kt`
- `app/src/main/java/com/chemeng/app/navigation/AppNavHost.kt`
- `app/src/main/java/com/chemeng/app/navigation/Screen.kt`
- `app/src/main/java/com/chemeng/app/ui/flow/FlowScreen.kt`
- `app/src/main/java/com/chemeng/app/ui/thermo/ThermoScreen.kt`
- `app/src/main/java/com/chemeng/app/ui/tool/ToolScreen.kt`
- `app/src/main/java/com/chemeng/app/ui/converter/ConverterScreen.kt`
- `androidx.navigation.compose.NavHost` (v2.8.5) specification

---

## Root Causes

### 1. Invalidation of Navigation Graph on Sub-Mode Changes
In `AppNavHost.kt`, `NavHost` is called with trailing lambda builder syntax:

```kotlin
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
        ...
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
```

In `androidx.navigation.compose:navigation-compose`, `NavHost` internally creates the navigation graph via:
```kotlin
remember(route, startDestination, builder) {
    navController.createGraph(startDestination, route, builder)
}
```

Because `flowSubMode` and `thermoMode` are captured within the `builder` lambda, changing a sub-mode tab in `MainActivity.kt` creates a new `builder` lambda instance on recomposition.
`remember` detects that `builder !== oldBuilder`, causing `navController.createGraph(...)` to re-execute.
Replacing `navController.graph` causes Navigation Compose to rebuild its back stack and destroy all active destination nodes.
The active screen is torn down and remounted rather than merely updating its inner parameters.

### 2. Sudden BottomBar Inset Resizing
In `MainActivity.kt`, `subModeItems` is empty for `ROUTE_CONVERTER` and non-empty for `ROUTE_FLOW`, `ROUTE_STEAM`, and `ROUTE_TOOL`.
The bottom bar is conditionally rendered:
```kotlin
Scaffold(
    bottomBar = {
        if (subModeItems.isNotEmpty()) {
            NavigationBar(...) { ... }
        }
    }
) { innerPadding ->
    AppNavHost(
        modifier = Modifier.padding(
            top = innerPadding.calculateTopPadding(),
            bottom = innerPadding.calculateBottomPadding()
        )
    )
}
```
When moving to or from `ROUTE_CONVERTER`:
- `innerPadding.calculateBottomPadding()` jumps abruptly between `0.dp` and `80.dp`.
- `AppNavHost` resizes without animation, forcing full re-measurement and relayout passes of the entire composable hierarchy.

### 3. Allocation and Instantiation in NavigationBar Items
In `MainActivity.kt`, `subModeItems` is instantiated anew on every recomposition pass:
```kotlin
val subModeItems = when (currentTab) {
    ROUTE_FLOW -> listOf(
        SubModeItem("Pipe Flow", { Icon(painterResource(R.drawable.ic_pipe), contentDescription = "Pipe Flow") }, ROUTE_FLOW_PIPE),
        SubModeItem("Valves", { Icon(painterResource(R.drawable.ic_valve), contentDescription = "Valves") }, ROUTE_FLOW_VALVES),
        SubModeItem("Pump Sizing", { Icon(painterResource(R.drawable.ic_water_pump), contentDescription = "Pump Sizing") }, ROUTE_FLOW_PUMP)
    )
    ...
```
Each `SubModeItem` contains an icon composable lambda.
Because new lambdas are created on every pass, Compose cannot skip recomposition of the `NavigationBarItem`s.
The items recompose continuously during tab clicks, fighting with the selection indicator animation.

### 4. Concurrent Drawer Slide Animation and Destination Mount
In `MainActivity.kt`, selecting a section in the drawer triggers navigation and closes the drawer concurrently:
```kotlin
onClick = {
    mode?.let { flowSubMode = it }
    if (currentTab != ROUTE_FLOW) {
        navController.navigateWithState(route, currentRoute)
    }
    scope.launch { drawerState.close() }
}
```
The newly targeted screen mounts dozens of complex composable components on the UI thread while `ModalNavigationDrawer` runs its closing offset animation.
This concurrency drops animation frames during the drawer slide.

### 5. Double Scaffold Subcomposition
`MainActivity` wraps the screen hierarchy in a root `Scaffold`.
Each destination screen (`FlowScreen`, `ThermoScreen`, `ToolScreen`, `ConverterScreen`) also contains an internal `Scaffold`.
`Scaffold` uses `SubcomposeLayout`, which defers content measurement until after bar measurements.
Nesting `SubcomposeLayout` inside another `SubcomposeLayout` doubles the layout passes required for every frame.

### 6. Immediate State Mutation on Valve Tab Mount
In `FlowScreen.kt`:
```kotlin
@Composable
private fun ValveScreenContent(viewModel: FlowViewModel, padding: PaddingValues) {
    val vs by viewModel.valveState.collectAsState()
    LaunchedEffect(Unit) { viewModel.carryOverFromPipeFlow() }
```
When switching to the "Valves" tab, `ValveScreenContent` renders with the current state.
Immediately after the initial frame, `LaunchedEffect(Unit)` fires `carryOverFromPipeFlow()`, mutating `_valveState.value` and triggering an immediate secondary recomposition.

---

## Recommended Architecture Fixes

1. **Decouple Sub-Modes from NavHost Builder:**
   Pass state down via a composition local, shared ViewModel, or rememberable state holder without capturing changing parameters in the `NavGraphBuilder` closure.
2. **Smooth BottomBar Appearance:**
   Maintain a consistent scaffold structure or animate bottom bar transitions with `AnimatedVisibility` rather than abruptly popping in.
3. **Remember Static NavigationBar Items:**
   Extract `subModeItems` or wrap them in `remember(currentTab)` with stable icon composables.
4. **Coordinate Drawer Navigation with Drawer Animation:**
   Close the drawer before navigating or execute navigation after the drawer completes its close motion.
5. **Flatten Scaffold Hierarchy:**
   Use a single unified top app bar / header pattern in `MainActivity` or hoist the bars to avoid nested `SubcomposeLayout`.
6. **Eliminate Mount-time State Overwrites:**
   Run `carryOverFromPipeFlow()` on user action or update state only when inputs actually change, preventing secondary recomposition cycles.
