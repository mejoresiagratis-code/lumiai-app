# Lecciones heredadas de LumiAI v1 (resumen)

Fuente completa: rama `v1`, `docs/build-failures-memo.md`. Añade aquí las nuevas (máx. 5 líneas cada una).

1. Strings: cada `R.string` en `values/` y `values-es/`; escapar apóstrofos en inglés (`\'`). Los tests leen recursos, nunca literales.
2. `getString` fuera de Compose necesita un `Context` explícito; en Compose usar `stringResource`, nunca `LocalContext.current.getString`.
3. Dependencias nuevas pueden traer metadata de un Kotlin más nuevo que el que soporta Hilt/KSP: subir toolchain de forma coordinada y con ADR.
4. Tests Robolectric con `@Config(application = Application::class)`; nunca la Application real con Hilt.
5. Estado de edición de un `TextField` local y síncrono; persistir al perder foco o con debounce.
6. `runCatching` se traga la cancelación: en corrutinas, relanzar `CancellationException`.
7. Servicios de micrófono: comprobar permiso ANTES de `startForeground`; `START_NOT_STICKY`.
8. Un flujo con varios colectores no sirve para "primera emisión" (lección #48): usar estado explícito.
9. Samsung: la notificación/tarjeta de linterna es del sistema; no duplicarla (ADR-002). Atenuar en vez de apagar difumina los patrones (revertido en v1).
10. IDs de notificación centralizados para evitar colisiones.
11. La importancia de un canal de notificación es inmutable: cambiarla exige un ID de canal nuevo.
12. Verificar el tipo real (`Flow` vs `StateFlow`) antes de usar `.value`.

## Material3 1.5.0 obliga a AGP 9.1 y compileSdk 37 (18-dic-2026)
Con AGP 8.12 falla `checkDebugAarMetadata`. AGP 9 trae Kotlin integrado: no aplicar `org.jetbrains.kotlin.android`,
KSP >= 2.3.6, Hilt >= 2.59.2, `buildFeatures.resValues = true` si se usa `resValue`. targetSdk puede seguir en 36.

## Vibración en Samsung (lab-11, 18-dic)
- `Vibrator.vibrate(effect)` sin atributos no vibró en el S26 (One UI la trata como respuesta táctil). Se usa `VibrationAttributes.USAGE_ALARM` (API 33+) o `AudioAttributes.USAGE_ALARM`.
- Los anuncios rewarded de AdMob no se pueden cerrar por código: en la tanda de 3 la persona cierra cada vídeo con la X y el siguiente arranca solo.
- La diferencia entre niveles de intensidad consecutivos (5 en el S26) es pequeña a simple vista; la prueba guiada alterna mínimo ↔ máximo sobre una pared.

## Build local y alarmas (1.1, 18-dic)
- Con `org.gradle.configuration-cache=true`, el `System.currentTimeMillis()` del versionCode se congelaba: builds locales seguidas salían con un versionCode menor (INSTALL_FAILED_VERSION_DOWNGRADE). Ahora es un `ValueSource` que se recalcula en cada build.
- `setAndAllowWhileIdle` es inexacta: Android la puede retrasar hasta el 75 % de la espera (5 min → 8 min 45 s en el emulador). El apagado automático salta al 55 % de lo que falta hasta quedar a menos de 30 s, sin pedir SCHEDULE_EXACT_ALARM.

## La release de Play se cerraba al arrancar (507807, 19-dic)
- play-services-ads trae WorkManager 2.7 / Room 2.2.5, cuyas reglas de consumidor no sirven con R8 en modo completo: R8 quitaba el constructor sin argumentos de `androidx.work.impl.WorkDatabase_Impl` y la app moría al iniciar WorkManager, antes de pintar nada. El APK de laboratorio (debug, sin minificar) no lo muestra: hay que probar siempre un release minificado.
- Arreglo: `-keep class * extends androidx.room.RoomDatabase { <init>(); }` en `app/proguard-rules.pro`. El CI comprueba en `mapping.txt` que `WorkDatabase_Impl.<init>()` sigue en el AAB y falla si no.
