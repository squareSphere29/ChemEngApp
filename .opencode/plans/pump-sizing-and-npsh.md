# Pump Sizing & NPSH — Implementation Plan

## Context
- Session date: 2026-06-13
- Current state: App uses NavHost with `EnterTransition.None` / `ExitTransition.None` for instant tab switching (no animations)
- Eager CSV load in SteamViewModel (tableReader.points in init)
- Crossfade/when-block approaches experimented with but reverted due to crashes (root cause unknown — possibly ViewModel scope or sealed class handling)

## Approach
Add pump sizing as a **sub-mode within the Flow tab** using a segmented button (like Steam's Saturated/Superheated toggle):

```
Flow Screen Header
[Pipe Flow | Pump Sizing]
```

No new top-level tab. Nav bar stays at 3 items.

## Files to Change

### 1. `data/fluid/FluidDefaults.kt` — Add vapor pressure to presets

Extend `FluidPreset` data class:

```kotlin
data class FluidPreset(
    val name: String,
    val density: Double,
    val viscosity: Double,
    val temperatureC: Double,
    val vaporPressureBar: Double = 0.0  // NEW
)
```

Updated presets (from Antoine equation for water):

| Preset | Density | Viscosity | Temp °C | Vapor Pressure (bar) |
|---|---|---|---|---|
| Water (20 °C) | 998 | 1.002e-3 | 20 | 0.023 |
| Water (60 °C) | 983 | 0.467e-3 | 60 | 0.199 |
| Air (20 °C) | 1.204 | 1.825e-5 | 20 | 0.0 |
| Air (100 °C) | 0.946 | 2.180e-5 | 100 | 0.0 |
| SAE 30 Oil (20 °C) | 875 | 0.29 | 20 | 0.0 |
| Ethanol (20 °C) | 789 | 1.2e-3 | 20 | 0.058 |
| Custom | 0.0 | 0.0 | 20 | 0.0 |

### 2. `ui/flow/FlowViewModel.kt` — Add pump mode + state + calculations

**New enum:**
```kotlin
enum class FlowMode { PIPE_FLOW, PUMP_SIZING }
```

**New `PumpUiState` data class:**
```kotlin
data class PumpUiState(
    // Suction side
    suctionElevation: String = "",
    suctionPressure: String = "",          // bar abs
    suctionPipeLength: String = "",
    suctionPipeDiameter: String = "",
    suctionDiameterUnit: ConversionUnit = FlowUnits.diameterUnits.first(),
    suctionFittings: List<FittingEntry> = emptyList(),

    // Discharge side
    dischargeElevation: String = "",
    dischargePressure: String = "",         // bar abs
    dischargePipeLength: String = "",
    dischargePipeDiameter: String = "",
    dischargeDiameterUnit: ConversionUnit = FlowUnits.diameterUnits.first(),

    // Flow rate (independent from Pipe Flow)
    flowValue: String = "",
    flowUnit: ConversionUnit = FlowUnits.volumetricUnits.first(),

    // Fluid vapor pressure (auto-filled from preset, editable)
    vaporPressure: String = "",

    // Pump parameters
    npshRequired: String = "",
    pumpEfficiency: String = "75",          // percent, default

    // Results
    frictionHeadSuction: String = "",
    frictionHeadDischarge: String = "",
    totalDynamicHead: String = "",
    npshAvailable: String = "",
    npshMargin: String = "",
    brakePower: String = "",
    cavitationOk: Boolean? = null
)
```

**Add to `FlowUiState`:**
```kotlin
data class FlowUiState(
    ...
    val flowMode: FlowMode = FlowMode.PIPE_FLOW,
    val pump: PumpUiState = PumpUiState()
)
```

**New methods on FlowViewModel:**
- `fun setFlowMode(mode: FlowMode)` — switches mode, preserves state
- `calcPump()` — main pump calculation:
  1. Convert all inputs to SI
  2. Compute suction/discharge velocities: `v = Q / A` (with pipe diameter)
  3. Compute Re for each side using fluid density/viscosity
  4. Compute friction factor for each side using `calcFrictionFactor()`
  5. Compute friction head: `hf = f·(L/D)·v²/(2g)` + `hm = ΣK·v²/(2g)` (suction only)
  6. TDH = `(P_d - P_s)/(ρ·g) + (z_d - z_s) + hf_suction + hf_discharge`
  7. NPSHa = `P_s/(ρ·g) + z_s - P_vp/(ρ·g) - hf_suction`
  8. NPSH margin = `NPSHa - NPSHr`
  9. BHP = `(Q · TDH · ρ · g) / (η · 1000)` [kW]
  10. Cavitation = `NPSHa > NPSHr + 0.5`
- Getter/setter for pump fields

### 3. `ui/flow/FlowScreen.kt` — Add mode selector

- Add segmented button below header: `[Pipe Flow | Pump Sizing]`
- When `PIPE_FLOW`: render existing content
- When `PUMP_SIZING`: render `PumpContent`

### 4. `ui/flow/PumpScreen.kt` — NEW file, pump UI

Composables:
- `PumpContent` — scrollable column of all inputs + results
  - `FluidPresetSelector` (reused from pipe flow)
  - Vapor pressure input (NumberField, auto-filled from preset, editable)
  - Flow rate: NumberField + UnitDropdown (volumetric units)
  - "Suction Side" section:
    - Elevation (m) — positive = pump above liquid, negative = flooded suction
    - Pressure (bar abs) — default 1.013 (atmospheric)
    - Pipe Length (m)
    - Pipe Diameter + UnitDropdown
    - FittingSelector (reused)
  - "Discharge Side" section:
    - Elevation (m)
    - Pressure (bar abs)
    - Pipe Length (m)
    - Pipe Diameter + UnitDropdown
  - NPSH Required (m) + Efficiency (%) in a Row
  - Results: 2×2 grid of FlowResultCard-style cards:
    - Total Dynamic Head (m)
    - NPSH Available (m)
    - NPSH Margin (m) — colorized: green if OK, red if insufficient
    - Brake Power (kW)
  - Cavitation status card (green check or red warning)

## Calculations Detail (all in SI)

```
Given:
  Q     = flow rate (m³/s)           — from user
  ρ     = density (kg/m³)             — from preset
  μ     = dynamic viscosity (Pa·s)    — from preset
  P_vp  = vapor pressure (Pa)         — from preset or user
  g     = 9.81 m/s²

Suction side:
  A_s     = π · D_s² / 4              — cross-sectional area
  v_s     = Q / A_s
  Re_s    = ρ · v_s · D_s / μ
  f_s     = calcFrictionFactor(Re_s, roughness, D_s)
  hf_s    = f_s · (L_s / D_s) · v_s² / (2·g) + ΣK_suction · v_s² / (2·g)

Discharge side:
  A_d     = π · D_d² / 4
  v_d     = Q / A_d
  Re_d    = ρ · v_d · D_d / μ
  f_d     = calcFrictionFactor(Re_d, roughness, D_d)
  hf_d    = f_d · (L_d / D_d) · v_d² / (2·g)

Total Dynamic Head:
  TDH = (P_d - P_s) / (ρ·g) + (z_d - z_s) + hf_s + hf_d
  where P_d, P_s are in Pa, z in m

NPSH Available:
  NPSHa = P_s / (ρ·g) + z_s - P_vp / (ρ·g) - hf_s

  If NPSHa is negative or very small, cavitation risk.

NPSH Required (NPSHr):
  User input from pump curve (m)

Cavitation check:
  NPSHa > NPSHr + 0.5 m → OK
  else → WARNING

Brake Power:
  BHP = Q · TDH · ρ · g / (η · 1000)  [kW]
  where η = efficiency / 100
```

## User Decisions (confirmed)
- Independent pump sizing inputs (not shared with Pipe Flow)
- Vapor pressure added to FluidPreset with Antoine defaults
- Pump efficiency default 75%, editable
- Dual SI/imperial output for results (matching existing pattern)
- No separate top-level tab — lives inside Flow as sub-mode

## Reusability
- `FluidPresetSelector` — reused for fluid selection
- `FittingSelector` — reused for suction side fittings
- `FlowResultCard` — reused for results
- `calcFrictionFactor()` — reused for friction calculations
- `formatSci()` — reused for result formatting
- `getDensity()`, `getViscosity()` — reused from pipe flow

## Testing
- NPSHa > NPSHr with margin — expect green
- NPSHa < NPSHr — expect red warning
- Water at 20°C with flooded suction (z_s negative) — should show sufficient NPSHa
- Water at 60°C (higher vapor pressure) — reduced NPSHa
