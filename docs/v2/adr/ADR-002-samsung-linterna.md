# ADR-002 — Control de linterna y notificaciones en Samsung One UI

Estado: **propuesto, pendiente de spike en S26 Ultra** · Fecha: 18-dic-2026

## Contexto
- One UI muestra una notificación del sistema "Linterna encendida · Desactivar" y, en One UI 8.5, una tarjeta en la Now Bar cuando el LED se enciende por la API de linterna. Es de SystemUI y no se puede ocultar.
- La app original además publicaba su propia notificación de servicio en primer plano → dos notificaciones; y los patrones (SOS, estrobo) hacían parpadear la del sistema.
- `setTorchMode` mantiene la linterna mientras viva el proceso que la encendió; si el proceso muere, CameraService la apaga.

## Decisión propuesta
1. **Un único dueño del LED** (`TorchArbiter` en `core:torch`), con estado derivado de `CameraManager.TorchCallback` (incluye apagados desde Samsung, tile del sistema u otras apps).
2. **Continuo sin servicio en primer plano y sin notificación propia**. La notificación/tarjeta de Samsung es el control de apagado en segundo plano. En otros fabricantes, la misma regla (Android de stock no muestra nada: nuestro tile y widget cubren el apagado).
3. **Patrones solo con la app visible en 1.0** (pantalla encendida, `keepScreenOn`). En 1.3 se decide FGS `specialUse` según el spike.
4. Intensidad con `turnOnTorchWithStrengthLevel` (API 33+), sin "apagados simulados".

## Spike (S0) — medir en S26 Ultra y en un Pixel
| Prueba | Medir |
|---|---|
| Continuo + app a segundo plano 30 min | ¿Sigue encendida? ¿Una sola notificación/tarjeta? |
| Continuo + quitar de Recientes | ¿Se apaga? (esperado: sí si muere el proceso) |
| "Desactivar" de Samsung / Now Bar | Nuestra UI, tile y widget se sincronizan en < 300 ms |
| SOS/estrobo vía `setTorchMode` | Parpadeo de la tarjeta del sistema (vídeo) |
| SOS/estrobo vía `CameraCaptureSession` + `FLASH_MODE_TORCH` | ¿Aparece la tarjeta? ¿punto verde? latencia y precisión de pulsos |
| Tile propio + tile Samsung a la vez | Estados coherentes |
| Cámara abierta por otra app | Error tipado y recuperación |

Resultado: tabla en este ADR + vídeos en el issue del spike. Si (b) elimina el parpadeo sin coste grave, se adopta para patrones a partir de 1.1.
