package com.mejoresiagratis.lumiai.core.designsystem

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Forma expresiva con [lobes] lóbulos (galleta, flor, trébol…), al estilo de MaterialShapes.
 * Misma fórmula y valores que el mockup elegido (docs/v2/mockups, `shape(n, d)`): radio
 * r·(1 − d + d·cos(n·θ)) y la forma ocupa el 92 % de la caja. Cada modo tiene sus lóbulos y su
 * profundidad (docs/MODOS.md); en reposo la forma se mantiene marcada, nunca se aplana a un
 * círculo. Cuando [active] es true gira despacio y se infla un poco más.
 */
@Composable
fun ExpressiveBlob(
    lobes: Int,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 160.dp,
    depth: Float = 0.12f,
    active: Boolean = true,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit = {},
) {
    val d by animateFloatAsState(if (active) depth * 1.15f else depth, label = "blobDepth")
    val spin = rememberInfiniteTransition(label = "blobSpin")
    val angle by spin.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(40_000, easing = LinearEasing), RepeatMode.Restart),
        label = "blobAngle",
    )
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = min(this.size.width, this.size.height) / 2f * 0.92f
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val path = blobPath(lobes, d, r, c)
            rotate(if (active && !reduceMotion) angle else 0f, c) {
                drawPath(path, color)
            }
        }
        content()
    }
}

internal fun blobPath(lobes: Int, depth: Float, r: Float, c: Offset, points: Int = 240): Path {
    val p = Path()
    for (i in 0..points) {
        val a = i.toFloat() / points * 2f * Math.PI.toFloat()
        val rr = r * (1f - depth + depth * cos(lobes * a))
        val x = c.x + rr * cos(a)
        val y = c.y + rr * sin(a)
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    return p
}
