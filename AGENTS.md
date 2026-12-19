# AGENTS.md — instrucciones para cualquier agente (Claude, ChatGPT/Codex, Grok, humanos)

> Fuente única de verdad del proceso de LumiAI v2 (rama `v2` del repo `mejoresiagratis-code/lumiai-app`).
> `CLAUDE.md` y cualquier otro fichero de herramienta solo apuntan aquí.

## Antes de empezar (siempre)
1. Lee `HANDOFF.md` (estado actual, siguiente paso, bloqueos).
2. Lee el fichero de tu departamento en `docs/team/` y los ADR que toque tu tarea.
3. Busca tu tarea en GitHub Issues (etiqueta `dept:*`). Si no existe, créala antes de trabajar.
4. Si vas a cambiar algo que el propietario ya decidió (tabla de `HANDOFF.md`), pregúntale primero.

## Al terminar (siempre)
1. Actualiza `HANDOFF.md`: qué hiciste, enlaces (PR, run de CI, artefacto), siguiente paso, bloqueos.
2. Si tomaste una decisión con alternativas, escribe un ADR en `docs/adr/`.
3. Si un build/CI falló, añade la lección a `docs/LESSONS.md` (máx. 5 líneas).

## Reglas de trabajo
- El código de v2 vive en la rama `v2` (huérfana, sin historia de v1). `v1` es la app anterior congelada. No mezclar ramas.
- Trabaja en una rama desde `v2` y PR en borrador a `v2` (o push directo a `v2` si el propietario lo autorizó para tu sesión). Nunca push a `main` ni a `v1`.
- Nunca secretos en el repo (es público): firma y IDs privados van en GitHub Secrets/Variables.
- CI verde (tests, lint, APK, AAB) antes de dar algo por hecho. Si tu entorno no compila Android, empuja y lee el run.
- Toda prueba en móvil debe dejar rastro en el registro de diagnóstico (`TorchController.note`) para que el informe de la prueba guiada lo recoja.
- QA en Samsung S26 Ultra lo hace el propietario; adjunta APK y checklist de `docs/team/qa-samsung.md`.
- Idioma: docs y commits en español; código e identificadores en inglés.
- Un solo dueño del LED: `core:torch` (`TorchController`, `PatternRunner`). El acceso Pro lo decide solo `monetization/Entitlements` (`proModes`, `showAds`).
- Patrones en Samsung: sesión de cámara si hay permiso; en el resto, API de linterna (ADR-002). Los patrones solo corren con su vista visible.
- Nada de micrófono, cuentas o servicios en primer plano fuera de la versión del roadmap que los introduce.
- Cada string en `values/` (EN) y en TODOS los idiomas: `values-es`, `values-b+es+419` (solo lo que cambia frente a `es`), `values-pt` (Brasil), `values-fr`, `values-de`, `values-it`, `values-ru`, `values-hi`, `values-in` (indonesio). Lint falla si falta alguno (MissingTranslation). Los recuentos van en `<plurals>` (ruso: one/few/many/other) y se leen con `pluralStringResource`. Las etiquetas de los grupos de botones deben caber en 412 dp sin reducir la letra (ver `docs/i18n.md`). Si añades un idioma: carpeta `values-*`, `res/xml/locales_config.xml` y su JSON en `tools/brand/i18n/`.

## Mapa
- `docs/PLAN.md` — plan maestro y roadmap · `docs/MODOS.md` — vistas y opciones de cada modo
- `docs/adr/` — decisiones
- `docs/team/` — departamentos (rol, entradas, salidas, definición de hecho)
- `docs/LESSONS.md` — lecciones heredadas de v1 y nuevas
- `HANDOFF.md` — estado vivo y decisiones del propietario
- `docs/qa/` — prueba guiada/manual de la 1.0 y spike Samsung · `docs/play/` — checklist de Play, ficha, seguridad de datos · `docs/legal/` — política de privacidad
- `.github/workflows/v2-build.yml` — CI de v2
