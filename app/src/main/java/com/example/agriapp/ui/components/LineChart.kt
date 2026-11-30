package com.example.agriapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Simple, dependency-free line chart.
 *
 * @param data list of (label, value) pairs, ordered left to right.
 */
@Composable
fun LineChart(
    data: List<Pair<String, Double>>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    fillColor: Color = lineColor.copy(alpha = 0.15f),
    gridColor: Color = MaterialTheme.colorScheme.outlineVariant,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    if (data.size < 2) return

    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = labelColor, fontSize = 10.sp)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(240.dp)
    ) {
        val padLeft = 44.dp.toPx()
        val padRight = 12.dp.toPx()
        val padTop = 12.dp.toPx()
        val padBottom = 32.dp.toPx()

        val chartW = size.width - padLeft - padRight
        val chartH = size.height - padTop - padBottom

        val maxVal = data.maxOf { it.second }
        val minVal = data.minOf { it.second }
        val range = (maxVal - minVal).coerceAtLeast(1.0)

        val stepX = chartW / (data.size - 1)

        fun xAt(i: Int): Float = padLeft + i * stepX
        fun yAt(v: Double): Float =
            padTop + chartH - (((v - minVal) / range) * chartH).toFloat()

        // ---- Horizontal gridlines + value labels ----
        repeat(4) { i ->
            val y = padTop + chartH * i / 3f
            drawLine(
                color = gridColor,
                start = Offset(padLeft, y),
                end = Offset(padLeft + chartW, y),
                strokeWidth = 1f
            )
            val value = maxVal - (maxVal - minVal) * (i / 3.0)
            val text = value.toInt().toString()
            val measured = textMeasurer.measure(text, labelStyle)
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(0f, y - measured.size.height / 2f)
            )
        }

        // ---- Filled area ----
        val areaPath = Path().apply {
            moveTo(xAt(0), yAt(data[0].second))
            for (i in 1 until data.size) {
                lineTo(xAt(i), yAt(data[i].second))
            }
            lineTo(xAt(data.size - 1), padTop + chartH)
            lineTo(xAt(0), padTop + chartH)
            close()
        }
        drawPath(areaPath, fillColor)

        // ---- Line ----
        val linePath = Path().apply {
            moveTo(xAt(0), yAt(data[0].second))
            for (i in 1 until data.size) {
                lineTo(xAt(i), yAt(data[i].second))
            }
        }
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx())
        )

        // ---- Dots ----
        for (i in data.indices) {
            drawCircle(
                color = lineColor,
                radius = 4.dp.toPx(),
                center = Offset(xAt(i), yAt(data[i].second))
            )
        }

        // ---- X-axis labels (thin out if too many) ----
        val step = (data.size / 6).coerceAtLeast(1)
        data.forEachIndexed { i, (label, _) ->
            if (i % step == 0 || i == data.size - 1) {
                val measured = textMeasurer.measure(label, labelStyle)
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        xAt(i) - measured.size.width / 2f,
                        padTop + chartH + 6.dp.toPx()
                    )
                )
            }
        }
    }
}