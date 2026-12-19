package com.mejoresiagratis.lumiai.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mejoresiagratis.lumiai.core.designsystem.Accent
import com.mejoresiagratis.lumiai.core.designsystem.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class Settings(
    val accent: Accent = Accent.AMBER,
    val themeMode: ThemeMode = ThemeMode.DARK,
    /** Último nivel lógico de la linterna, 1..100. */
    val level: Int = 100,
    /** Pantalla · Blanca: temperatura de color en kelvin, 2700..6500. */
    val screenKelvin: Int = 5000,
    /** Pantalla: brillo de la pantalla 0.05..1. */
    val screenBrightness: Float = 1f,
    /** Pantalla: apagado automático, índice en [SCREEN_TIMERS_MIN]. */
    val screenTimer: Int = 0,
    /** SOS: 0 = LED, 1 = pantalla, 2 = ambos. */
    val sosSource: Int = 0,
    /** SOS: 0 = lento, 1 = normal, 2 = rápido. */
    val sosSpeed: Int = 1,
    val sosVibrate: Boolean = false,
    /** Ya se explicó y pidió el permiso de cámara para patrones en Samsung (ADR-002). */
    val cameraAsked: Boolean = false,
    /** Linterna: apagado automático, índice en [TORCH_TIMERS_MIN] (0 = nunca). */
    val torchAutoOff: Int = 0,
    /** Estrobo: destellos por segundo 1..15. */
    val strobeHz: Int = 8,
    /** Estrobo: duración del destello, índice en [STROBE_DUTIES]. */
    val strobeDuty: Int = 1,
    /** Estrobo: 0 = LED, 1 = pantalla, 2 = ambos. */
    val strobeSource: Int = 0,
    /** Ya se mostró y aceptó el aviso de fotosensibilidad del estrobo. */
    val strobeWarned: Boolean = false,
    /** Morse: último mensaje escrito. */
    val morseText: String = "SOS",
    /** Morse: velocidad en palabras por minuto, [MORSE_WPM_MIN]..[MORSE_WPM_MAX]. */
    val morseWpm: Int = 10,
    /** Morse: repetir el mensaje en bucle. */
    val morseRepeat: Boolean = true,
    /** Morse: 0 = LED, 1 = pantalla, 2 = ambos. */
    val morseSource: Int = 0,
)

/** Velocidades del Morse en palabras por minuto (PARIS): de principiante a operador rápido. */
const val MORSE_WPM_MIN = 5
const val MORSE_WPM_MAX = 25

/** Longitud máxima del mensaje Morse. */
const val MORSE_MAX_CHARS = 60

/** Minutos de apagado automático de Pantalla; 0 = nunca. */
val SCREEN_TIMERS_MIN = listOf(0, 5, 15, 30)

/** Minutos de apagado automático de la linterna; 0 = nunca. */
val TORCH_TIMERS_MIN = listOf(0, 5, 15, 30)

/** Fracción del ciclo con el LED encendido: destello corto / medio / largo. */
val STROBE_DUTIES = listOf(0.2f, 0.5f, 0.8f)

/** Preajustes del estrobo en destellos por segundo: lento / fiesta / rápido / máximo. */
val STROBE_PRESETS_HZ = listOf(2, 5, 10, 15)

/** Unidad Morse del SOS en ms para lento / normal / rápido. */
val SOS_UNITS_MS = listOf(320L, 200L, 120L)

@Singleton
class SettingsRepository @Inject constructor(private val store: DataStore<Preferences>) {
    private val kAccent = stringPreferencesKey("accent")
    private val kTheme = stringPreferencesKey("theme_mode")
    private val kLevel = intPreferencesKey("torch_level")
    private val kKelvin = intPreferencesKey("screen_kelvin")
    private val kBright = floatPreferencesKey("screen_brightness")
    private val kTimer = intPreferencesKey("screen_timer")
    private val kSosSource = intPreferencesKey("sos_source")
    private val kSosSpeed = intPreferencesKey("sos_speed")
    private val kSosVibrate = booleanPreferencesKey("sos_vibrate")
    private val kCameraAsked = booleanPreferencesKey("camera_asked")
    private val kTorchAutoOff = intPreferencesKey("torch_auto_off")
    private val kStrobeHz = intPreferencesKey("strobe_hz")
    private val kStrobeDuty = intPreferencesKey("strobe_duty")
    private val kStrobeSource = intPreferencesKey("strobe_source")
    private val kStrobeWarned = booleanPreferencesKey("strobe_warned")
    private val kMorseText = stringPreferencesKey("morse_text")
    private val kMorseWpm = intPreferencesKey("morse_wpm")
    private val kMorseRepeat = booleanPreferencesKey("morse_repeat")
    private val kMorseSource = intPreferencesKey("morse_source")

    val settings: Flow<Settings> = store.data.map { p ->
        Settings(
            accent = p[kAccent]?.let { runCatching { Accent.valueOf(it) }.getOrNull() } ?: Accent.AMBER,
            themeMode = p[kTheme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK,
            level = (p[kLevel] ?: 100).coerceIn(1, 100),
            screenKelvin = (p[kKelvin] ?: 5000).coerceIn(2700, 6500),
            screenBrightness = (p[kBright] ?: 1f).coerceIn(0.05f, 1f),
            screenTimer = (p[kTimer] ?: 0).coerceIn(0, SCREEN_TIMERS_MIN.lastIndex),
            sosSource = (p[kSosSource] ?: 0).coerceIn(0, 2),
            sosSpeed = (p[kSosSpeed] ?: 1).coerceIn(0, SOS_UNITS_MS.lastIndex),
            sosVibrate = p[kSosVibrate] ?: false,
            cameraAsked = p[kCameraAsked] ?: false,
            torchAutoOff = (p[kTorchAutoOff] ?: 0).coerceIn(0, TORCH_TIMERS_MIN.lastIndex),
            strobeHz = (p[kStrobeHz] ?: 8).coerceIn(1, 15),
            strobeDuty = (p[kStrobeDuty] ?: 1).coerceIn(0, STROBE_DUTIES.lastIndex),
            strobeSource = (p[kStrobeSource] ?: 0).coerceIn(0, 2),
            strobeWarned = p[kStrobeWarned] ?: false,
            morseText = (p[kMorseText] ?: "SOS").take(MORSE_MAX_CHARS),
            morseWpm = (p[kMorseWpm] ?: 10).coerceIn(MORSE_WPM_MIN, MORSE_WPM_MAX),
            morseRepeat = p[kMorseRepeat] ?: true,
            morseSource = (p[kMorseSource] ?: 0).coerceIn(0, 2),
        )
    }

    suspend fun setAccent(a: Accent) = store.edit { it[kAccent] = a.name }
    suspend fun setThemeMode(m: ThemeMode) = store.edit { it[kTheme] = m.name }
    suspend fun setLevel(level: Int) = store.edit { it[kLevel] = level.coerceIn(1, 100) }
    suspend fun setScreen(kelvin: Int, brightness: Float, timer: Int) = store.edit {
        it[kKelvin] = kelvin.coerceIn(2700, 6500)
        it[kBright] = brightness.coerceIn(0.05f, 1f)
        it[kTimer] = timer
    }
    suspend fun setSos(source: Int, speed: Int, vibrate: Boolean) = store.edit {
        it[kSosSource] = source
        it[kSosSpeed] = speed
        it[kSosVibrate] = vibrate
    }
    suspend fun setCameraAsked() = store.edit { it[kCameraAsked] = true }
    suspend fun setTorchAutoOff(index: Int) = store.edit { it[kTorchAutoOff] = index.coerceIn(0, TORCH_TIMERS_MIN.lastIndex) }
    suspend fun setStrobe(hz: Int, duty: Int, source: Int) = store.edit {
        it[kStrobeHz] = hz.coerceIn(1, 15)
        it[kStrobeDuty] = duty.coerceIn(0, STROBE_DUTIES.lastIndex)
        it[kStrobeSource] = source.coerceIn(0, 2)
    }
    suspend fun setStrobeWarned() = store.edit { it[kStrobeWarned] = true }
    suspend fun setMorse(text: String, wpm: Int, repeat: Boolean, source: Int) = store.edit {
        it[kMorseText] = text.take(MORSE_MAX_CHARS)
        it[kMorseWpm] = wpm.coerceIn(MORSE_WPM_MIN, MORSE_WPM_MAX)
        it[kMorseRepeat] = repeat
        it[kMorseSource] = source.coerceIn(0, 2)
    }
}
