package com.mejoresiagratis.lumiai.core.torch

/** Patrón de luz: pasos alternos encendido/apagado con su duración en ms. Lógica pura y testeable. */
data class FlashPattern(val steps: List<Step>) {
    data class Step(val on: Boolean, val ms: Long)

    val totalMs: Long get() = steps.sumOf { it.ms }

    companion object {
        /** SOS internacional (··· — — — ···) con unidad [unitMs]: punto 1, raya 3, hueco 1, letra 3, palabra 7. */
        fun sos(unitMs: Long = 200): FlashPattern {
            val s = mutableListOf<Step>()
            fun sym(units: Int) { s += Step(true, units * unitMs); s += Step(false, unitMs) }
            fun letter(units: Int) { repeat(3) { sym(units) }; s[s.lastIndex] = Step(false, 3 * unitMs) }
            letter(1); letter(3); letter(1)
            s[s.lastIndex] = Step(false, 7 * unitMs)
            return FlashPattern(s)
        }

        /** Estrobo a [hz] destellos por segundo, con el LED encendido el [duty] (0..1) de cada ciclo. */
        fun strobe(hz: Float, duty: Float = 0.5f): FlashPattern {
            val period = (1000f / hz.coerceIn(0.5f, 20f))
            val onMs = (period * duty.coerceIn(0.1f, 0.9f)).toLong().coerceAtLeast(10)
            val offMs = (period - onMs).toLong().coerceAtLeast(10)
            return FlashPattern(listOf(Step(true, onMs), Step(false, offMs)))
        }
    }
}
