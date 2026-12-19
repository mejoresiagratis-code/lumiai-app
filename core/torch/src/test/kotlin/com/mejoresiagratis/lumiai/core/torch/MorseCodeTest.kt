package com.mejoresiagratis.lumiai.core.torch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MorseCodeTest {
    @Test fun `SOS en Morse coincide con el patron SOS`() {
        assertEquals(FlashPattern.sos(100), MorseCode.pattern("sos", 100))
    }

    @Test fun `PARIS dura 50 unidades`() {
        // Definición de palabras por minuto: PARIS + pausa de palabra = 50 unidades.
        assertEquals(50 * 24L, MorseCode.pattern("PARIS", 24).totalMs)
        assertEquals(100L, MorseCode.unitMs(12))
    }

    @Test fun `espacios separan palabras con 7 unidades`() {
        val p = MorseCode.pattern("E  E", 10)
        assertEquals(
            listOf(FlashPattern.Step(true, 10), FlashPattern.Step(false, 70), FlashPattern.Step(true, 10), FlashPattern.Step(false, 70)),
            p.steps,
        )
    }

    @Test fun `vista previa con puntos y rayas`() {
        assertEquals("··· ——— ··· / —·", MorseCode.encode("SOS n").preview())
    }

    @Test fun `tildes y cirilico`() {
        assertEquals("..-..", MorseCode.codeOf('é'))
        assertEquals(".-", MorseCode.codeOf('ã')) // sin código propio: usa la letra base
        assertEquals("---.", MorseCode.codeOf('ч'))
        assertEquals("··· ——— ···", MorseCode.encode("сос").preview())
    }

    @Test fun `caracteres sin codigo se saltan y se informan`() {
        val e = MorseCode.encode("A😀B नमस्ते")
        assertEquals(listOf(listOf(".-", "-...")), e.words)
        assertTrue(e.skipped.isNotEmpty())
        assertTrue(MorseCode.encode("   ").isEmpty)
        assertTrue(MorseCode.pattern("", 100).steps.isEmpty())
    }

    @Test fun `los pasos alternan y acaban apagados`() {
        val p = MorseCode.pattern("Hola 2026", 50)
        p.steps.forEachIndexed { i, s -> assertEquals(i % 2 == 0, s.on) }
        assertEquals(FlashPattern.Step(false, 350), p.steps.last())
    }
}
