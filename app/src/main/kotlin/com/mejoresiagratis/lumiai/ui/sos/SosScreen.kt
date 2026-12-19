package com.mejoresiagratis.lumiai.ui.sos

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mejoresiagratis.lumiai.MainViewModel
import com.mejoresiagratis.lumiai.R
import com.mejoresiagratis.lumiai.ads.BannerAd
import com.mejoresiagratis.lumiai.core.designsystem.ConnectedChoice
import com.mejoresiagratis.lumiai.core.designsystem.ExpressiveBlob
import com.mejoresiagratis.lumiai.ui.common.ModeHeader
import com.mejoresiagratis.lumiai.ui.common.OptionSection
import com.mejoresiagratis.lumiai.ui.common.SwitchRow
import com.mejoresiagratis.lumiai.ui.pattern.LightSource
import com.mejoresiagratis.lumiai.ui.pattern.PatternViewModel
import com.mejoresiagratis.lumiai.ui.pattern.rememberCameraGate
import com.mejoresiagratis.lumiai.core.torch.FlashPattern
import com.mejoresiagratis.lumiai.data.SOS_UNITS_MS

private val SosRed = Color(0xFFE53935)

/** SOS: siempre gratis y sin intersticial (plan §4). Solo corre con la vista visible (ADR-002). */
@Composable
fun SosScreen(main: MainViewModel, showBanner: Boolean, onBack: () -> Unit, vm: PatternViewModel = hiltViewModel()) {
    val settings by main.settings.collectAsStateWithLifecycle()
    val s = settings ?: return
    val running by vm.running.collectAsStateWithLifecycle()
    val lit by vm.lit.collectAsStateWithLifecycle()
    var source by remember { mutableIntStateOf(s.sosSource) }
    var speed by remember { mutableIntStateOf(s.sosSpeed) }
    var vibrate by remember { mutableStateOf(s.sosVibrate) }

    fun go() = vm.start(FlashPattern.sos(SOS_UNITS_MS[speed]), source, vibrate, s.level)

    val gatedStart = rememberCameraGate(vm, source, s.cameraAsked) { go() }

    // Parar al salir de la vista o al ocultar la app.
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) vm.stop() }
        owner.lifecycle.addObserver(obs)
        onDispose {
            owner.lifecycle.removeObserver(obs)
            vm.stop()
        }
    }
    val view = LocalView.current
    DisposableEffect(running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false }
    }

    fun toggle() {
        if (running) vm.stop() else gatedStart()
    }
    fun back() { vm.stop(); vm.saveSos(source, speed, vibrate); onBack() }

    BackHandler { back() }

    val cs = MaterialTheme.colorScheme
    Surface(color = cs.background, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier.systemBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ModeHeader(stringResource(R.string.mode_sos), onBack = { back() })
            val action = stringResource(if (running) R.string.stop else R.string.start)
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clickable(role = Role.Button) { toggle() }
                    .semantics { contentDescription = action + " SOS" },
                contentAlignment = Alignment.Center,
            ) {
                ExpressiveBlob(lobes = 3, depth = .20f, color = if (running && lit) SosRed else cs.primary, size = 200.dp, active = running)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("SOS", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Black, color = cs.onPrimary)
                    Text(action, style = MaterialTheme.typography.titleMedium, color = cs.onPrimary)
                }
            }
            OptionSection(stringResource(R.string.sos_source)) {
                ConnectedChoice(
                    options = listOf(stringResource(R.string.sos_led), stringResource(R.string.sos_screen), stringResource(R.string.sos_both)),
                    selected = source,
                    onSelect = { source = it; if (running) go() },
                )
            }
            OptionSection(stringResource(R.string.speed)) {
                ConnectedChoice(
                    options = listOf(stringResource(R.string.speed_slow), stringResource(R.string.speed_normal), stringResource(R.string.speed_fast)),
                    selected = speed,
                    onSelect = { speed = it; if (running) go() },
                )
            }
            OptionSection(stringResource(R.string.extras)) {
                SwitchRow(stringResource(R.string.vibrate), vibrate) { vibrate = it; if (running) go() }
            }
            BannerAd(visible = showBanner)
            Text(
                stringResource(R.string.sos_visible_note),
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    // Pantalla roja intermitente a pantalla completa; tocar para parar.
    if (running && source != LightSource.LED) {
        Box(
            Modifier
                .fillMaxSize()
                .background(if (lit) SosRed else Color.Black)
                .clickable { vm.stop() },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Text(
                stringResource(R.string.tap_to_stop),
                color = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.systemBarsPadding().padding(24.dp),
            )
        }
    }
}
