package com.mejoresiagratis.lumiai.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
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
)

@Singleton
class SettingsRepository @Inject constructor(private val store: DataStore<Preferences>) {
    private val kAccent = stringPreferencesKey("accent")
    private val kTheme = stringPreferencesKey("theme_mode")
    private val kLevel = intPreferencesKey("torch_level")

    val settings: Flow<Settings> = store.data.map { p ->
        Settings(
            accent = p[kAccent]?.let { runCatching { Accent.valueOf(it) }.getOrNull() } ?: Accent.AMBER,
            themeMode = p[kTheme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK,
            level = (p[kLevel] ?: 100).coerceIn(1, 100),
        )
    }

    suspend fun setAccent(a: Accent) = store.edit { it[kAccent] = a.name }
    suspend fun setThemeMode(m: ThemeMode) = store.edit { it[kTheme] = m.name }
    suspend fun setLevel(level: Int) = store.edit { it[kLevel] = level.coerceIn(1, 100) }
}
