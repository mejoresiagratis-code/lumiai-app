package com.mejoresiagratis.lumiai.core.torch

import kotlin.math.roundToInt

/** Conversión entre el nivel lógico de la app (1..100) y el del dispositivo (1..max). */
object LevelScale {
    fun toDevice(logical: Int, max: Int): Int {
        if (max <= 1) return 1
        val pct = logical.coerceIn(1, 100) / 100f
        return (pct * max).roundToInt().coerceIn(1, max)
    }

    fun toLogical(device: Int, max: Int): Int {
        if (max <= 1) return 100
        return (device.coerceIn(1, max) * 100f / max).roundToInt().coerceIn(1, 100)
    }
}
