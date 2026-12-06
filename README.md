# ChemEng

Android calculator for chemical engineering: unit conversion, pipe and valve hydraulics, IAPWS‑IF97 steam, ASHRAE psychrometrics, fluid property estimation, pumps/compressors, and LMTD heat exchanger sizing.

Offline, SI/Imperial, Material 3 (Jetpack Compose).

## Features

**Converter** — 26 quantity categories, including historical units from Perry’s Handbook.

**Flow**
- Pipe: liquid, gas, and two-phase (Lockhart–Martinelli), Colebrook friction factor, Mach/choke checks
- Valves: K-method ΔP, Crane TP‑410 liquid Cv, fittings
- Pump / compressor: Antoine vapor-pressure fill, gas γ/Z presets

**Thermo**
- Steam: IAPWS‑IF97 Regions 1, 2, 4 and B23; saturated / compressed-liquid / superheated / supercritical
- Psychrometrics: ASHRAE 2013, RH or wet-bulb input, psychrometric chart
- Fluid estimation: 20 fluids, custom fluids, Poling-style methods (viscosity, conductivity, vapor pressure, surface tension)

**Tool**
- Heat exchanger: temperature-based LMTD, counterflow / parallel / multipass F, Coulson & Richardson U presets

## Requirements

- Android 8.0+ (API 26)
- JDK 17
- Android Studio (Ladybug or newer recommended)

## Build

Open the project in Android Studio, or from the repo root:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

On Windows: `gradlew.bat` instead of `./gradlew`.

APK: `app/build/outputs/apk/debug/`.

## Stack

Kotlin, Jetpack Compose (Material 3), Navigation Compose, DataStore, kotlinx.serialization.

Steam properties follow IAPWS‑IF97. Psychrometrics follow ASHRAE 2013. Valve Cv follows Crane TP‑410 (liquid only).
