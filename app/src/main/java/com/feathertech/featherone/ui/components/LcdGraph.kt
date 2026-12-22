package com.feathertech.featherone.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import com.feathertech.featherone.ui.theme.FcPrimary

/**
 * Lightweight multi-series LCD-style line graph.
 * series: list of float lists (same length preferred). Max points capped by caller.
 */
@Composable
fun LcdGraph(
    series: List<List<Float>>,
    modifier: Modifier = Modifier,
    heightDp: Int = 120,
    yMin: Float? = null,
    yMax: Float? = null
) {
    val c = LocalFeatherColors.current
    val borderColor = c.border
    val lcdColor = c.lcd
    val gridColor = c.grid.copy(alpha = 0.35f)
    val seriesColors = listOf(FcPrimary, c.text, c.text2, c.warn)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .border(2.dp, borderColor, RectangleShape)
            .background(lcdColor)
    ) {
        val w = size.width
        val h = size.height
        // grid
        val gx = 8
        val gy = 4
        for (i in 0..gx) {
            val x = w * i / gx
            drawLine(gridColor, Offset(x, 0f), Offset(x, h), 1f)
        }
        for (i in 0..gy) {
            val y = h * i / gy
            drawLine(gridColor, Offset(0f, y), Offset(w, y), 1f)
        }

        if (series.isEmpty() || series.all { it.isEmpty() }) return@Canvas

        val all = series.flatten()
        if (all.isEmpty()) return@Canvas
        val minY = yMin ?: all.minOrNull() ?: 0f
        val maxY = yMax ?: all.maxOrNull() ?: 1f
        val range = (maxY - minY).takeIf { it > 1e-6f } ?: 1f

        series.forEachIndexed { si, points ->
            if (points.size < 2) return@forEachIndexed
            val path = Path()
            val n = points.size
            points.forEachIndexed { i, v ->
                val x = w * i / (n - 1).coerceAtLeast(1)
                val y = h - ((v - minY) / range) * h
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path,
                color = seriesColors[si % seriesColors.size],
                style = Stroke(width = 2.5f, cap = StrokeCap.Round)
            )
        }
    }
}
