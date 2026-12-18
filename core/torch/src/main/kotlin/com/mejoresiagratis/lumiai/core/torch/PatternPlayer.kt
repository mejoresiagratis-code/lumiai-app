package com.mejoresiagratis.lumiai.core.torch

import kotlinx.coroutines.delay

/**
 * Reproduce un patrón sobre cualquier "salida" (API de linterna, sesión de cámara, pantalla).
 * Se cancela cancelando la corrutina; [sink] se llama siempre con false al terminar.
 */
object PatternPlayer {
    suspend fun play(
        pattern: FlashPattern,
        repeat: Boolean,
        onStep: (FlashPattern.Step) -> Unit = {},
        sink: suspend (Boolean) -> Unit,
    ) {
        try {
            do {
                for (step in pattern.steps) {
                    onStep(step)
                    sink(step.on)
                    delay(step.ms)
                }
            } while (repeat)
        } finally {
            sink(false)
        }
    }
}
