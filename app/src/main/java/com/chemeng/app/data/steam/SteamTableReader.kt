package com.chemeng.app.data.steam

import android.content.Context

class SteamTableReader(private val context: Context) {

    private var _points: List<SaturatedPoint>? = null
    val points: List<SaturatedPoint>
        get() {
            if (_points == null) load()
            return _points!!
        }

    private fun load() {
        _points = try {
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
    }
}
