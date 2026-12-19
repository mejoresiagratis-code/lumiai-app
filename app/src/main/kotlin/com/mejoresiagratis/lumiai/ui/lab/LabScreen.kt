package com.mejoresiagratis.lumiai.ui.lab

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.widget.Toast
import com.mejoresiagratis.lumiai.BuildConfig
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Laboratorio del spike de ADR-002 (solo builds de prueba). Textos en español a propósito:
 * es una herramienta interna de QA, no parte de la app publicada.
 */
@Composable
fun LabScreen(onBack: () -> Unit, onGuided: () -> Unit, vm: LabViewModel = hiltViewModel()) {
    val state by vm.torchState.collectAsStateWithLifecycle()
    val log by vm.log.collectAsStateWithLifecycle()
    val running by vm.running.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var pending by remember { mutableStateOf<Experiment?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        val exp = pending
        pending = null
        if (ok && exp != null) vm.start(exp) else vm.mark("Permiso de cámara denegado")
    }
    val view = LocalView.current
    DisposableEffect(running) {
        view.keepScreenOn = running != null
        onDispose { view.keepScreenOn = false }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(log.size) { if (log.isNotEmpty()) listState.animateScrollToItem(log.lastIndex) }

    fun launch(exp: Experiment) {
        val needsCamera = exp == Experiment.SOS_CAMERA || exp == Experiment.STROBE_CAMERA
        if (needsCamera && ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            pending = exp
            permission.launch(Manifest.permission.CAMERA)
        } else vm.start(exp)
    }

    Surface(color = cs.background, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.systemBarsPadding().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row {
                TextButton(onClick = { vm.stop(); onBack() }) { Text("← Laboratorio Samsung", fontWeight = FontWeight.Bold) }
            }
            Button(onClick = { vm.stop(); onGuided() }, modifier = Modifier.fillMaxWidth()) {
                Text("▶ Prueba guiada 1.2 (automática + Sí/No, informe descargable)")
            }
            Text(
                "Estado: " + (if (state.isOn) "encendida" else "apagada") +
                    (if (!state.available) " · no disponible" else "") +
                    " · nivel ${state.level}/${state.maxLevel}" +
                    (state.failure?.let { " · error $it" } ?: ""),
                style = MaterialTheme.typography.bodyMedium,
            )
            Button(onClick = { vm.continuous() }, modifier = Modifier.fillMaxWidth()) {
                Text(if (state.isOn) "Apagar continuo" else "Encender continuo (sin notificación propia)")
            }
            Experiment.entries.forEach { exp ->
                FilledTonalButton(
                    onClick = { if (running == exp) vm.stop() else launch(exp) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (running == exp) "■ Parar: ${exp.label}" else "▶ ${exp.label}") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { vm.mark("—— nueva prueba ——") }, modifier = Modifier.weight(1f)) {
                    Text("Marcar", maxLines = 1)
                }
                OutlinedButton(onClick = { vm.mark("Parpadeo visto") }, modifier = Modifier.weight(1f)) {
                    Text("Parpadeo", maxLines = 1)
                }
                OutlinedButton(onClick = { vm.clear() }, modifier = Modifier.weight(1f)) {
                    Text("Limpiar", maxLines = 1)
                }
            }
            FilledTonalButton(
                onClick = {
                    val text = buildString {
                        appendLine("LumiAI ${BuildConfig.VERSION_NAME} · ${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                        log.forEach { appendLine(it) }
                    }
                    context.getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText("LumiAI lab", text))
                    // Android 13+ ya muestra su propio aviso al copiar.
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                        Toast.makeText(context, "Registro copiado", Toast.LENGTH_SHORT).show()
                    }
                },
                enabled = log.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Copiar registro (${log.size} líneas)") }
            Surface(
                color = cs.surfaceContainerLowest,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) {
                LazyColumn(state = listState, modifier = Modifier.padding(10.dp)) {
                    items(log) { line ->
                        Text(line, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = cs.onSurface)
                    }
                }
            }
        }
    }
}
