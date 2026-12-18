package com.mejoresiagratis.lumiai.core.torch

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Único dueño del LED de la app (ADR-002). Nadie más llama a CameraManager para la linterna.
 * El estado se deriva de TorchCallback, así que refleja también lo que hagan Samsung (notificación,
 * Now Bar, su tile) u otras apps.
 */
interface TorchController {
    val state: StateFlow<TorchState>
    val events: SharedFlow<TorchEvent>

    /** Enciende al [level] lógico 1..100. En móviles sin intensidad, solo encendido. */
    fun on(level: Int = 100)
    fun off()
    fun toggle(level: Int = 100) = if (state.value.isOn) off() else on(level)

    /** Cambia la intensidad sin apagar (si está encendida). */
    fun setLevel(level: Int)

    /** Añade una nota al registro (lo usa el laboratorio). */
    fun note(text: String)
}
