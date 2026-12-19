package com.mejoresiagratis.lumiai.ui.strobe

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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
import com.mejoresiagratis.lumiai.core.designsystem.WavySlider
import com.mejoresiagratis.lumiai.core.torch.FlashPattern
import com.mejoresiagratis.lumiai.data.STROBE_DUTIES
import com.mejoresiagratis.lumiai.data.STROBE_PRESETS_HZ
import com.mejoresiagratis.lumiai.ui.common.ModeHeader
import com.mejoresiagratis.lumiai.ui.common.OptionSection
import com.mejoresiagratis.lumiai.ui.pattern.LightSource
import com.mejoresiagratis.lumiai.ui.pattern.PatternViewModel
import com.mejoresiagratis.lumiai.ui.pattern.rememberCameraGate
import com.mejoresiagratis.lumiai.ui.pro.formatLeft
import kotlin.math.roundToInt

/** Estrobo (Pro). Si el Pro temporal caduca con la vista abierta, se para y vuelve a bloquearse. */
@Composable
fun StrobeScreen(
    main: MainViewModel,
    proModes: Boolean,
    tempLeftMs: Long,
    showBanner: Boolean,
    onBack: () -> Unit,
    onLocked: () -> Unit,
    vm: PatternViewModel = hiltViewModel(),
) {
    val settings by main.settings.collectAsStateWithLifecycle()
    val s = settings ?: return
    val running by vm.running.collectAsStateWithLifecycle()
    val lit by vm.lit.collectAsStateWithLifecycle()
    var hz by remember { mutableIntStateOf(s.strobeHz) }
    var duty by remember { mutableIntStateOf(s.strobeDuty) }
    var source by remember { mutableIntStateOf(s.strobeSource) }
    var askWarning by remember { mutableStateOf(false) }

    LaunchedEffect(proModes) { if (!proModes) { vm.stop(); onLocked() } }

    fun go() = vm.start(FlashPattern.strobe(hz.toFloat(), STROBE_DUTIES[duty]), source, vibrate = false, level = s.level)
    fun save() = main.setStrobe(hz, duty, source)
    val gatedStart = rememberCameraGate(vm, source, s.cameraAsked) { go() }
    // Aviso de fotosensibilidad: se acepta una vez antes del primer estrobo.
    fun startOrWarn() = if (s.strobeWarned) gatedStart() else askWarning = true

    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) vm.stop() }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs); vm.stop() }
    }
    val view = LocalView.current
    DisposableEffect(running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false }
    }
    BackHandler { vm.stop(); onBack() }

    val cs = MaterialTheme.colorScheme
    Surface(color = cs.background, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier.systemBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ModeHeader(stringResource(R.string.mode_strobe), onBack = { vm.stop(); onBack() })
            if (tempLeftMs > 0) {
                Text(stringResource(R.string.pro_temp_left, formatLeft(tempLeftMs)), style = MaterialTheme.typography.labelLarge, color = cs.tertiary)
            }
            val action = stringResource(if (running) R.string.stop else R.string.start)
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clickable(role = Role.Button) { if (running) vm.stop() else startOrWarn() }
                    .semantics { contentDescription = action },
                contentAlignment = Alignment.Center,
            ) {
                ExpressiveBlob(lobes = 12, depth = .10f, color = if (running && lit) cs.tertiary else cs.primary, size = 200.dp, active = running)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$hz Hz", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Black, color = cs.onPrimary)
                    Text(action, style = MaterialTheme.typography.titleMedium, color = cs.onPrimary)
                }
            }
            OptionSection(stringResource(R.string.strobe_presets)) {
                ConnectedChoice(
                    options = listOf(
                        stringResource(R.string.strobe_preset_slow),
                        stringResource(R.string.strobe_preset_party),
                        stringResource(R.string.strobe_preset_fast),
                        stringResource(R.string.strobe_preset_max),
                    ),
                    selected = STROBE_PRESETS_HZ.indexOf(hz),
                    onSelect = { hz = STROBE_PRESETS_HZ[it]; save(); if (running) go() },
                )
            }
            OptionSection(pluralStringResource(R.plurals.strobe_frequency, hz, hz)) {
                WavySlider(
                    value = (hz - 1) / 14f,
                    onValueChange = { f -> hz = (1 + f * 14).roundToInt().coerceIn(1, 15) },
                    onValueChangeFinished = { save(); if (running) go() },
                    activeColor = cs.primary,
                    inactiveColor = cs.onSurface.copy(alpha = 0.25f),
                    thumbColor = cs.onSurface,
                    label = pluralStringResource(R.plurals.strobe_frequency, hz, hz),
                )
            }
            OptionSection(stringResource(R.string.strobe_flash_length)) {
                ConnectedChoice(
                    options = listOf(
                        stringResource(R.string.strobe_flash_short),
                        stringResource(R.string.strobe_flash_medium),
                        stringResource(R.string.strobe_flash_long),
                    ),
                    selected = duty,
                    onSelect = { duty = it; save(); if (running) go() },
                )
            }
            OptionSection(stringResource(R.string.sos_source)) {
                ConnectedChoice(
                    options = listOf(stringResource(R.string.sos_led), stringResource(R.string.sos_screen), stringResource(R.string.sos_both)),
                    selected = source,
                    onSelect = { source = it; save(); if (running) go() },
                )
            }
            Text(stringResource(R.string.strobe_warning), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            BannerAd(visible = showBanner)
        }
    }

    if (askWarning) {
        AlertDialog(
            onDismissRequest = { askWarning = false },
            title = { Text(stringResource(R.string.strobe_warning_title)) },
            text = { Text(stringResource(R.string.strobe_warning)) },
            confirmButton = {
                TextButton(onClick = { askWarning = false; main.setStrobeWarned(); gatedStart() }) {
                    Text(stringResource(R.string.strobe_warning_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { askWarning = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }

    if (running && source != LightSource.LED) {
        Box(
            Modifier.fillMaxSize().background(if (lit) Color.White else Color.Black).clickable { vm.stop() },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Text(stringResource(R.string.tap_to_stop), color = Color.Gray, modifier = Modifier.systemBarsPadding().padding(24.dp))
        }
    }
}
