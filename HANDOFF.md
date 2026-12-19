# HANDOFF — estado vivo de LumiAI v2

Última actualización: 19-dic-2026 13:30 (Madrid) · Por: Claude (roadmap 1.2: modo Morse, versión 2.1.0)
Lee esto entero antes de tocar nada. Después, `AGENTS.md`.

## En una frase
La **1.0 está programada y compila en verde** en la rama `v2` (APK de laboratorio + AAB firmado para Play). Falta que el propietario pruebe en su Samsung S26 Ultra con la **prueba guiada** y haga los pasos de Play/AdMob.

## Decisiones del propietario (Pablo) — no reabrir sin él
| Tema | Decisión |
|---|---|
| Repo | Mismo repo `mejoresiagratis-code/lumiai-app` (público, no se paga privado), mismo paquete `com.mejoresiagratis.lumiai`, mismo Firebase/google-services. |
| Ramas | `v1` = app anterior congelada (= main b999318). `v2` = app nueva desde 0. Independientes: se puede volver a v1. `versionCode` = minutos desde 2026-01-01 + 1000 (siempre sube). |
| Interfaz | Principal en UNA columna: linterna fija arriba, una tarjeta por modo, banner cada 3 tarjetas. Vistas de modo estilo "propuesta 1" (orbe/forma expresiva, oscuro cálido). Material 3 Expressive. |
| Botones | Grupos siempre en una sola línea o filas alineadas (pesos iguales), nunca saltos libres. |
| Pantalla + Lámpara de color | Fusionadas: modo Pantalla con pestañas Blanca (gratis) y Color (Pro, llega en 1.4). |
| Tema | Color de acento elegible. Ámbar y Dinámico gratis; Cian/Coral/Lima/Violeta con Pro para siempre. |
| Pro para siempre | `pro_lifetime`, pago único 2,99 €. Quita TODOS los anuncios para siempre. |
| Pro temporal | UNA tanda de 3 vídeos recompensados seguidos con UN toque → modos Pro 5 min. Los anuncios siguen. Luego se vuelven a bloquear. |
| Samsung (ADR-002, spike 18-dic) | Continuo por API de linterna, sin servicio en primer plano ni notificación propia. Patrones (SOS, estrobo…) por **sesión de cámara solo en Samsung** (la API hace parpadear la notificación de One UI); permiso CAMERA pedido solo ahí con explicación previa. |
| Logs | El propietario quiere registros copiables/descargables en un toque para pasarlos a la IA. |

## Qué hay en `v2` (código)
- Módulos: `:app`, `:core:designsystem` (tema, ExpressiveBlob, WavySlider, ConnectedChoice), `:core:torch` (Camera2TorchController = único dueño del LED, PatternRunner con ruta Samsung/cámara, FlashPattern, CameraSessionFlash).
- `app`: `MainActivity` (rutas enum: HOME, SETTINGS, LAB, SCREEN, SOS, STROBE, PRO, GUIDED), `ui/home`, `ui/screen` (Pantalla), `ui/sos`, `ui/strobe` (Pro), `ui/pattern` (PatternViewModel + permiso de cámara), `ui/pro`, `ui/settings`, `ui/lab` (laboratorio + prueba guiada, solo debug), `tile`, `widget` (RemoteViews), `monetization` (BillingRepository, Entitlements, MonetizationStore), `ads` (AdsManager con UMP/intersticial/tanda, BannerAd).
- Diagnóstico: todo (linterna, patrones, anuncios, compras, pasos de la prueba) va a `TorchController.note()`; el laboratorio lo muestra con hora real y lo copia.
- Toolchain: AGP 9.1.1 (Kotlin integrado), Gradle 9.3.1, Kotlin 2.2.10, KSP 2.3.6, Hilt 2.59.2, compileSdk 37, targetSdk 36, BOM 2026.11.01 (Material3 1.5.0), ads 25.2.0, UMP 4.0.0, Billing 9.1.0.
- IDs AdMob: debug = IDs de prueba de Google; release = app y recompensado reales (los de v1); banner/intersticial desde secretos `LUMI_ADMOB_BANNER` / `LUMI_ADMOB_INTERSTITIAL` (vacíos = no se piden).

## CI
- Workflow `.github/workflows/v2-build.yml` ("LumiAI v2 build"): push a `v2` → tests + lint + APK `lumiai-v2-lab-N` + AAB firmado `lumiai-v2-release-aab-N` (secretos de firma de v1, funcionan).
- Modo rápido en PRs (arreglos): solo APK lab y guarda de R8 (`minifyReleaseWithR8` + comprobación de `WorkDatabase_Impl.<init>()`), en dos trabajos en paralelo; sin tests, lint ni AAB firmado. Modo completo (tests + lint + APK + AAB firmado + guarda R8) en push a `v2` o lanzando el workflow a mano ("Run workflow") sobre cualquier rama.
- No se puede compilar en el contenedor de Claude (dl.google.com bloqueado): **toda verificación es por CI**. Mirar runs con `gh api repos/mejoresiagratis-code/lumiai-app/actions/runs?branch=v2`.
- Último verde: run 50477904148 (PR 16, arreglo R8). El CI también comprueba en `mapping.txt` que R8 no quita `WorkDatabase_Impl.<init>()`.
- `versionName` se sube a mano en `app/build.gradle.kts` en cada versión que va a Play (el `versionCode` sube solo). Es lo que ven los testers y Ajustes.

## Cómo prueba el propietario
1. Instala `lumiai-v2-lab-N` (se llama "LumiAI v2 lab", id `com.mejoresiagratis.lumiai.v2dev`, convive con la app de Play).
2. Principal → "Laboratorio Samsung" → **▶ Prueba guiada 1.0**: 19 pasos (desde el 18-dic se quitaron los que ya dieron verde y no dependen de Samsung: accesos directos, widget, Pantalla, SOS por pantalla, colores Pro, banners, accesos del icono); los medibles se hacen solos (latencias, ritmo de SOS/estrobo, Desactivar de Samsung, anuncios, Billing) y el resto son Sí/No con nota.
3. Al final: **Descargar** (Descargas/LumiAI-prueba-*.md), **Compartir** o **Copiar**. Ese informe es lo que hay que analizar.
- Guía manual equivalente: `docs/qa/prueba-1.0.md`. Spike Samsung: `docs/qa/spike-s26.md` (hecho, resultados en ADR-002).

## Resultado en el S26 Ultra (18-dic-2026 22:29, lab 507721, 19 pasos)
16 ✅ · 0 ❌ · 1 ⚠️ · 2 ℹ️. Linterna 13 ms, intensidad 5/5 niveles, SOS y estrobo por sesión de cámara con error medio 1-2 ms, sin parpadeo de Samsung, Desactivar detectado, tile OK, anuncios (UMP + intersticial + recompensado) cargan.
- A12 ⚠️ esperado: el lab es `.v2dev` instalado a mano, Billing conecta pero `pro_lifetime` solo existirá para el paquete de Play. Se valida con el AAB en prueba cerrada.
- M8/M9 ✅ verificados en la 2.ª pasada (22:33): tanda de 3 recompensados en 37 s → "5 min de Pro", estrobo Pro por sesión de cámara. Con Pro temporal se siguió mostrando intersticial, como está decidido.

## Roadmap 1.1 (18-dic-2026, rama `feat/1.1-estrobo-apagado`)
- **Apagado automático de la linterna** (Ajustes → Nunca/5/15/30 min): `autooff/AutoOff.kt`. Sin servicio en primer plano ni SCHEDULE_EXACT_ALARM: alarmas inexactas `setAndAllowWhileIdle` que saltan al 55 % de lo que falta hasta quedar a <30 s (ver LESSONS). Emulador: 5 min → apagada a los 4 min 50 s.
- **Estrobo**: preajustes Lento/Fiesta/Rápido/Máximo (2/5/10/15 Hz), duración del destello Corto/Medio/Largo (20/50/80 %), opciones guardadas en DataStore y aviso de fotosensibilidad la primera vez. Emulador: aviso solo una vez, opciones recordadas al volver.
- versionCode ahora es un `ValueSource` (la caché de configuración lo congelaba en builds locales).
- S26 con el APK 1.1 (507741): prueba guiada 16 ✅ 0 ❌; A12 ⚠️ igual que antes.

## Pack gráfico (18-dic-2026)
- Icono adaptativo nuevo (orbe con lente, monocromo), splash, tile/widget con glifo de linterna, glifos de modos e imágenes de Play (icono 512, gráfico destacado, 8 capturas ES) en `docs/play/assets/` (ver su README). Generador: `tools/brand/`.

## Idiomas (19-dic-2026)
- La app está en 10 idiomas, los mismos de la ficha de Play: en, es, es-419, pt-BR, fr, de, it, ru, hi, id. `locales_config.xml` los ofrece en el selector de idioma por app (Android 13+). Detalles y reglas en `docs/i18n.md`.
- Base: los textos de las capturas de Play (antes bloques `ui` de `tools/brand/i18n/*.json`, ahora eliminados). Las capturas salen ya de los `strings.xml` de la app; se comprobó que regeneran el mismo texto, salvo ru (Холодный → Холод, Тёплый → Тепло en Tono, para que quepan).
- Recuentos (estrobo Hz, minutos, vídeos/anuncios de la tanda) pasados a `<plurals>`.
- `ConnectedChoice` reduce la letra hasta 11 sp antes de cortar con elipsis (pantallas de 360 dp).

## Roadmap 1.2: Morse (19-dic-2026, versionName 2.1.0)
- **Modo Morse (Pro)** en `ui/morse/MorseScreen.kt`: mensaje (máx. 60 caracteres), vista previa ·/— al escribir, velocidad 5–25 ppm (estándar PARIS, unidad = 1200/ppm ms), fuente Flash/Pantalla/Ambos y "Repetir el mensaje" (sin repetir se emite una vez y se para solo). Opciones guardadas en DataStore. Etiqueta "Nuevo" en la principal.
- Codificador puro en `core:torch/MorseCode.kt` (ITU + letras con tilde + cirílico ruso; lo que no tiene código se salta y se avisa), con tests (`MorseCodeTest`: "SOS" en Morse = patrón SOS, PARIS = 50 unidades).
- `PatternRunner.start` y `PatternViewModel.start` aceptan `repeat` (antes siempre en bucle). Patrones en Samsung siguen por sesión de cámara (ADR-002).
- `Route` marca los modos Pro (`Route.pro`): el candado y el intersticial al volver valen para Estrobo y Morse sin listas aparte.
- **Ajustes muestra la versión real** leída del paquete instalado: `versionName (versionCode)`, p. ej. "Versión 2.1.0 (508050)"; en el lab, "2.1.0-lab (N)".
- Prueba guiada 1.2: solo pasos nuevos o de Samsung (A1, A5, A14 Morse medido, M10 sin parpadeo, A11, A13, M8, M11 Morse, M12 versión). Los ya verdes siguen en el código, filtrados por `CURRENT_STEPS`.
- Notas de versión para Play (en/es): `docs/play/release-notes.md`.

## Siguiente paso
1. **Propietario:** probar el APK lab 1.2 con la prueba guiada y subir el AAB 2.1.0 a prueba cerrada cuando termine la revisión de la 2.0.1. Pendiente: sustituir la política publicada (es la de v1) si no está hecho.
2. **Agente Android:** roadmap 1.3 (Baliza) según `docs/PLAN.md` §6.

## Bloqueos / pendientes del propietario
- Tipo de cuenta de Play (personal/empresa) y dominio para privacidad y `app-ads.txt`.
- Bloques AdMob de banner e intersticial (sin ellos la release solo muestra recompensados).
- ~~Producto `pro_lifetime`~~ creado y activo el 18-dic-2026 (2,99 € final en España; base 2,49 € sin IVA).
- Estado de comerciante a nivel de app (única declaración pendiente en Contenido de la app).
- La política publicada en mejoresiagratis.com/lumiai/privacy-policy.html es la de v1 (dice que no usa cámara y habla de suscripción); `app-ads.txt` da 404.
- Tag `v1-final` no se pudo subir desde el entorno de Claude (la rama `v1` basta).

## 2.0.1: la versión de Play se cerraba al arrancar (19-dic-2026)
- La 507807 (2.0.0-dev) aprobada en prueba cerrada se cerraba al abrir: R8 quitaba el constructor de `WorkDatabase_Impl` (WorkManager llega con play-services-ads). Arreglo con `-keep` en `app/proguard-rules.pro` (PR 16) y guarda en CI. Detalle en `docs/LESSONS.md`.
- `versionName` pasa a `2.0.1`. El APK de laboratorio no lo mostraba porque no se minifica: antes de subir a Play hay que probar un release minificado.
