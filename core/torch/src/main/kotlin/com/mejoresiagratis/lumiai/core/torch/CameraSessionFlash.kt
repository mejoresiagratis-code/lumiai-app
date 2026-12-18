package com.mejoresiagratis.lumiai.core.torch

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.os.Handler
import android.os.HandlerThread
import android.view.Surface
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * EXPERIMENTO del spike (ADR-002): controla el LED abriendo la cámara y cambiando FLASH_MODE en una
 * sesión de captura, en vez de usar la API de linterna. Hipótesis: así One UI no muestra/parpadea su
 * tarjeta de linterna en los patrones. Coste: permiso CAMERA y punto verde de privacidad.
 * Uso: open() → set(true/false) … → close(). Requiere permiso CAMERA concedido.
 */
class CameraSessionFlash(context: Context, private val log: (String) -> Unit) {
    private val manager = context.getSystemService(CameraManager::class.java)
    private var thread: HandlerThread? = null
    private var handler: Handler? = null
    private var device: CameraDevice? = null
    private var session: CameraCaptureSession? = null
    private var texture: SurfaceTexture? = null
    private var surface: Surface? = null

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    suspend fun open() {
        val id = manager.cameraIdList.first { id ->
            val c = manager.getCameraCharacteristics(id)
            c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                c.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        }
        val t = HandlerThread("lumi-camera-flash").also { it.start() }
        thread = t
        val h = Handler(t.looper)
        handler = h
        val dev = suspendCancellableCoroutine<CameraDevice> { cont ->
            manager.openCamera(id, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) { if (cont.isActive) cont.resume(camera) else camera.close() }
                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    log("Cámara: desconectada")
                    if (cont.isActive) cont.resumeWithException(IllegalStateException("desconectada"))
                }
                override fun onError(camera: CameraDevice, error: Int) {
                    camera.close()
                    log("Cámara: error $error")
                    if (cont.isActive) cont.resumeWithException(IllegalStateException("error $error"))
                }
            }, h)
        }
        device = dev
        val st = SurfaceTexture(0).apply { setDefaultBufferSize(320, 240) }
        texture = st
        val sf = Surface(st)
        surface = sf
        session = suspendCancellableCoroutine<CameraCaptureSession> { cont ->
            dev.createCaptureSession(listOf(sf), object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(s: CameraCaptureSession) { if (cont.isActive) cont.resume(s) }
                override fun onConfigureFailed(s: CameraCaptureSession) {
                    if (cont.isActive) cont.resumeWithException(IllegalStateException("sesión no configurada"))
                }
            }, h)
        }
        log("Cámara: sesión abierta (punto verde esperado)")
        set(false)
    }

    fun set(on: Boolean) {
        val dev = device ?: return
        val s = session ?: return
        val sf = surface ?: return
        val builder = dev.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW)
        builder.addTarget(sf)
        builder.set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
        builder.set(
            CaptureRequest.FLASH_MODE,
            if (on) CaptureRequest.FLASH_MODE_TORCH else CaptureRequest.FLASH_MODE_OFF
        )
        s.setRepeatingRequest(builder.build(), null, handler)
    }

    fun close() {
        runCatching { session?.stopRepeating() }
        runCatching { session?.close() }
        runCatching { device?.close() }
        runCatching { surface?.release() }
        runCatching { texture?.release() }
        thread?.quitSafely()
        session = null; device = null; surface = null; texture = null; thread = null; handler = null
        log("Cámara: sesión cerrada")
    }
}
