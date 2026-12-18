# HANDOFF — estado vivo de LumiAI v2

Última actualización: 18-dic-2026 · Por: Producto (coordinador)

## Estado
- Plan maestro (`PLAN.md`) con decisiones del propietario del 18-dic: ADR-001 aceptado (mismo repo/paquete, ramas v1/v2), interfaz elegida y vistas de cada modo (`MODOS.md`, `mockups/`), monetización 2,99 € / 5 min por una tanda de 3 anuncios en un toque; Pantalla y Lámpara de color fusionadas; acento de tema elegible.
- ADR-002 (Samsung) propuesto, pendiente del spike.

## Código (rama `v2`)
- Esqueleto compilando en CI (workflow `LumiAI v2 build`, run verde 18-dic-2026): `:app`, `:core:designsystem`, `:core:torch`.
- Toolchain: AGP 9.1.1 (Kotlin integrado), Gradle 9.3.1, Kotlin 2.2.10, KSP 2.3.6, Hilt 2.59.2, compileSdk 37, targetSdk 36, BOM 2026.11.01 (Material3 1.5.0 Expressive).
- APK de laboratorio: artefacto `lumiai-v2-lab-N` de cada run (id `com.mejoresiagratis.lumiai.v2dev`, convive con la app de Play).
- Rama `v1` = main congelado (b999318). El tag `v1-final` no se pudo subir desde el entorno de Claude.

## 1.0 (18-dic-2026)
- Hecho en `v2`: Pantalla (Blanca), SOS, Estrobo (primer modo Pro), widget, accesos directos, tile; Pro para siempre `pro_lifetime` (Billing 9); tanda de 3 recompensados → 5 min de Pro; AdMob con UMP, banners e intersticial; acentos Pro; AAB firmado en CI.
- Patrones: sesión de cámara solo en Samsung (ADR-002 aceptado).
- Pendiente del propietario: `docs/play/CHECKLIST-1.0.md` (bloques AdMob, producto en Play, URL de privacidad, prueba cerrada). Prueba manual: `docs/qa/prueba-1.0.md`.

## Pack gráfico (18-dic-2026)
- Icono adaptativo nuevo (orbe con lente, monocromo), splash, tile/widget con glifo de linterna, glifos de modos e imágenes de Play (icono 512, gráfico destacado, 8 capturas ES) en `docs/play/assets/` (ver su README). Generador: `tools/brand/`.

## Siguiente paso
1. Propietario: arrancar la prueba cerrada con la build actual; confirmar tipo de cuenta y dominio para privacidad/app-ads.txt.
2. QA Samsung: ejecutar la prueba de `docs/qa/spike-s26.md` con el APK de laboratorio y anotar resultados en ADR-002.

## Bloqueos
- Ninguno técnico. Ninguno de producto.
