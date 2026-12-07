package com.example.agriapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToLong

@Composable
fun BarChart(
    data: List<Pair<String, Double>>,
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.primary,
    negativeBarColor: Color = MaterialTheme.colorScheme.error,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    if (data.isEmpty()) return

    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = labelColor, fontSize = 10.sp)
    val valueStyle = TextStyle(color = valueColor, fontSize = 11.sp)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
    ) {
        val maxVal = data.maxOf { it.second }.coerceAtLeast(0.0)
        val minVal = data.minOf { it.second }.coerceAtMost(0.0)
        val hasNegative = minVal < 0.0
        val range = (maxVal - minVal).coerceAtLeast(1.0)

        val padTop = 24.dp.toPx()
        val padBottom = if (hasNegative) 52.dp.toPx() else 36.dp.toPx()
        val padLeft = 8.dp.toPx()
        val padRight = 8.dp.toPx()

        val chartW = size.width - padLeft - padRight
        val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)
        val zeroY = padTop + (maxVal / range * chartH).toFloat()

        if (hasNegative) {
            drawLine(
                color = labelColor.copy(alpha = 0.4f),
                start = Offset(padLeft, zeroY),
                end = Offset(padLeft + chartW, zeroY),
                strokeWidth = 1.dp.toPx()
            )
        }

        val slotW = chartW / data.size
        val barW = slotW * 0.55f
        val gap = (slotW - barW) / 2f

        data.forEachIndexed { i, (label, value) ->
            val barH = (abs(value) / range * chartH).toFloat()
            val left = padLeft + i * slotW + gap
            val top = if (value >= 0.0) zeroY - barH else zeroY
            val color = if (value >= 0.0) barColor else negativeBarColor

            drawRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(barW, barH)
            )

            // Value above positive bar or below negative bar
            val valueText = value.roundToLong().toString()
            val vm = textMeasurer.measure(valueText, valueStyle)
            val valueX = (left + barW / 2f - vm.size.width / 2f)
                .coerceIn(0f, (size.width - vm.size.width).coerceAtLeast(0f))
            val valueY = if (value >= 0.0) {
                (top - vm.size.height - 2.dp.toPx()).coerceAtLeast(0f)
            } else {
                top + barH + 2.dp.toPx()
            }
            drawText(
                textLayoutResult = vm,
                topLeft = Offset(valueX, valueY)
            )

            // Category label at the bottom
            val lm = textMeasurer.measure(label, labelStyle)
            val labelX = (left + barW / 2f - lm.size.width / 2f)
                .coerceIn(0f, (size.width - lm.size.width).coerceAtLeast(0f))
            drawText(
                textLayoutResult = lm,
                topLeft = Offset(
                    labelX,
                    size.height - 24.dp.toPx()
                )
            )
        }
    }
}