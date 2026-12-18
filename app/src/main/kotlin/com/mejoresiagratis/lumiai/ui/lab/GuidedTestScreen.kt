package com.mejoresiagratis.lumiai.ui.lab

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mejoresiagratis.lumiai.Route

/**
 * Prueba guiada de la 1.0 (solo APK de laboratorio; textos internos en español).
 * Los pasos "Ir" abren la vista a probar; Atrás vuelve aquí y la prueba sigue donde estaba.
 */
@Composable
fun GuidedTestScreen(onBack: () -> Unit, onOpen: (Route) -> Unit, vm: GuidedTestViewModel = hiltViewModel()) {
    val st by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current
    DisposableEffect(st.running) {
        view.keepScreenOn = st.running
        onDispose { view.keepScreenOn = false }
    }
    BackHandler { onBack() }

    Surface(color = cs.background, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.systemBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row {
                TextButton(onClick = onBack) { Text("← Prueba guiada 1.0", fontWeight = FontWeight.Bold) }
            }
            when {
                !st.running && !st.finished -> {
                    Text(
                        "${vm.steps.size} pasos. Los automáticos se hacen solos (linterna, intensidad, SOS y estrobo medidos, " +
                            "accesos directos, widget, anuncios, compras). En los demás te pregunto Sí/No. Al final tendrás un " +
                            "informe con todo el registro para guardar en Descargas, compartir o copiar.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(onClick = vm::start, modifier = Modifier.fillMaxWidth()) { Text("▶ Empezar") }
                }
                st.running -> RunningStep(vm, st, onOpen)
                else -> Summary(vm, st, onRestart = vm::start, onShare = { text ->
                    context.startActivity(
                        Intent.createChooser(
                            Intent(Intent.ACTION_SEND).setType("text/plain")
                                .putExtra(Intent.EXTRA_SUBJECT, "Informe prueba LumiAI")
                                .putExtra(Intent.EXTRA_TEXT, text),
                            "Compartir informe",
                        )
                    )
                }, onCopy = { text ->
                    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("LumiAI informe", text))
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) Toast.makeText(context, "Informe copiado", Toast.LENGTH_SHORT).show()
                }, onSave = {
                    val path = vm.saveToDownloads()
                    Toast.makeText(context, path?.let { "Guardado en $it" } ?: "No se pudo guardar (Android 10+): usa Compartir", Toast.LENGTH_LONG).show()
                })
            }
        }
    }
}

@Composable
private fun RunningStep(vm: GuidedTestViewModel, st: GuidedState, onOpen: (Route) -> Unit) {
    val step = vm.steps[st.index]
    val cs = MaterialTheme.colorScheme
    var note by remember(step.id) { mutableStateOf("") }
    LinearProgressIndicator(progress = { st.index / vm.steps.size.toFloat() }, modifier = Modifier.fillMaxWidth())
    Text("Paso ${st.index + 1} de ${vm.steps.size} · ${step.id}", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
    Surface(color = cs.surfaceContainer, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(step.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Text(step.instruction, style = MaterialTheme.typography.bodyLarge)
            if (step.auto != null) {
                if (st.busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = vm::skipAuto, modifier = Modifier.fillMaxWidth()) { Text("Saltar este paso") }
            } else {
                step.goTo?.let { r ->
                    FilledTonalButton(onClick = { onOpen(r) }, modifier = Modifier.fillMaxWidth()) { Text("Ir") }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Nota (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.answer(true, note) }, modifier = Modifier.weight(1f)) { Text("Sí") }
                    Button(onClick = { vm.answer(false, note) }, modifier = Modifier.weight(1f)) { Text("No") }
                    OutlinedButton(onClick = { vm.answer(null, note) }, modifier = Modifier.weight(1f)) { Text("Saltar") }
                }
            }
        }
    }
    // Resultados ya hechos, el último arriba.
    val done = vm.steps.take(st.index).reversed()
    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items(done) { s ->
            val r = st.results[s.id]
            Text("${r?.verdict?.icon ?: "—"} ${s.id} ${s.title}: ${r?.detail ?: ""}", style = MaterialTheme.typography.bodySmall)
        }
    }
    TextButton(onClick = vm::abort) { Text("Terminar ahora y ver informe") }
}

@Composable
private fun Summary(
    vm: GuidedTestViewModel,
    st: GuidedState,
    onRestart: () -> Unit,
    onShare: (String) -> Unit,
    onCopy: (String) -> Unit,
    onSave: () -> Unit,
) {
    val counts = Verdict.entries.joinToString("   ") { v -> "${v.icon} ${st.results.values.count { it.verdict == v }}" }
    Text(counts, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    st.savedTo?.let { Text("Guardado en $it", style = MaterialTheme.typography.bodySmall) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onSave, modifier = Modifier.weight(1f)) { Text("Descargar", maxLines = 1) }
        FilledTonalButton(onClick = { onShare(vm.report()) }, modifier = Modifier.weight(1f)) { Text("Compartir", maxLines = 1) }
        FilledTonalButton(onClick = { onCopy(vm.report()) }, modifier = Modifier.weight(1f)) { Text("Copiar", maxLines = 1) }
    }
    OutlinedButton(onClick = onRestart, modifier = Modifier.fillMaxWidth()) { Text("Repetir la prueba") }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items(vm.steps) { s ->
            val r = st.results[s.id]
            Text("${r?.verdict?.icon ?: "—"} ${s.id} ${s.title}: ${r?.detail ?: "no hecho"}", style = MaterialTheme.typography.bodySmall)
        }
    }
}
