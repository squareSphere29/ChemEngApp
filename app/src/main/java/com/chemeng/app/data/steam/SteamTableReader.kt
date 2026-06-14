package com.chemeng.app.data.steam

import android.content.Context

class SteamTableReader(private val context: Context) {

    private var _pointsByTemp: List<SaturatedPoint>? = null
    private var _pointsByPress: List<SaturatedPoint>? = null
    val points: List<SaturatedPoint>
        get() {
            if (_pointsByTemp == null) load()
            return _pointsByTemp!!
        }
    val pointsByPressure: List<SaturatedPoint>
        get() {
            if (_pointsByPress == null) load()
            return _pointsByPress!!
        }

    private fun load() {
        val raw = try {
            context.assets.open("steam_saturated.csv")
                .bufferedReader()
                .useLines { lines ->
                    lines
                        .drop(1)
                        .mapNotNull { SaturatedPoint.fromCsvLine(it) }
                        .toList()
                }
        } catch (_: Exception) {
            emptyList()
        }
        _pointsByTemp = raw.sortedBy { it.temperatureC }
        _pointsByPress = raw.sortedBy { it.pressureBar }
    }
}
