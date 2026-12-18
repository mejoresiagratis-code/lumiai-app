package com.mejoresiagratis.lumiai.ui.pattern

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mejoresiagratis.lumiai.core.torch.FlashPattern
import com.mejoresiagratis.lumiai.core.torch.PatternPlayer
import com.mejoresiagratis.lumiai.core.torch.PatternRunner
import com.mejoresiagratis.lumiai.data.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Fuentes de luz de los modos con patrón, en el orden de la fila de botones. */
object LightSource {
    const val LED = 0
    const val SCREEN = 1
    const val BOTH = 2
}

@HiltViewModel
class PatternViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repo: SettingsRepository,
    private val runner: PatternRunner,
) : ViewModel() {

    private val _lit = MutableStateFlow(false)
    /** Paso actual del patrón encendido (para la pantalla roja intermitente). */
    val lit: StateFlow<Boolean> = _lit.asStateFlow()

    private val screenRunning = MutableStateFlow(false)
    val running: StateFlow<Boolean> = combine(runner.running, screenRunning) { a, b -> a || b }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private var screenJob: Job? = null

    /** En Samsung y sin permiso todavía: hay que explicar por qué se pide la cámara (ADR-002). */
    fun needsCameraRationale(source: Int, alreadyAsked: Boolean): Boolean =
        source != LightSource.SCREEN && runner.prefersCameraSession && !runner.hasCameraPermission() && !alreadyAsked

    fun markCameraAsked() { viewModelScope.launch { repo.setCameraAsked() } }

    fun saveSos(source: Int, speed: Int, vibrate: Boolean) {
        viewModelScope.launch { repo.setSos(source, speed, vibrate) }
    }

    /** Reproduce [pattern] en bucle por la fuente elegida ([LightSource]). */
    fun start(pattern: FlashPattern, source: Int, vibrate: Boolean, level: Int) {
        stop()
        val onStep: (FlashPattern.Step) -> Unit = { step ->
            _lit.value = step.on
            if (vibrate && step.on) vibrate(step.ms)
        }
        if (source == LightSource.SCREEN) {
            screenJob = viewModelScope.launch {
                screenRunning.value = true
                try {
                    PatternPlayer.play(pattern, repeat = true, onStep = onStep) { }
                } finally {
                    screenRunning.value = false
                    _lit.value = false
                }
            }
        } else {
            runner.start(pattern, level, onStep)
        }
    }

    fun stop() {
        runner.stop()
        screenJob?.cancel()
        screenJob = null
        _lit.value = false
    }

    private fun vibrate(ms: Long) {
        val v: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            context.getSystemService(Vibrator::class.java)
        }
        v?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    override fun onCleared() {
        stop()
    }
}
