package com.mejoresiagratis.lumiai.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import kotlin.math.sin

/**
 * Deslizador ondulado (M3 Expressive): la parte activa es una onda, la inactiva una línea.
 * [value] en 0..1. Accesible: expone rango y acción setProgress para TalkBack.
 */
@Composable
fun WavySlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color,
    inactiveColor: Color,
    thumbColor: Color,
    label: String,
    onValueChangeFinished: () -> Unit = {},
) {
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onValueChange)
    val finished by rememberUpdatedState(onValueChangeFinished)
    Canvas(
        modifier
            .fillMaxWidth()
            .height(36.dp)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(current, 0f..1f)
                setProgress { v -> change(v.coerceIn(0f, 1f)); finished(); true }
            }
            .pointerInput(Unit) {
                detectTapGestures { o -> change((o.x / size.width).coerceIn(0f, 1f)); finished() }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(onDragEnd = { finished() }) { ev, _ ->
                    ev.consume()
                    change((ev.position.x / size.width).coerceIn(0f, 1f))
                }
            }
    ) {
        val cy = size.height / 2f
        val x = (size.width * value.coerceIn(0f, 1f))
        val amp = 5.dp.toPx()
        val wl = 14.dp.toPx()
        val stroke = 5.dp.toPx()
        val wave = Path()
        wave.moveTo(0f, cy)
        var px = 0f
        while (px < x) {
            px = (px + 2f).coerceAtMost(x)
            wave.lineTo(px, cy + amp * sin(px / wl * 2f * Math.PI.toFloat()))
        }
        drawPath(wave, activeColor, style = Stroke(width = stroke, cap = StrokeCap.Round))
        val gap = 10.dp.toPx()
        if (x + gap < size.width) {
            drawLine(inactiveColor, Offset(x + gap, cy), Offset(size.width, cy), stroke, StrokeCap.Round)
        }
        drawCircle(thumbColor, 9.dp.toPx(), Offset(x, cy))
    }
}
