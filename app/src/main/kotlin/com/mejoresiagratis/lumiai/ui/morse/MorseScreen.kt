package com.mejoresiagratis.lumiai.ui.morse

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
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
import com.mejoresiagratis.lumiai.core.designsystem.WavySlider
import com.mejoresiagratis.lumiai.core.torch.MorseCode
import com.mejoresiagratis.lumiai.data.MORSE_MAX_CHARS
import com.mejoresiagratis.lumiai.data.MORSE_WPM_MAX
import com.mejoresiagratis.lumiai.data.MORSE_WPM_MIN
import com.mejoresiagratis.lumiai.ui.common.ModeHeader
import com.mejoresiagratis.lumiai.ui.common.OptionSection
import com.mejoresiagratis.lumiai.ui.common.SwitchRow
import com.mejoresiagratis.lumiai.ui.pattern.LightSource
import com.mejoresiagratis.lumiai.ui.pattern.PatternViewModel
import com.mejoresiagratis.lumiai.ui.pattern.rememberCameraGate
import com.mejoresiagratis.lumiai.ui.pro.formatLeft
import kotlin.math.roundToInt

/** Morse (Pro): el mensaje escrito, en luz. Si el Pro temporal caduca con la vista abierta, se para. */
@Composable
fun MorseScreen(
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
    var text by remember { mutableStateOf(s.morseText) }
    var wpm by remember { mutableIntStateOf(s.morseWpm) }
    var repeat by remember { mutableStateOf(s.morseRepeat) }
    var source by remember { mutableIntStateOf(s.morseSource) }
    val encoded = remember(text) { MorseCode.encode(text) }
    val focus: FocusManager = LocalFocusManager.current

    LaunchedEffect(proModes) { if (!proModes) { vm.stop(); onLocked() } }

    fun go() {
        focus.clearFocus()
        vm.start(MorseCode.pattern(encoded, MorseCode.unitMs(wpm)), source, vibrate = false, level = s.level, repeat = repeat)
    }
    fun save() = main.setMorse(text, wpm, repeat, source)
    val gatedStart = rememberCameraGate(vm, source, s.cameraAsked) { go() }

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
    val canStart = !encoded.isEmpty
    Surface(color = cs.background, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier.systemBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ModeHeader(stringResource(R.string.mode_morse), onBack = { vm.stop(); onBack() })
            if (tempLeftMs > 0) {
                Text(stringResource(R.string.pro_temp_left, formatLeft(tempLeftMs)), style = MaterialTheme.typography.labelLarge, color = cs.tertiary)
            }
            val action = stringResource(
                when {
                    running -> R.string.stop
                    canStart -> R.string.start
                    else -> R.string.morse_empty
                }
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clickable(enabled = running || canStart, role = Role.Button) { if (running) vm.stop() else gatedStart() }
                    .semantics { contentDescription = action },
                contentAlignment = Alignment.Center,
            ) {
                ExpressiveBlob(lobes = 6, depth = .14f, color = if (running && lit) cs.tertiary else cs.primary, size = 200.dp, active = running)
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 40.dp)) {
                    Text(stringResource(R.string.morse_wpm_short, wpm), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = cs.onPrimary)
                    Text(action, style = MaterialTheme.typography.titleMedium, color = cs.onPrimary, textAlign = TextAlign.Center)
                }
            }
            OptionSection(stringResource(R.string.morse_message)) {
                Column {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { new ->
                            text = new.replace('\n', ' ').take(MORSE_MAX_CHARS)
                            if (running) vm.stop()
                            save()
                        },
                        placeholder = { Text(stringResource(R.string.morse_message_hint)) },
                        supportingText = { Text("${text.length} / $MORSE_MAX_CHARS") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.morse_preview), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    Text(
                        encoded.preview().ifEmpty { "—" },
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Monospace,
                        color = cs.primary,
                    )
                    if (encoded.skipped.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(R.string.morse_skipped), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                }
            }
            OptionSection(pluralStringResource(R.plurals.morse_speed, wpm, wpm)) {
                WavySlider(
                    value = (wpm - MORSE_WPM_MIN) / (MORSE_WPM_MAX - MORSE_WPM_MIN).toFloat(),
                    onValueChange = { f ->
                        wpm = (MORSE_WPM_MIN + f * (MORSE_WPM_MAX - MORSE_WPM_MIN)).roundToInt().coerceIn(MORSE_WPM_MIN, MORSE_WPM_MAX)
                    },
                    onValueChangeFinished = { save(); if (running) go() },
                    activeColor = cs.primary,
                    inactiveColor = cs.onSurface.copy(alpha = 0.25f),
                    thumbColor = cs.onSurface,
                    label = pluralStringResource(R.plurals.morse_speed, wpm, wpm),
                )
            }
            OptionSection(stringResource(R.string.sos_source)) {
                Column {
                    ConnectedChoice(
                        options = listOf(stringResource(R.string.sos_led), stringResource(R.string.sos_screen), stringResource(R.string.sos_both)),
                        selected = source,
                        onSelect = { source = it; save(); if (running) go() },
                    )
                    Spacer(Modifier.height(8.dp))
                    SwitchRow(stringResource(R.string.morse_repeat), repeat) { repeat = it; save(); if (running) go() }
                }
            }
            BannerAd(visible = showBanner)
        }
    }

    if (running && source != LightSource.LED) {
        Box(
            Modifier.fillMaxSize().background(if (lit) Color.White else Color.Black).clickable { vm.stop() },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.systemBarsPadding().padding(24.dp)) {
                Text(text, color = Color.Gray, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                Text(stringResource(R.string.tap_to_stop), color = Color.Gray)
            }
        }
    }
}
