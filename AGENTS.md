# AGENTS.md — instrucciones para cualquier agente (Claude, ChatGPT/Codex, Grok, humanos)

> Plantilla para la raíz del repo `lumiai-v2`. Es la fuente única de verdad del proceso.
> `CLAUDE.md` y cualquier otro fichero de herramienta solo apuntan aquí.

## Antes de empezar (siempre)
1. Lee `HANDOFF.md` (estado actual, siguiente paso, bloqueos).
2. Lee el fichero de tu departamento en `docs/team/` y los ADR que toque tu tarea.
3. Busca tu tarea en GitHub Issues (etiqueta `dept:*`). Si no existe, créala antes de trabajar.

## Al terminar (siempre)
1. Actualiza `HANDOFF.md`: qué hiciste, enlaces (PR, run de CI, artefacto), siguiente paso, bloqueos.
2. Si tomaste una decisión con alternativas, escribe un ADR en `docs/adr/`.
3. Si un build/CI falló, añade la lección a `docs/LESSONS.md` (máx. 5 líneas).

## Reglas de trabajo
- Rama por tarea: `dept/<departamento>/<issue>-<slug>` (o la que imponga tu herramienta). PR en borrador a `main`.
- Nunca push directo a `main`. Nunca secretos en el repo.
- CI verde (tests, lint, detekt, screenshots) antes de pedir revisión.
- QA en Samsung S26 Ultra lo hace el propietario; adjunta APK y checklist de `docs/team/qa-samsung.md`.
- Idioma: docs y commits en español; código e identificadores en inglés.
- Un solo módulo toca el LED: `core:torch`. Un solo módulo decide acceso: `core:entitlements`.
- Nada de micrófono, cuentas o servicios en primer plano fuera de la versión del roadmap que los introduce.
- Cada string en `values/` (EN) y `values-es/` (ES).

## Mapa
- `docs/PLAN.md` — plan maestro y roadmap · `docs/MODOS.md` — vistas y opciones de cada modo
- `docs/adr/` — decisiones
- `docs/team/` — departamentos (rol, entradas, salidas, definición de hecho)
- `docs/LESSONS.md` — lecciones heredadas de v1 y nuevas
- `HANDOFF.md` — estado vivo
