package com.mejoresiagratis.lumiai.ui.lab

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mejoresiagratis.lumiai.core.torch.CameraSessionFlash
import com.mejoresiagratis.lumiai.core.torch.FlashPattern
import com.mejoresiagratis.lumiai.core.torch.PatternPlayer
import com.mejoresiagratis.lumiai.core.torch.TorchController
import com.mejoresiagratis.lumiai.core.torch.TorchEvent
import com.mejoresiagratis.lumiai.core.torch.TorchState
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Experimentos del spike de ADR-002. Solo builds de prueba. */
enum class Experiment(val label: String) {
    SOS_TORCH("SOS · API de linterna"),
    SOS_CAMERA("SOS · sesión de cámara"),
    STROBE_TORCH("Estrobo 8 Hz · API de linterna"),
    STROBE_CAMERA("Estrobo 8 Hz · sesión de cámara"),
}

@HiltViewModel
class LabViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val torch: TorchController,
) : ViewModel() {

    val torchState: StateFlow<TorchState> = torch.state
    private val clock = java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.ROOT)

    private val _log = MutableStateFlow<List<String>>(emptyList())
    val log: StateFlow<List<String>> = _log.asStateFlow()

    private val _running = MutableStateFlow<Experiment?>(null)
    val running: StateFlow<Experiment?> = _running.asStateFlow()

    private var job: Job? = null

    init {
        viewModelScope.launch {
            torch.events.collect { e -> append(e) }
        }
    }

    private fun append(e: TorchEvent) {
        // Hora real del evento (atMs es elapsedRealtime): legible y comparable con vídeos y capturas.
        val wall = System.currentTimeMillis() - (SystemClock.elapsedRealtime() - e.atMs)
        val line = clock.format(java.util.Date(wall)) + "  " + e.text
        Log.i("LumiLab", line)
        _log.update { (it + line).takeLast(300) }
    }

    fun continuous() = torch.toggle(100)

    fun start(exp: Experiment) {
        stop()
        _running.value = exp
        torch.note("▶ ${exp.label}")
        val pattern = when (exp) {
            Experiment.SOS_TORCH, Experiment.SOS_CAMERA -> FlashPattern.sos(200)
            Experiment.STROBE_TORCH, Experiment.STROBE_CAMERA -> FlashPattern.strobe(8f, 0.5f)
        }
        job = viewModelScope.launch {
            try {
                when (exp) {
                    Experiment.SOS_TORCH, Experiment.STROBE_TORCH ->
                        PatternPlayer.play(pattern, repeat = true) { on -> if (on) torch.on(100) else torch.off() }
                    Experiment.SOS_CAMERA, Experiment.STROBE_CAMERA -> {
                        val flash = CameraSessionFlash(context) { torch.note(it) }
                        try {
                            flash.open()
                            PatternPlayer.play(pattern, repeat = true) { on -> flash.set(on) }
                        } finally {
                            flash.close()
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                torch.note("Error en ${exp.label}: ${e.javaClass.simpleName} ${e.message ?: ""}")
            } finally {
                _running.value = null
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        if (_running.value != null) torch.note("■ Parado")
    }

    fun mark(text: String) = torch.note("✎ $text")

    fun clear() { _log.value = emptyList() }

    override fun onCleared() {
        stop()
        super.onCleared()
    }
}
