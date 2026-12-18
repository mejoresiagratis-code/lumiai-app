package com.mejoresiagratis.lumiai.ui.pattern

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.mejoresiagratis.lumiai.R

/**
 * Antes del primer patrón en Samsung explica por qué se pide la cámara (ADR-002) y lo pide.
 * Devuelve la función que hay que llamar para arrancar: decide sola si antes muestra el diálogo.
 */
@Composable
fun rememberCameraGate(vm: PatternViewModel, source: Int, alreadyAsked: Boolean, start: () -> Unit): () -> Unit {
    var show by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        vm.markCameraAsked()
        start()
    }
    if (show) {
        AlertDialog(
            onDismissRequest = { show = false },
            title = { Text(stringResource(R.string.camera_rationale_title)) },
            text = { Text(stringResource(R.string.camera_rationale_body)) },
            confirmButton = {
                TextButton(onClick = { show = false; launcher.launch(Manifest.permission.CAMERA) }) {
                    Text(stringResource(R.string.camera_rationale_allow))
                }
            },
            dismissButton = {
                TextButton(onClick = { show = false; vm.markCameraAsked(); start() }) {
                    Text(stringResource(R.string.camera_rationale_skip))
                }
            },
        )
    }
    return { if (vm.needsCameraRationale(source, alreadyAsked)) show = true else start() }
}
