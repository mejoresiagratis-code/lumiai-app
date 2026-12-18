package com.mejoresiagratis.lumiai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mejoresiagratis.lumiai.core.designsystem.LumiTheme
import com.mejoresiagratis.lumiai.ui.home.HomeScreen
import com.mejoresiagratis.lumiai.ui.lab.LabScreen
import com.mejoresiagratis.lumiai.ui.screen.ScreenLightScreen
import com.mejoresiagratis.lumiai.ui.sos.SosScreen
import com.mejoresiagratis.lumiai.ui.settings.SettingsScreen
import dagger.hilt.android.AndroidEntryPoint

/** Rutas de la app. Con pocas vistas basta este enum; Navigation 3 si crece (ADR-003 pendiente). */
enum class Route { HOME, SETTINGS, LAB, SCREEN, SOS }

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { vm.settings.value == null }
        enableEdgeToEdge()
        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            val s = settings ?: return@setContent
            var route by rememberSaveable { mutableStateOf(Route.HOME) }
            BackHandler(enabled = route != Route.HOME) { route = Route.HOME }
            LumiTheme(accent = s.accent, themeMode = s.themeMode) {
                AnimatedContent(targetState = route, label = "route") { r ->
                    when (r) {
                        Route.HOME -> HomeScreen(vm, onOpen = { route = it })
                        Route.SETTINGS -> SettingsScreen(vm, onBack = { route = Route.HOME })
                        Route.LAB -> LabScreen(onBack = { route = Route.HOME })
                        Route.SCREEN -> ScreenLightScreen(vm, onBack = { route = Route.HOME })
                        Route.SOS -> SosScreen(vm, onBack = { route = Route.HOME })
                    }
                }
            }
        }
    }
}
