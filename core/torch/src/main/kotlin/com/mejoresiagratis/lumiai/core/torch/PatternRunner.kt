package com.mejoresiagratis.lumiai.core.torch

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reproduce patrones (SOS, estrobo…) en el LED según ADR-002:
 * - Samsung con permiso de cámara: sesión de cámara (la notificación de One UI no parpadea).
 * - Resto, o sin permiso: API de linterna.
 * Los patrones solo corren con la app visible: la pantalla que los lanza llama a [stop] al ocultarse.
 */
@Singleton
class PatternRunner @Inject constructor(
    @ApplicationContext private val context: Context,
    private val torch: TorchController,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var job: Job? = null

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    /** En Samsung, la API de linterna hace parpadear la notificación del sistema (spike S26, 18-dic-2026). */
    val prefersCameraSession: Boolean
        get() = Build.MANUFACTURER.equals("samsung", ignoreCase = true)

    fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    /** Nota en el registro del laboratorio (vibración, diagnóstico). */
    fun note(text: String) = torch.note(text)

    /**
     * Arranca [pattern] (en bucle si [repeat]; si no, una vez y se para solo).
     * [onStep] se llama en cada paso (para pantalla y vibración).
     */
    fun start(pattern: FlashPattern, level: Int, repeat: Boolean = true, onStep: (FlashPattern.Step) -> Unit = {}) {
        stop()
        job = scope.launch {
            _running.value = true
            val camera = prefersCameraSession && hasCameraPermission()
            torch.note(
                "▶ Patrón ${pattern.steps.size} pasos/${pattern.totalMs} ms vía " +
                    (if (camera) "sesión de cámara" else "API de linterna") +
                    (if (prefersCameraSession && !camera) " (Samsung sin permiso de cámara)" else "")
            )
            try {
                if (camera) playWithCamera(pattern, level, repeat, onStep) else playWithTorch(pattern, level, repeat, onStep)
            } finally {
                _running.value = false
                torch.note("■ Patrón parado")
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    private suspend fun playWithTorch(pattern: FlashPattern, level: Int, repeat: Boolean, onStep: (FlashPattern.Step) -> Unit) {
        if (torch.state.value.isOn) torch.off()
        PatternPlayer.play(pattern, repeat = repeat, onStep = onStep) { on -> if (on) torch.on(level) else torch.off() }
    }

    private suspend fun playWithCamera(pattern: FlashPattern, level: Int, repeat: Boolean, onStep: (FlashPattern.Step) -> Unit) {
        if (torch.state.value.isOn) torch.off()
        val cam = CameraSessionFlash(context) { torch.note(it) }
        val opened = try {
            cam.open()
            true
        } catch (e: kotlinx.coroutines.CancellationException) {
            cam.close()
            throw e
        } catch (e: Exception) {
            torch.note("Cámara no disponible para patrones: ${e.javaClass.simpleName}; uso la API de linterna")
            cam.close()
            false
        }
        if (!opened) return playWithTorch(pattern, level, repeat, onStep)
        try {
            PatternPlayer.play(pattern, repeat = repeat, onStep = onStep) { on ->
                cam.set(on)
                torch.note(if (on) "Cámara: flash encendido" else "Cámara: flash apagado")
            }
        } finally {
            cam.close()
        }
    }
}
