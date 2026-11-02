package com.chemeng.app.data.flow

data class ValvePreset(
    val name: String,
    val baseK: Double,
    val typicalCv: Double? = null
)

object ValvePresets {
    val valves = listOf(
        ValvePreset("Gate Valve (full open)", 0.15, 350.0),
        ValvePreset("Gate Valve (\u00be open)", 1.0, 135.0),
        ValvePreset("Gate Valve (\u00bd open)", 5.0, 60.0),
        ValvePreset("Globe Valve (full open)", 10.0, 45.0),
        ValvePreset("Globe Valve (\u00bd open)", 20.0, 30.0),
        ValvePreset("Angle Valve (full open)", 5.0, 60.0),
        ValvePreset("Ball Valve (full open)", 0.05, 600.0),
        ValvePreset("Butterfly Valve (full open)", 0.3, 250.0),
        ValvePreset("Butterfly Valve (60\u00b0 open)", 3.0, 80.0),
        ValvePreset("Plug Valve (full open)", 0.3, 250.0),
        ValvePreset("Diaphragm Valve (full open)", 2.0, 100.0),
        ValvePreset("Swing Check Valve", 2.0, 100.0),
        ValvePreset("Tilted Disc Check Valve", 0.6, 180.0),
        ValvePreset("Wafer Check Valve", 1.0, 140.0),
        ValvePreset("Foot Valve (poppet)", 3.0, 80.0),
        ValvePreset("Foot Valve (hinged)", 2.0, 100.0),
        ValvePreset("Y-Strainer (full)", 2.0, 100.0)
    )
}
