# LumiAI v2 — plan maestro (desde cero)

Fecha: 18-dic-2026 · Estado: **propuesta pendiente de aprobación del propietario**
Entregable visual (5 propuestas de interfaz + plan): ver artefacto publicado y `mockups/`.

## 0. Resumen ejecutivo

1. **Mismo repo (público), mismo paquete y mismo Firebase**, con la app actual en la rama `v1` y la nueva en `v2`, independientes. Ver [ADR-001](adr/ADR-001-repo-y-paquete.md).
2. **MVP 1.0 mínimo y "limpio para Play"**: linterna (on/off + intensidad), luz de pantalla, SOS, Quick Settings tile y widget. **Sin micrófono, sin cuentas, sin servicio en primer plano** → cero declaraciones sensibles en Play Console.
3. **Samsung (S26 Ultra / One UI 8.5)**: no peleamos contra la notificación/tarjeta del sistema; nos apoyamos en ella. Linterna continua **sin notificación propia** y sincronizada por `TorchCallback`. Validado con un *spike* en el S26 antes de escribir la UI. Ver [ADR-002](adr/ADR-002-samsung-linterna.md).
4. **Freemium sin login**: **Pro para siempre 2,99 €** (`INAPP`), que quita todos los anuncios; o **modos Pro 5 minutos** con **una tanda de 3 anuncios recompensados seguidos en un solo toque** (los anuncios siguen). Banner cada 3 tarjetas y en las vistas de modo + intersticial con límite de frecuencia. UMP para consentimiento.
5. **Interfaz decidida**: principal en una columna (linterna fija arriba, una tarjeta por modo, banner cada 3 tarjetas) y una vista por modo con el estilo del orbe. Especificación en [MODOS.md](MODOS.md).
6. **Material 3 Expressive** real (Compose Material3 1.5 estable: `MaterialExpressiveTheme`, ButtonGroup, FloatingToolbar, formas y movimiento expresivo).
7. **Roadmap por actualizaciones** cada 2–3 semanas añadiendo un tipo de luz por versión (Estrobo → Morse → Baliza → Color en Pantalla → Letrero LED → Música → Alerta sonora).
8. **Equipo por departamentos** con memoria en el repo (`AGENTS.md`, `HANDOFF.md`, ADRs) para que Claude, ChatGPT/Codex o Grok continúen igual.

## 1. Auditoría del repo original (qué NO repetir)

| # | Problema encontrado | Evidencia | Cómo se evita en v2 |
|---|---|---|---|
| 1 | Notificación duplicada y parpadeante en Samsung | `TorchService` arranca un FGS con notificación propia para TODO, incluido continuo; memo 13/14-ago (experimento `pulseOff` revertido) | Continuo sin FGS ni notificación propia; patrones solo con la app visible en MVP; spike S26 obligatorio (ADR-002) |
| 2 | Cuentas Firebase obligatorias para desbloquear | Auth + Firestore + App Check; borrado de cuenta remoto **aparcado** (PR #5, plan Spark) | Sin cuentas en MVP. Si no hay creación de cuenta, Play no exige borrado de cuenta y la ficha de seguridad de datos es mínima |
| 3 | Modelo de acceso cambiante y confuso | 4 tiers (BASIC/PRO/ADVANCED/AI), reglas cambiadas varias veces, suscripción + temporal + login | 2 estados: **Gratis** / **Pro** (permanente o temporal). Matriz única en `core:entitlements`, con tests |
| 4 | Suscripción en vez de pago único | `SubscriptionViewModel`, `SubscriptionModels` | Producto único `pro_lifetime` (INAPP, no consumible) |
| 5 | Permisos sensibles desde el principio | `RECORD_AUDIO`, `FOREGROUND_SERVICE_MICROPHONE`, `USE_FULL_SCREEN_INTENT`, FGS `specialUse` | MVP: solo `INTERNET`, `ACCESS_NETWORK_STATE` (+ AD_ID del SDK). Micrófono llega en versiones posteriores, cada uno con su declaración |
| 6 | Pantallas gigantes | `SettingsScreen.kt` 1.501 líneas, `BeamHubScreen.kt` 1.036, `ScreenLight.kt` 884 | Multi-módulo por feature, pantallas < 300 líneas, componentes en `core:designsystem` |
| 7 | Orientación fija vertical | `screenOrientation="portrait"`; apaisado hecho y revertido | Con target 36, Android 16 ignora el bloqueo en pantallas ≥600dp: diseño adaptativo desde el día 1 (WindowSizeClass) |
| 8 | Parches de toolchain | `-Xskip-metadata-version-check`, Haze `removeFirst` rechazado por Play, libs viejas (core-ktx 1.13, lifecycle 2.8, navigation 2.8) con BOM 2026.06 | Catálogo de versiones al día + Renovate/Dependabot + ADR de toolchain; sin flags de compilador "de red" |
| 9 | Repo **público** con material sensible | `google-services.json`, keystore debug, IDs AdMob reales, huellas SHA-1 en el memo, `.patch` y `.kotlin/` versionados | Repo privado, secretos solo en GitHub Secrets, `.gitignore` estricto, `secrets-gradle-plugin` |
| 10 | Ciclo de build a ciegas | El agente no podía compilar ("el sandbox NO compila"); memo de fallos de 1.760 líneas | Contenedor con JDK + Android SDK + emulador para agentes; CI con tests, lint, Detekt, Compose screenshot tests y Baseline Profile |
| 11 | Sin puntos de acceso rápidos | No hay `TileService`, widget ni App Shortcuts | Tile + widget Glance + shortcuts en MVP (la competencia los tiene) |
| 12 | Solo anuncios recompensados | `RewardedAdController`; sin banner ni intersticial | Capa `core:ads` con banner, intersticial y recompensado tras UMP, con IDs de prueba en debug |
| 13 | Parches de estado ("arranque en frío fuerza Continuo", contador reiniciado por versión) | memo 13-ago, lección #48 | Estado derivado en un único `TorchArbiter` y reglas puras testeadas |
| 14 | README desactualizado | Dice Kotlin 2.0.21 / target 34 / "Fase 0" | `HANDOFF.md` y `README` actualizados por regla en cada PR |

Lo que **sí** se reaprovecha: reglas de dominio y sus tests (Morse, `SelfOffWindow`, `FlashEngine`, `BeatDetector`, catálogo de sonidos), el memo de lecciones (resumido a `docs/LESSONS.md`), el flujo maqueta → aprobación → código, y la disciplina de QA en S26.

## 2. Competencia y aprendizajes

Patrones comunes en las linternas más instaladas (Tiny Flashlight, Flashlight HD LED, Color Flashlight, Torch Ultimate, Icon Torch, apps de widget de un toque):

- **Encender en 1 gesto**: widget 1x1, tile de ajustes rápidos, icono que enciende sin UI, notificación persistente con botón (Tiny Flashlight).
- **Pocos permisos** como argumento de venta ("sin permisos extra", "sin servicios en segundo plano") — reseñas castigan permisos injustificados.
- **Pantalla como luz** (blanca, cálida, colores) + SOS/estrobo, a menudo SOS solo en pantalla.
- **Monetización**: gratis con anuncios + **Pro sin anuncios por pago único** (2,99–4,99 USD típico). Pocas usan suscripción.
- **Peso pequeño** (< 5 MB) y arranque instantáneo.

Diferenciadores para LumiAI v2: diseño M3 Expressive cuidado (la mayoría son feas), intensidad real (API 33+) con dial, integración nativa con Samsung (sin notificación duplicada), accesibilidad (TalkBack, contraste), y modos "inteligentes" posteriores (música, alerta sonora) que casi nadie hace bien.

### Samsung One UI: qué pasa realmente

- Samsung muestra **su propia** notificación de sistema "Linterna encendida · Desactivar" cuando cualquier app enciende el LED con la API de linterna; en **One UI 8.5** además aparece una **tarjeta en la Now Bar** que permite apagarla desde la pantalla de bloqueo. Es de SystemUI: ninguna app puede ocultarla.
- La competencia "lo tiene resuelto" porque **no añade una segunda notificación**: en modo continuo enciende el LED y deja que Samsung muestre la suya. La app original sí añadía la suya (FGS obligatorio), de ahí la duplicidad.
- El parpadeo en patrones (SOS/estrobo) ocurre porque cada apagado real dispara la tarjeta del sistema. Opciones a medir en el spike: (a) aceptar; (b) patrones vía sesión de cámara `CameraCaptureSession` con `FLASH_MODE_TORCH` (requiere permiso CAMERA y muestra el punto verde de privacidad, pero puede no disparar la tarjeta de linterna); (c) patrones solo con app visible.
- El spike (ADR-002) decide con datos en el S26 Ultra.

## 3. Arquitectura técnica

- **Lenguaje/UI**: Kotlin 2.x, Jetpack Compose (BOM más reciente), **Material3 1.5** con `MaterialExpressiveTheme`, `MotionScheme.expressive()`, ButtonGroup, FloatingToolbar, `MaterialShapes` (experimental, aislado en `core:designsystem`). Color dinámico + paleta de marca (material-kolor).
- **Navegación**: Navigation 3 (o Navigation Compose 2.9 si N3 no encaja; decidir en ADR-003).
- **DI**: Hilt. **Persistencia**: DataStore (Proto). **Async**: Coroutines/Flow.
- **Módulos**: `app`, `core:designsystem`, `core:torch` (único dueño del LED), `core:screenlight`, `core:ads`, `core:billing`, `core:entitlements`, `core:data`, `core:analytics`, `feature:home`, `feature:screen`, `feature:paywall`, `feature:settings`, `widget` (Glance), `tile`.
- **Accesos rápidos**: `TileService` (estado vía `TorchCallback`), widget Glance, App Shortcuts, intención de asistente ("enciende la linterna" ya lo hace el sistema; nosotros exponemos shortcut).
- **Calidad**: tests JVM de dominio, Robolectric para Compose, **Compose Preview Screenshot Testing**, Macrobenchmark + **Baseline Profile**, Detekt + ktlint, Android Lint como gate, Crashlytics.
- **Observabilidad**: Firebase Crashlytics + Analytics (solo tras consentimiento), Remote Config para frecuencia de anuncios y duración del Pro temporal.
- **Play**: In-App Review, In-App Updates, Play Integrity (fase 2, para validar compras), 16 KB page size verificado en CI.
- **Build/CI**: GitHub Actions (tests, lint, detekt, screenshot, AAB firmado), **gradle-play-publisher** a pista interna con cuenta de servicio. Versionado automático (`versionCode` desde el número de run).

## 4. Monetización

| Producto | Qué da | Notas de política |
|---|---|---|
| Gratis | Linterna, intensidad, pantalla blanca/cálida, SOS, tile, widget | SOS siempre gratis (seguridad, reseñas) |
| Pro temporal | Solo los modos Pro durante **5 minutos** | Un toque reproduce **3 recompensados encadenados** (precarga del siguiente), divulgado antes; indicador "Anuncio N de 3"; recompensa entregada siempre; banners e intersticiales siguen; al acabar los modos vuelven a bloquearse |
| Pro para siempre | Todo Pro + **sin ningún anuncio** para siempre | `INAPP` no consumible `pro_lifetime` a **2,99 €**, reconocido y restaurado con `queryPurchasesAsync` |

Anuncios:
- **Banner adaptativo**: en la principal cada 3 tarjetas y abajo en cada vista de modo; nunca en luz a pantalla completa.
- **Intersticial** solo en pausas naturales (al salir de un modo Pro o volver de Ajustes), máximo 1 cada 3 min y nunca en la primera sesión ni justo al abrir. El vídeo intersticial puede tener botón de saltar según el anunciante: la app no puede forzarlo; lo "bloqueante hasta el final" es el **recompensado**.
- **App Open**: no en MVP (choca con "encender rápido").
- **UMP** (GDPR/UK + estados de EE. UU.) antes de cargar nada; botón "Opciones de privacidad" en Ajustes. `app-ads.txt` en el dominio del desarrollador.
- Pro para siempre elimina banners, intersticiales y recompensados. El Pro temporal no quita anuncios.
- Nº de vídeos y minutos configurables por Remote Config; medir abandono a mitad de tanda.
- Color de acento del tema elegible en Ajustes desde la 1.0 (Ámbar y Dinámico gratis, resto con Pro para siempre).

## 5. Requisitos de Google Play (checklist MVP)

- [ ] `targetSdk 36` (obligatorio para apps nuevas y actualizaciones desde 31-ago-2026); `compileSdk` último.
- [ ] Soporte 16 KB page size (dependencias nativas verificadas).
- [ ] Pantallas grandes: sin bloqueo de orientación, layouts adaptativos.
- [ ] Política de privacidad pública (URL en ficha y dentro de la app).
- [ ] Formulario **Seguridad de los datos**: AdMob (ID de publicidad, diagnósticos), Crashlytics, Analytics.
- [ ] Declaración "Contiene anuncios" y de **ID de publicidad**.
- [ ] Clasificación de contenido (IARC). Público objetivo **13+/adultos** (evitar política de Familias).
- [ ] Acceso a la app: no requiere login (nada que declarar).
- [ ] Sin FGS en MVP → sin declaración de servicios en primer plano. Cuando llegue Música/Alerta: FGS `microphone` + vídeo demostrativo.
- [ ] Billing: producto creado, cuentas de licencia para pruebas, compra/restauración probadas en pista interna.
- [ ] Ficha: icono 512, gráfico 1024×500, capturas teléfono + tablet, descripción ES/EN.
- [ ] **Pruebas cerradas**: si la cuenta personal es posterior al 13-nov-2023, 12 testers opt-in **14 días seguidos** antes de pedir producción. Reclutar 15–20 para margen.
- [ ] Contacto de desarrollador y verificación de cuenta al día.

## 6. Roadmap

| Versión | Contenido | Permisos nuevos | Duración |
|---|---|---|---|
| S0 spike | Prueba de linterna en S26 (ADR-002), esqueleto, CI | — | 1 semana |
| 1.0 MVP | Linterna + intensidad, luz de pantalla, SOS, tile, widget, banner, recompensado, Pro de por vida, UMP | — | 3–4 semanas + 14 días de prueba cerrada |
| 1.1 | Estrobo con frecuencia + temporizador de apagado | — | 2 semanas |
| 1.2 | Morse por texto | — | 2 semanas |
| 1.3 | Baliza (patrones en segundo plano si el spike lo permite) | FGS `specialUse` (con declaración) | 2 semanas |
| 1.4 | Pestaña Color en Pantalla (antigua Lámpara de color: colores y efectos) | — | 2 semanas |
| 1.5 | Letrero LED | — | 2 semanas |
| 1.6 | Música (flash al ritmo) | `RECORD_AUDIO`, FGS `microphone` | 3 semanas |
| 1.7 | Alerta sonora (YAMNet en dispositivo) | Notificaciones, pantalla completa opcional | 4 semanas |
| 2.0 | Wear OS / widgets avanzados / atajos de Samsung Routines | — | — |

Cada versión: notas de novedades, capturas nuevas, experimento de ficha (Store listing experiments) y respuesta a reseñas.

## 7. QA Samsung (S26 Ultra) — matriz mínima por versión

Encender/apagar desde app, tile propio, tile de Samsung, widget, Now Bar y notificación del sistema; app en segundo plano, cerrada desde Recientes y con pantalla bloqueada; cámara abierta por otra app; batería baja/ahorro; intensidad mínima/máxima; TalkBack; tema claro/oscuro; tablet/plegable o emulador ≥600dp. Además un Pixel (emulador o físico) en cada release.

## 8. Preguntas abiertas para el propietario

Decidido el 18-dic-2026: paquete reutilizado, mismo repo público y Firebase, interfaz 3 en una columna con estilo 1, 2,99 € de por vida, 5 min por una tanda de 3 anuncios en un toque, Pantalla y Lámpara fusionadas, acento de tema elegible. La build actual está subida a prueba cerrada pero sin testers aún.

1. ¿La cuenta de desarrollador es personal y posterior a nov-2023 (aplica 12 testers/14 días)? Recomendado: empezar ya la prueba cerrada con la build actual.
2. Dominio para política de privacidad y `app-ads.txt`.
