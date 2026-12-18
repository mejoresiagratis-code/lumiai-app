package com.mejoresiagratis.lumiai.core.torch

/** Estado del LED tal como lo informa el SISTEMA (TorchCallback), no como lo pedimos. */
data class TorchState(
    val hasFlash: Boolean = true,
    val available: Boolean = true,
    val isOn: Boolean = false,
    /** Nivel actual 1..maxLevel. Con maxLevel == 1 el móvil no admite intensidad. */
    val level: Int = 1,
    val maxLevel: Int = 1,
    val failure: TorchFailure? = null,
) {
    val supportsStrength: Boolean get() = maxLevel > 1
}

enum class TorchFailure { NO_FLASH, BUSY, DISABLED, PERMISSION, UNAVAILABLE }

class TorchException(val failure: TorchFailure, cause: Throwable? = null) :
    Exception(failure.name, cause)

/** Entrada del registro del laboratorio: quién hizo qué y cuándo. */
data class TorchEvent(val atMs: Long, val source: Source, val text: String) {
    enum class Source { APP, SYSTEM }
}
