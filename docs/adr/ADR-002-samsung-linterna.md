# ADR-002 — Control de linterna y notificaciones en Samsung One UI

Estado: **aceptado** (spike S26 Ultra hecho, 18-dic-2026) · Fecha: 18-dic-2026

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

## Resultados del spike — S26 Ultra, 18-dic-2026 (parcial, capturas del laboratorio)
| # | Prueba | Resultado |
|---|---|---|
| — | Respuesta del sistema a la API de linterna | `TorchCallback` confirma cada encendido/apagado en ≤ 10 ms (mismo centisegundo en el registro). |
| 6 | SOS vía API de linterna | Pulsos cortos de ~200 ms y pausas de ~200/600 ms, regulares. |
| 7 | Estrobo 8 Hz vía API de linterna | Ciclo de ~70 ms estable durante toda la prueba; el LED sigue la frecuencia. |
| 8/9 | SOS y estrobo vía sesión de cámara | La sesión abre en ~250 ms; el LED parpadea bien; aparece el punto verde de cámara; **la notificación de Samsung no parpadea**. El sistema marca la linterna como "no disponible (cámara en uso)" mientras dura. |
| — | Parpadeo de notificación | **Con la API de linterna la notificación/tarjeta de Samsung parpadea** en SOS y estrobo (el problema de v1). Con sesión de cámara, no. |
| 1–5 | Segundo plano, Recientes, "Desactivar", tiles | Todo correcto. |
| 11 | Cámara de Samsung abierta con la linterna encendida en segundo plano | La linterna se apaga, la app lo refleja y no falla. |
| 10 | Intensidad | Pendiente. |

**Conclusión:** continuo por API de linterna sin servicio ni notificación propia queda validado. Para patrones, la sesión de cámara elimina el parpadeo a cambio del permiso de cámara y el punto verde; decisión del propietario.

## Decisión final (propietario, 18-dic-2026)
- Continuo: API de linterna (`setTorchMode` / `turnOnTorchWithStrengthLevel`) en todas las marcas, sin FGS ni notificación propia.
- Patrones (SOS, estrobo, morse…): **sesión de cámara solo en Samsung** (`Build.MANUFACTURER == "samsung"`), API de linterna en el resto.
- Permiso `CAMERA` en el manifiesto de release; se pide solo en Samsung al abrir por primera vez un modo con patrón, con explicación previa (sin cámara, el patrón cae a la API de linterna). Declarar el uso en la ficha de Play y en la política de privacidad (no se captura ni guarda imagen).
