package com.mejoresiagratis.lumiai.core.torch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashPatternTest {
    @Test fun `sos tiene 9 destellos y termina con pausa de palabra`() {
        val p = FlashPattern.sos(100)
        assertEquals(9, p.steps.count { it.on })
        assertEquals(FlashPattern.Step(false, 700), p.steps.last())
        assertEquals(listOf(100L, 100L, 100L, 300L, 300L, 300L, 100L, 100L, 100L), p.steps.filter { it.on }.map { it.ms })
    }

    @Test fun `los pasos alternan encendido y apagado`() {
        val p = FlashPattern.sos()
        p.steps.forEachIndexed { i, s -> assertEquals(i % 2 == 0, s.on) }
    }

    @Test fun `estrobo respeta el periodo`() {
        val p = FlashPattern.strobe(10f, 0.4f)
        assertEquals(100L, p.totalMs)
        assertEquals(40L, p.steps.first().ms)
    }

    @Test fun `estrobo a 15 Hz con destello corto mantiene el periodo y un destello visible`() {
        val p = FlashPattern.strobe(15f, 0.2f)
        assertTrue(p.steps[0].on && p.steps[0].ms >= 10)
        assertTrue(p.totalMs in 64..68)
    }

    @Test fun `estrobo acota frecuencias absurdas`() {
        assertTrue(FlashPattern.strobe(1000f).steps.all { it.ms >= 10 })
    }

    @Test fun `escala de nivel`() {
        assertEquals(1, LevelScale.toDevice(1, 1))
        assertEquals(10, LevelScale.toDevice(100, 10))
        assertEquals(1, LevelScale.toDevice(1, 10))
        assertEquals(7, LevelScale.toDevice(70, 10))
        assertEquals(100, LevelScale.toLogical(10, 10))
    }
}
