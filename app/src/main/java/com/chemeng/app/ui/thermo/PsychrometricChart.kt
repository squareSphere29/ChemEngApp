package com.chemeng.app.ui.thermo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chemeng.app.data.thermo.PsychroResult
import com.chemeng.app.data.thermo.Psychrometrics
import kotlin.math.roundToInt

@Composable
fun PsychrometricChart(
    result: PsychroResult,
    pAtmPa: Double,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val isDark = isSystemInDarkTheme()

    val bgColor = if (isDark) Color(0xFF2C2C2C) else Color(0xFFF8F8F8)
    val gridColor = if (isDark) Color(0xFF444444) else Color(0xFFDDDDDD)
    val textColor = if (isDark) Color(0xFFCCCCCC) else Color(0xFF666666)
    val axisLineColor = if (isDark) Color(0xFF888888) else Color(0xFF444444)
    val satColor = Color(0xFF2196F3)
    val rhColor = if (isDark) Color(0xFF4A7FB5) else Color(0xFF90CAF9)
    val userColor = Color(0xFFD32F2F)
    val dewColor = Color(0xFFE65100)

    val tMin = 0.0
    val tMax = 50.0

    val wMax = remember(result, pAtmPa) {
        val wSat = Psychrometrics.humidityRatioAtRH(tMax, 100.0, pAtmPa)
        if (wSat.isNaN() || wSat <= 0) 0.030 else (wSat * 1.08)
    }

    val satCurve = remember(pAtmPa) {
        generateCurve(100.0, pAtmPa, tMin.coerceAtLeast(0.01), tMax, 0.5)
    }

    val rhCurves = remember(pAtmPa) {
        listOf(20.0, 40.0, 60.0, 80.0).map { rh ->
            rh to generateCurve(rh, pAtmPa, tMin.coerceAtLeast(0.01), tMax, 1.0)
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(320.dp)
    ) {
        val chartLeft = 56.dp.toPx()
        val chartTop = 20.dp.toPx()
        val chartRight = size.width - 12.dp.toPx()
        val chartBottom = size.height - 44.dp.toPx()
        val cw = chartRight - chartLeft
        val ch = chartBottom - chartTop

        if (cw <= 0 || ch <= 0) return@Canvas

        val effWmax = if (wMax.isFinite() && wMax > 0) wMax else 0.030

        fun xPos(t: Double) = (chartLeft + ((t - tMin) / (tMax - tMin) * cw)).toFloat()
        fun yPos(w: Double) = (chartBottom - ((w / effWmax) * ch)).toFloat()

        // Chart background
        drawRect(
            color = bgColor,
            topLeft = Offset(chartLeft, chartTop),
            size = androidx.compose.ui.geometry.Size(cw, ch)
        )

        // Axis border
        drawRect(
            color = axisLineColor,
            topLeft = Offset(chartLeft, chartTop),
            size = androidx.compose.ui.geometry.Size(cw, ch),
            style = Stroke(width = 1.5f)
        )

        // Grid
        val gridDash = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
        val ySteps = 5
        for (i in 0..ySteps) {
            val w = effWmax * i / ySteps
            val y = yPos(w)
            drawLine(gridColor, Offset(chartLeft, y), Offset(chartRight, y), strokeWidth = 1f, pathEffect = gridDash)
        }
        val xSteps = 10
        for (i in 0..xSteps) {
            val t = tMin + (tMax - tMin) * i / xSteps
            val x = xPos(t)
            drawLine(gridColor, Offset(x, chartTop), Offset(x, chartBottom), strokeWidth = 1f, pathEffect = gridDash)
        }

        val axisPaint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = textColor.toArgb()
            textSize = with(density) { 10.sp.toPx() }
            textAlign = android.graphics.Paint.Align.CENTER
        }

        // X-axis labels
        for (i in 0..xSteps) {
            val t = (tMin + (tMax - tMin) * i / xSteps).roundToInt()
            drawContext.canvas.nativeCanvas.drawText(
                "$t", xPos(t.toDouble()), chartBottom + 14.dp.toPx(), axisPaint
            )
        }

        // X-axis title
        axisPaint.textSize = with(density) { 12.sp.toPx() }
        drawContext.canvas.nativeCanvas.drawText(
            "Dry Bulb Temperature (\u00b0C)",
            chartLeft + cw / 2, size.height - 6.dp.toPx(), axisPaint
        )

        // Y-axis labels
        axisPaint.textSize = with(density) { 10.sp.toPx() }
        axisPaint.textAlign = android.graphics.Paint.Align.RIGHT
        for (i in 0..ySteps) {
            val w = effWmax * i / ySteps
            drawContext.canvas.nativeCanvas.drawText(
                "%.4f".format(w), chartLeft - 6.dp.toPx(), yPos(w) + 4.dp.toPx(), axisPaint
            )
        }

        // Y-axis title (rotated)
        axisPaint.textSize = with(density) { 12.sp.toPx() }
        axisPaint.textAlign = android.graphics.Paint.Align.CENTER
        drawContext.canvas.nativeCanvas.save()
        drawContext.canvas.nativeCanvas.rotate(-90f, chartLeft - 36.dp.toPx(), chartTop + ch / 2)
        drawContext.canvas.nativeCanvas.drawText(
            "W (kg/kg)", chartLeft - 36.dp.toPx(), chartTop + ch / 2, axisPaint
        )
        drawContext.canvas.nativeCanvas.restore()

        // Saturation curve
        if (satCurve.isNotEmpty()) {
            val satPath = Path()
            var started = false
            for ((t, w) in satCurve) {
                if (!w.isFinite() || w <= 0) { started = false; continue }
                val x = xPos(t)
                val y = yPos(w)
                if (!started) { satPath.moveTo(x, y); started = true }
                else satPath.lineTo(x, y)
            }
            drawPath(satPath, color = satColor, style = Stroke(width = 3f))
        }

        // RH curves
        val rhDash = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
        for ((rh, points) in rhCurves) {
            if (points.isEmpty()) continue
            val path = Path()
            var started = false
            for ((t, w) in points) {
                if (!w.isFinite() || w <= 0) { started = false; continue }
                val x = xPos(t)
                val y = yPos(w)
                if (!started) { path.moveTo(x, y); started = true }
                else path.lineTo(x, y)
            }
            drawPath(path, color = rhColor, style = Stroke(width = 1.5f, pathEffect = rhDash))
        }

        // RH labels
        axisPaint.textSize = with(density) { 9.sp.toPx() }
        axisPaint.textAlign = android.graphics.Paint.Align.LEFT
        axisPaint.color = rhColor.toArgb()
        for ((rh, points) in rhCurves) {
            val last = points.lastOrNull { it.second.isFinite() && it.second > 0 }
            if (last != null) {
                val label = "${rh.toInt()}%"
                drawContext.canvas.nativeCanvas.drawText(
                    label, xPos(last.first) + 4.dp.toPx(), yPos(last.second) + 3.dp.toPx(), axisPaint
                )
            }
        }

        // User condition point
        val dbt = result.dbt_C
        val wUser = result.w
        if (wUser.isFinite() && wUser > 0 && dbt.isFinite() && dbt >= tMin && dbt <= tMax && wUser <= effWmax) {
            val px = xPos(dbt)
            val py = yPos(wUser)

            // Dew point line
            val dpt = result.dpt_C
            if (dpt.isFinite() && dpt >= tMin && dpt < dbt) {
                val dptX = xPos(dpt)
                drawLine(
                    color = dewColor,
                    start = Offset(dptX, py),
                    end = Offset(px, py),
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 4f), 0f)
                )
                drawCircle(dewColor, radius = 5f, center = Offset(dptX, py))

                axisPaint.color = dewColor.toArgb()
                axisPaint.textSize = with(density) { 10.sp.toPx() }
                axisPaint.textAlign = android.graphics.Paint.Align.CENTER
                drawContext.canvas.nativeCanvas.drawText(
                    "DP: ${"%.1f".format(dpt)}\u00b0C",
                    dptX, py - 8.dp.toPx(), axisPaint
                )
            }

            // User point
            drawCircle(userColor, radius = 6f, center = Offset(px, py))

            axisPaint.color = userColor.toArgb()
            axisPaint.textSize = with(density) { 10.sp.toPx() }
            axisPaint.textAlign = android.graphics.Paint.Align.LEFT
            drawContext.canvas.nativeCanvas.drawText(
                "${"%.1f".format(dbt)}\u00b0C, ${"%.4f".format(wUser)}",
                px + 8.dp.toPx(), py - 8.dp.toPx(), axisPaint
            )
        }
    }
}

private fun generateCurve(
    rh: Double,
    pAtmPa: Double,
    tMin: Double,
    tMax: Double,
    step: Double
): List<Pair<Double, Double>> {
    val points = mutableListOf<Pair<Double, Double>>()
    var t = tMin
    while (t <= tMax) {
        val w = Psychrometrics.humidityRatioAtRH(t, rh, pAtmPa)
        if (w.isFinite() && w > 0) {
            points.add(t to w)
        }
        t += step
    }
    return points
}
