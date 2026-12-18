# LumiAI v2 · 1.0 — lo que hay que hacer en Play Console y AdMob

Estado del código: rama `v2`, CI "LumiAI v2 build". Cada push genera el APK de prueba y, con los secretos de firma, el **AAB firmado** (`lumiai-v2-release-aab-N`).

## 1. AdMob (cuenta de LumiAI, app `ca-app-pub-4452549520942931~7390634923`)
- [x] (18-dic, "Banner v2" y "Intersticial v2") Crear bloque **Banner** (adaptativo) y bloque **Intersticial**.
- [x] (18-dic) Puestos. Guardar sus IDs en GitHub → Settings → Secrets and variables → Actions → *Secrets*: `LUMI_ADMOB_BANNER`, `LUMI_ADMOB_INTERSTITIAL`. Sin ellos, la release solo muestra vídeos recompensados.
- [x] El bloque **Recompensado** ya existe (`…/3592393086`, el de v1).
- [x] (18-dic, inglés + español, con botón "No consentir") Mensaje de consentimiento GDPR en *Privacidad y mensajes* (UMP) publicado.
- [x] (18-dic) `app-ads.txt` en la raíz del dominio del desarrollador con: `google.com, pub-4452549520942931, DIRECT, f08c47fec0942fa0`

## 2. Play Console
- [x] (18-dic, base 2,49 € sin IVA = 2,99 € final en ES) Producto integrado **`pro_lifetime`**, tipo único (no consumible), **2,99 €**, activo.
- [x] (ya de v1: lista "Testers" en Licencia para testing) Cuentas de prueba de licencias para probar la compra sin cobro.
- [x] (18-dic) Política v2 publicada en https://mejoresiagratis.com/lumiai/privacy-policy.html (y -es.html), puesta en Play y en la variable de GitHub `LUMI_PRIVACY_URL`.
- [x] (18-dic) Seguridad de los datos v2 guardada según `data-safety.md` (sin cuentas; AdMob: ubicación aproximada, IDs de dispositivo, interacciones, fallos y diagnósticos; se comparten; publicidad, análisis y prevención de fraude). Pendiente de enviar a revisión.
- [ ] "Contiene anuncios": **Sí**. ID de publicidad: **Sí, para publicidad** (el SDK de anuncios añade el permiso `AD_ID`).
- [~] (18-dic) Público objetivo cambiado a **13+** (13-15, 16-17, 18+), guardado. Revisar el cuestionario IARC antes de enviar.
- [x] (18-dic) Estado de comerciante a nivel de app: sí, sin URL de términos.
- [ ] Acceso a la app: sin restricciones (no hay login).
- [ ] Permiso de cámara: no es "sensible" en Play, pero se explica en la ficha y en la política (solo Samsung, solo flash).
- [ ] Ficha ES/EN: `listing.md`. Capturas desde el APK de prueba.
- [~] (18-dic) AAB 507807 (2.0.0-dev, CI run 16) subido a prueba cerrada Alpha como **borrador**, con notas ES/EN. Avisos: deja de admitir 1.343 dispositivos (minSdk 26) y no lleva símbolos nativos. Falta enviarlo a revisión con el OK de Pablo. Si la cuenta es personal y posterior al 13-nov-2023: **12 testers opt-in durante 14 días seguidos** antes de pedir producción.

## 3. Volver a v1
La rama `v1` sigue intacta. Cualquier build de v1 o v2 lleva un `versionCode` mayor que la anterior (minutos desde 2026), así que se puede subir una u otra a la misma ficha sin chocar.
