package com.mejoresiagratis.lumiai.core.torch

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class Camera2TorchController @Inject constructor(
    @ApplicationContext private val context: Context,
) : TorchController {

    private val manager = context.getSystemService(CameraManager::class.java)
    private val hasFlash = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
    private val cameraId: String? = runCatching { findFlashCamera() }.getOrNull()
    private val maxLevel: Int = runCatching { readMaxLevel() }.getOrDefault(1)

    private val _state = MutableStateFlow(
        TorchState(hasFlash = hasFlash && cameraId != null, maxLevel = maxLevel, level = maxLevel)
    )
    override val state: StateFlow<TorchState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<TorchEvent>(replay = 300, extraBufferCapacity = 64)
    override val events: SharedFlow<TorchEvent> = _events.asSharedFlow()

    init {
        if (cameraId != null) {
            manager.registerTorchCallback(object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(id: String, enabled: Boolean) {
                    if (id != cameraId) return
                    _state.update { it.copy(isOn = enabled, available = true) }
                    log(TorchEvent.Source.SYSTEM, if (enabled) "Sistema: encendida" else "Sistema: apagada")
                }

                override fun onTorchModeUnavailable(id: String) {
                    if (id != cameraId) return
                    _state.update { it.copy(isOn = false, available = false) }
                    log(TorchEvent.Source.SYSTEM, "Sistema: linterna no disponible (cámara en uso)")
                }

                override fun onTorchStrengthLevelChanged(id: String, newStrengthLevel: Int) {
                    if (id != cameraId) return
                    _state.update { it.copy(level = newStrengthLevel) }
                    log(TorchEvent.Source.SYSTEM, "Sistema: intensidad $newStrengthLevel/$maxLevel")
                }
            }, Handler(Looper.getMainLooper()))
        }
        log(
            TorchEvent.Source.APP,
            "Dispositivo ${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), " +
                "flash=${cameraId ?: "no"}, niveles=$maxLevel"
        )
    }

    @Synchronized
    override fun on(level: Int) {
        val id = cameraId ?: return fail(TorchFailure.NO_FLASH, null)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxLevel > 1) {
                val device = LevelScale.toDevice(level, maxLevel)
                manager.turnOnTorchWithStrengthLevel(id, device)
                log(TorchEvent.Source.APP, "App: encender nivel $device/$maxLevel")
            } else {
                manager.setTorchMode(id, true)
                log(TorchEvent.Source.APP, "App: encender")
            }
            _state.update { it.copy(failure = null) }
        } catch (e: Exception) {
            fail(map(e), e)
        }
    }

    @Synchronized
    override fun off() {
        val id = cameraId ?: return
        try {
            manager.setTorchMode(id, false)
            log(TorchEvent.Source.APP, "App: apagar")
        } catch (e: Exception) {
            fail(map(e), e)
        }
    }

    override fun setLevel(level: Int) {
        val st = _state.value
        if (!st.isOn || maxLevel <= 1) return
        // Al arrastrar llegan decenas de eventos: solo se toca el LED si cambia el nivel real.
        if (LevelScale.toDevice(level, maxLevel) == st.level) return
        on(level)
    }

    override fun note(text: String) = log(TorchEvent.Source.APP, text)

    private fun fail(failure: TorchFailure, e: Throwable?) {
        _state.update { it.copy(failure = failure) }
        log(TorchEvent.Source.APP, "Error: $failure ${e?.message ?: ""}".trim())
    }

    private fun map(e: Exception): TorchFailure = when (e) {
        is SecurityException -> TorchFailure.PERMISSION
        is CameraAccessException -> when (e.reason) {
            CameraAccessException.CAMERA_IN_USE, CameraAccessException.MAX_CAMERAS_IN_USE -> TorchFailure.BUSY
            CameraAccessException.CAMERA_DISABLED -> TorchFailure.DISABLED
            else -> TorchFailure.UNAVAILABLE
        }
        else -> TorchFailure.UNAVAILABLE
    }

    private fun log(source: TorchEvent.Source, text: String) {
        _events.tryEmit(TorchEvent(SystemClock.elapsedRealtime(), source, text))
    }

    private fun findFlashCamera(): String? = manager.cameraIdList.firstOrNull { id ->
        val c = manager.getCameraCharacteristics(id)
        c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
            c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
    } ?: manager.cameraIdList.firstOrNull { id ->
        manager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
    }

    private fun readMaxLevel(): Int {
        val id = cameraId ?: return 1
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return 1
        return (manager.getCameraCharacteristics(id)
            .get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1).coerceAtLeast(1)
    }
}
