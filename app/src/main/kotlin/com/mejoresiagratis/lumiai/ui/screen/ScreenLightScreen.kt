package com.mejoresiagratis.lumiai.ui.screen

import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mejoresiagratis.lumiai.MainViewModel
import com.mejoresiagratis.lumiai.R
import com.mejoresiagratis.lumiai.core.designsystem.ConnectedChoice
import com.mejoresiagratis.lumiai.core.designsystem.WavySlider
import com.mejoresiagratis.lumiai.data.SCREEN_TIMERS_MIN
import com.mejoresiagratis.lumiai.ui.common.ModeHeader
import com.mejoresiagratis.lumiai.ui.common.OptionSection
import com.mejoresiagratis.lumiai.ui.common.findActivity
import com.mejoresiagratis.lumiai.ui.common.kelvinToColor
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val PRESETS_K = listOf(6500, 4500, 3000, 2700)
private const val K_MIN = 2700
private const val K_MAX = 6500

/**
 * Pantalla · pestaña Blanca (gratis). La pestaña Color (Pro) llega en 1.4 (docs/MODOS.md).
 * Tocar la luz oculta/muestra los controles. Sin banner aquí: luz a pantalla completa (plan §4).
 */
@Composable
fun ScreenLightScreen(vm: MainViewModel, onBack: () -> Unit) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val s = settings ?: return
    var kelvin by remember { mutableIntStateOf(s.screenKelvin) }
    var brightness by remember { mutableFloatStateOf(s.screenBrightness) }
    var timer by remember { mutableIntStateOf(s.screenTimer) }
    var tab by remember { mutableIntStateOf(0) }
    var controls by remember { mutableStateOf(true) }

    val activity = LocalContext.current.findActivity()
    val view = LocalView.current

    // Pantalla siempre encendida, brillo propio y barras del sistema ocultas mientras dura el modo.
    DisposableEffect(activity) {
        val window = activity?.window
        view.keepScreenOn = true
        val insets = window?.let { WindowCompat.getInsetsController(it, view) }
        insets?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insets?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            view.keepScreenOn = false
            insets?.show(WindowInsetsCompat.Type.systemBars())
            window?.let { w ->
                w.attributes = w.attributes.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE }
            }
        }
    }
    LaunchedEffect(brightness) {
        activity?.window?.let { w -> w.attributes = w.attributes.apply { screenBrightness = brightness } }
    }
    LaunchedEffect(timer) {
        val min = SCREEN_TIMERS_MIN[timer]
        if (min > 0) {
            delay(min * 60_000L)
            onBack()
        }
    }
    // Los controles se esconden solos a los 4 s para dejar toda la luz.
    LaunchedEffect(controls, kelvin, brightness, timer, tab) {
        if (controls) {
            delay(4_000)
            controls = false
        }
    }
    fun save() = vm.setScreen(kelvin, brightness, timer)
    BackHandler { save(); onBack() }

    val light = kelvinToColor(kelvin)
    Box(
        Modifier
            .fillMaxSize()
            .background(light)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { controls = !controls },
    ) {
        AnimatedVisibility(
            visible = controls,
            enter = fadeIn() + slideInVertically { it / 3 },
            exit = fadeOut() + slideOutVertically { it / 3 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            val cs = MaterialTheme.colorScheme
            Surface(
                color = cs.surface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    Modifier.navigationBarsPadding().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ModeHeader(stringResource(R.string.mode_screen), onBack = { save(); onBack() })
                    ConnectedChoice(
                        options = listOf(stringResource(R.string.screen_tab_white), stringResource(R.string.screen_tab_color)),
                        selected = tab,
                        onSelect = { tab = it },
                    )
                    if (tab == 1) {
                        OptionSection(stringResource(R.string.screen_tab_color)) {
                            Text(stringResource(R.string.screen_color_soon), style = MaterialTheme.typography.bodyMedium)
                        }
                    } else {
                        OptionSection(stringResource(R.string.screen_preset)) {
                            ConnectedChoice(
                                options = listOf(
                                    stringResource(R.string.screen_preset_cold),
                                    stringResource(R.string.screen_preset_neutral),
                                    stringResource(R.string.screen_preset_warm),
                                    stringResource(R.string.screen_preset_night),
                                ),
                                selected = PRESETS_K.indexOf(kelvin),
                                onSelect = { i ->
                                    kelvin = PRESETS_K[i]
                                    if (i == PRESETS_K.lastIndex) brightness = 0.2f
                                },
                            )
                        }
                        OptionSection(stringResource(R.string.screen_temperature, kelvin)) {
                            WavySlider(
                                value = (kelvin - K_MIN) / (K_MAX - K_MIN).toFloat(),
                                onValueChange = { f -> kelvin = (K_MIN + f * (K_MAX - K_MIN)).roundToInt() / 100 * 100 },
                                activeColor = cs.primary,
                                inactiveColor = cs.onSurface.copy(alpha = 0.25f),
                                thumbColor = cs.onSurface,
                                label = stringResource(R.string.screen_temperature, kelvin),
                            )
                        }
                        OptionSection(stringResource(R.string.screen_brightness, (brightness * 100).roundToInt())) {
                            WavySlider(
                                value = brightness,
                                onValueChange = { brightness = it.coerceIn(0.05f, 1f) },
                                activeColor = cs.primary,
                                inactiveColor = cs.onSurface.copy(alpha = 0.25f),
                                thumbColor = cs.onSurface,
                                label = stringResource(R.string.screen_brightness, (brightness * 100).roundToInt()),
                            )
                        }
                        OptionSection(stringResource(R.string.screen_timer)) {
                            ConnectedChoice(
                                options = SCREEN_TIMERS_MIN.map {
                                    if (it == 0) stringResource(R.string.screen_timer_never) else stringResource(R.string.minutes_short, it)
                                },
                                selected = timer,
                                onSelect = { timer = it },
                            )
                        }
                    }
                }
            }
        }
        if (!controls) {
            Text(
                stringResource(R.string.screen_tap_hint),
                color = Color.Black.copy(alpha = 0.35f),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 12.dp),
            )
        }
    }
}
