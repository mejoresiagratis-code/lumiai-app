package com.mejoresiagratis.lumiai.core.torch

import java.text.Normalizer
import java.util.Locale

/**
 * Código Morse internacional (ITU-R M.1677) más las letras acentuadas habituales y el alfabeto
 * cirílico ruso, para que el modo Morse sirva en los idiomas de la app. Lógica pura y testeable.
 */
object MorseCode {

    /** Mensaje traducido: una lista de palabras, cada una con el código de sus letras (".-"). */
    data class Encoded(val words: List<List<String>>, val skipped: Set<Char>) {
        val isEmpty: Boolean get() = words.isEmpty()

        /** Vista previa legible: · y — por símbolo, un espacio entre letras y " / " entre palabras. */
        fun preview(): String = words.joinToString(" / ") { w ->
            w.joinToString(" ") { code -> code.map { if (it == '.') '·' else '—' }.joinToString("") }
        }
    }

    private val table: Map<Char, String> = mapOf(
        'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".", 'F' to "..-.",
        'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---", 'K' to "-.-", 'L' to ".-..",
        'M' to "--", 'N' to "-.", 'O' to "---", 'P' to ".--.", 'Q' to "--.-", 'R' to ".-.",
        'S' to "...", 'T' to "-", 'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-",
        'Y' to "-.--", 'Z' to "--..",
        '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--", '4' to "....-",
        '5' to ".....", '6' to "-....", '7' to "--...", '8' to "---..", '9' to "----.",
        '.' to ".-.-.-", ',' to "--..--", '?' to "..--..", '\'' to ".----.", '!' to "-.-.--",
        '/' to "-..-.", '(' to "-.--.", ')' to "-.--.-", '&' to ".-...", ':' to "---...",
        ';' to "-.-.-.", '=' to "-...-", '+' to ".-.-.", '-' to "-....-", '_' to "..--.-",
        '"' to ".-..-.", '$' to "...-..-", '@' to ".--.-.", '¿' to "..-.-", '¡' to "--...-",
        // Letras con signo que tienen código propio.
        'Á' to ".--.-", 'À' to ".--.-", 'Å' to ".--.-", 'Ä' to ".-.-", 'É' to "..-..",
        'È' to ".-..-", 'Ñ' to "--.--", 'Ö' to "---.", 'Ü' to "..--", 'Ç' to "-.-..",
        // Cirílico (ruso).
        'А' to ".-", 'Б' to "-...", 'В' to ".--", 'Г' to "--.", 'Д' to "-..", 'Е' to ".",
        'Ё' to ".", 'Ж' to "...-", 'З' to "--..", 'И' to "..", 'Й' to ".---", 'К' to "-.-",
        'Л' to ".-..", 'М' to "--", 'Н' to "-.", 'О' to "---", 'П' to ".--.", 'Р' to ".-.",
        'С' to "...", 'Т' to "-", 'У' to "..-", 'Ф' to "..-.", 'Х' to "....", 'Ц' to "-.-.",
        'Ч' to "---.", 'Ш' to "----", 'Щ' to "--.-", 'Ъ' to "--.--", 'Ы' to "-.--",
        'Ь' to "-..-", 'Э' to "..-..", 'Ю' to "..--", 'Я' to ".-.-",
    )

    /** Código de [c], o null si no tiene. Las letras con tilde sin código propio usan su letra base. */
    fun codeOf(c: Char): String? {
        val up = c.toString().uppercase(Locale.ROOT).firstOrNull() ?: return null
        table[up]?.let { return it }
        val base = Normalizer.normalize(up.toString(), Normalizer.Form.NFD).firstOrNull() ?: return null
        return table[base]
    }

    fun encode(text: String): Encoded {
        val skipped = linkedSetOf<Char>()
        val words = text.trim().split(Regex("\\s+")).mapNotNull { word ->
            word.mapNotNull { c -> codeOf(c).also { if (it == null) skipped += c } }.takeIf { it.isNotEmpty() }
        }
        return Encoded(words, skipped)
    }

    /** Duración de la unidad (un punto) a [wpm] palabras por minuto, con la palabra de referencia PARIS. */
    fun unitMs(wpm: Int): Long = 1200L / wpm.coerceIn(1, 60)

    /**
     * Patrón de luz del mensaje: punto 1 unidad, raya 3, hueco entre símbolos 1, entre letras 3 y
     * entre palabras 7. Termina siempre con la pausa de palabra, así al repetir queda separado.
     */
    fun pattern(text: String, unitMs: Long): FlashPattern = pattern(encode(text), unitMs)

    fun pattern(encoded: Encoded, unitMs: Long): FlashPattern {
        val s = mutableListOf<FlashPattern.Step>()
        for (word in encoded.words) {
            for (code in word) {
                for (sym in code) {
                    s += FlashPattern.Step(true, (if (sym == '.') 1 else 3) * unitMs)
                    s += FlashPattern.Step(false, unitMs)
                }
                s[s.lastIndex] = FlashPattern.Step(false, 3 * unitMs)
            }
            s[s.lastIndex] = FlashPattern.Step(false, 7 * unitMs)
        }
        return FlashPattern(s)
    }
}
