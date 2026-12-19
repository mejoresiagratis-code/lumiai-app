package com.mejoresiagratis.lumiai

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mejoresiagratis.lumiai.core.designsystem.LumiTheme
import com.mejoresiagratis.lumiai.ui.home.HomeScreen
import com.mejoresiagratis.lumiai.ui.lab.GuidedTestScreen
import com.mejoresiagratis.lumiai.ui.lab.LabScreen
import com.mejoresiagratis.lumiai.ui.screen.ScreenLightScreen
import com.mejoresiagratis.lumiai.ui.sos.SosScreen
import com.mejoresiagratis.lumiai.ui.strobe.StrobeScreen
import com.mejoresiagratis.lumiai.ui.morse.MorseScreen
import com.mejoresiagratis.lumiai.ui.pro.ProScreen
import com.mejoresiagratis.lumiai.ui.settings.SettingsScreen
import dagger.hilt.android.AndroidEntryPoint

/** Rutas de la app. Con pocas vistas basta este enum; Navigation 3 si crece (ADR-003 pendiente). */
enum class Route(val pro: Boolean = false) { HOME, SETTINGS, LAB, SCREEN, SOS, STROBE(pro = true), MORSE(pro = true), PRO, GUIDED }

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    /** Ruta pedida por un acceso directo del icono (se consume una vez). */
    private var shortcutRoute by mutableStateOf<Route?>(null)

    private fun handleShortcut(intent: Intent?) {
        when (intent?.getStringExtra(EXTRA_SHORTCUT)) {
            SHORTCUT_TORCH -> { vm.toggleTorch(); shortcutRoute = Route.HOME }
            SHORTCUT_SOS -> shortcutRoute = Route.SOS
            SHORTCUT_SCREEN -> shortcutRoute = Route.SCREEN
        }
        intent?.removeExtra(EXTRA_SHORTCUT)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShortcut(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { vm.settings.value == null }
        enableEdgeToEdge()
        if (savedInstanceState == null) handleShortcut(intent)
        vm.ads.gatherConsent(this)
        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            val s = settings ?: return@setContent
            var route by rememberSaveable { mutableStateOf(Route.HOME) }
            // La prueba guiada abre vistas: al volver de ellas se regresa a la prueba.
            var guidedReturn by rememberSaveable { mutableStateOf(false) }
            val ent by vm.entitlement.collectAsStateWithLifecycle()
            val banners by vm.showBanners.collectAsStateWithLifecycle()
            // Intersticial solo en pausas naturales: al volver de Ajustes o de un modo Pro (plan §4).
            fun goHome(from: Route) {
                if (guidedReturn) { guidedReturn = false; route = Route.GUIDED; return }
                route = Route.HOME
                if (from == Route.SETTINGS || from.pro) vm.ads.maybeShowInterstitial(this@MainActivity)
            }
            fun open(r: Route) {
                route = if (r.pro && !ent.proModes) Route.PRO else r
            }
            LaunchedEffect(shortcutRoute) { shortcutRoute?.let { route = it; shortcutRoute = null } }
            BackHandler(enabled = route != Route.HOME) { goHome(route) }
            LumiTheme(accent = s.accent, themeMode = s.themeMode) {
                AnimatedContent(targetState = route, label = "route") { r ->
                    when (r) {
                        Route.HOME -> HomeScreen(vm, onOpen = { open(it) })
                        Route.SETTINGS -> SettingsScreen(vm, onBack = { goHome(Route.SETTINGS) }, onPro = { route = Route.PRO })
                        Route.LAB -> LabScreen(onBack = { route = Route.HOME }, onGuided = { route = Route.GUIDED })
                        Route.GUIDED -> GuidedTestScreen(onBack = { route = Route.LAB }, onOpen = { guidedReturn = true; open(it) })
                        Route.SCREEN -> ScreenLightScreen(vm, onBack = { goHome(route) })
                        Route.SOS -> SosScreen(vm, showBanner = banners, onBack = { goHome(route) })
                        Route.STROBE -> StrobeScreen(
                            vm,
                            proModes = ent.proModes,
                            tempLeftMs = if (ent.lifetime) 0 else ent.tempLeftMs,
                            showBanner = banners,
                            onBack = { goHome(Route.STROBE) },
                            onLocked = { route = Route.PRO },
                        )
                        Route.MORSE -> MorseScreen(
                            vm,
                            proModes = ent.proModes,
                            tempLeftMs = if (ent.lifetime) 0 else ent.tempLeftMs,
                            showBanner = banners,
                            onBack = { goHome(Route.MORSE) },
                            onLocked = { route = Route.PRO },
                        )
                        Route.PRO -> ProScreen(onBack = { goHome(route) })
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_SHORTCUT = "com.mejoresiagratis.lumiai.extra.SHORTCUT"
        const val SHORTCUT_TORCH = "torch"
        const val SHORTCUT_SOS = "sos"
        const val SHORTCUT_SCREEN = "screen"
    }
}
