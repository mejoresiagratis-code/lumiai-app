package com.mejoresiagratis.lumiai.core.designsystem

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.materialkolor.PaletteStyle
import com.materialkolor.rememberDynamicColorScheme

/** Colores de acento elegibles en Ajustes (docs/MODOS.md). DYNAMIC = Material You del fondo. */
enum class Accent(val seed: Color) {
    AMBER(Color(0xFFFFD25E)),
    CYAN(Color(0xFF6FE3D4)),
    CORAL(Color(0xFFFFB4A6)),
    LIME(Color(0xFFC5EC6B)),
    VIOLET(Color(0xFFCFBCFF)),
    DYNAMIC(Color(0xFFAEC6FF)),
}

enum class ThemeMode { LIGHT, DARK, SYSTEM }

/** Ámbar oscuro de marca, afinado a mano (maquetas del diseño elegido). */
private val AmberDark = darkColorScheme(
    primary = Color(0xFFFFD25E),
    onPrimary = Color(0xFF2A1D00),
    primaryContainer = Color(0xFF4A3F22),
    onPrimaryContainer = Color(0xFFFFE9A8),
    secondary = Color(0xFFE6C58A),
    onSecondary = Color(0xFF2A1D00),
    secondaryContainer = Color(0xFF2C2514),
    onSecondaryContainer = Color(0xFFFFE9A8),
    tertiary = Color(0xFFFF6B6B),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFF17130A),
    onBackground = Color(0xFFFFF3D1),
    surface = Color(0xFF17130A),
    onSurface = Color(0xFFFFF3D1),
    surfaceVariant = Color(0xFF2C2514),
    onSurfaceVariant = Color(0xFFC9B98A),
    surfaceContainerLowest = Color(0xFF120F07),
    surfaceContainerLow = Color(0xFF1D180D),
    surfaceContainer = Color(0xFF231D10),
    surfaceContainerHigh = Color(0xFF2C2514),
    surfaceContainerHighest = Color(0xFF362E1A),
    outline = Color(0xFF8A7B57),
    outlineVariant = Color(0xFF4A3F22),
)

private val AmberLight = lightColorScheme(
    primary = Color(0xFF745B00),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD25E),
    onPrimaryContainer = Color(0xFF2A1D00),
    tertiary = Color(0xFFB3261E),
    background = Color(0xFFFFF8EE),
    surface = Color(0xFFFFF8EE),
    surfaceContainer = Color(0xFFF4E7CF),
    surfaceContainerHigh = Color(0xFFEEDFC2),
)

@Composable
fun rememberLumiColorScheme(accent: Accent, dark: Boolean): ColorScheme = when {
    accent == Accent.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val ctx = LocalContext.current
        if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
    }
    accent == Accent.AMBER -> if (dark) AmberDark else AmberLight
    else -> rememberDynamicColorScheme(
        seedColor = accent.seed,
        isDark = dark,
        isAmoled = false,
        style = PaletteStyle.TonalSpot,
        contrastLevel = 0.0,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LumiTheme(
    accent: Accent = Accent.AMBER,
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialExpressiveTheme(
        colorScheme = rememberLumiColorScheme(accent, dark),
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}
