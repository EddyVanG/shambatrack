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

@Composable
fun BarChart(
    data: List<Pair<String, Double>>,
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.primary,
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
        val padTop = 20.dp.toPx()
        val padBottom = 36.dp.toPx()
        val padLeft = 8.dp.toPx()
        val padRight = 8.dp.toPx()

        val chartW = size.width - padLeft - padRight
        val chartH = size.height - padTop - padBottom

        val maxVal = data.maxOf { it.second }.coerceAtLeast(1.0)
        val slotW = chartW / data.size
        val barW = slotW * 0.55f
        val gap = (slotW - barW) / 2f

        data.forEachIndexed { i, (label, value) ->
            val barH = (value / maxVal * chartH).toFloat()
            val left = padLeft + i * slotW + gap
            val top = padTop + chartH - barH

            drawRect(
                color = barColor,
                topLeft = Offset(left, top),
                size = Size(barW, barH)
            )

            // value above bar
            val valueText = value.toInt().toString()
            val vm = textMeasurer.measure(valueText, valueStyle)
            drawText(
                textLayoutResult = vm,
                topLeft = Offset(left + barW / 2f - vm.size.width / 2f, top - 16f)
            )

            // label below
            val lm = textMeasurer.measure(label, labelStyle)
            drawText(
                textLayoutResult = lm,
                topLeft = Offset(
                    left + barW / 2f - lm.size.width / 2f,
                    padTop + chartH + 8f
                )
            )
        }
    }
}