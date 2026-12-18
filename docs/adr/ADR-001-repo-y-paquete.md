# ADR-001 — Repositorio, ramas y paquete de LumiAI v2

Estado: **aceptado** (18-dic-2026, decisión del propietario)

## Decisión
- **Mismo repo** `mejoresiagratis-code/lumiai-app`, que sigue **público** (los repos privados exigen plan de pago).
- **Mismo paquete** `com.mejoresiagratis.lumiai`, misma ficha de Play, mismo proyecto Firebase y `google-services.json`, misma cuenta AdMob.
- **Ramas independientes**: `v1` (app actual, etiqueta `v1-final` en su última versión) y `v2` (app nueva desde cero). `main` apunta a v1 hasta que el propietario apruebe pasar v2 a `main`.
- **versionCode monótono global** generado por CI (contador que solo sube, común a ambas ramas). Volver a v1 tras publicar v2 = recompilar v1 con el siguiente número; Play lo acepta como actualización.

## Consecuencias
- Repo público: claves de firma, contraseñas y cualquier secreto nuevo solo en GitHub Secrets. Restringir la API key de Firebase por paquete y SHA-1 en Google Cloud y mantener App Check si se usa Firebase.
- La v2 empieza con un árbol limpio en `v2` (sin el código de v1) para no arrastrar dependencias.
- La prueba cerrada puede arrancar ya con la build v1; los testers recibirán v2 como actualización.
