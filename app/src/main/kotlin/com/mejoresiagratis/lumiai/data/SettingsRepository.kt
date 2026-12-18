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
)

/** Minutos de apagado automático de Pantalla; 0 = nunca. */
val SCREEN_TIMERS_MIN = listOf(0, 5, 15, 30)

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
}
