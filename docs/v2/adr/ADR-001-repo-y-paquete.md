# ADR-001 — Repositorio, rama y paquete de LumiAI v2

Estado: **propuesto** · Fecha: 18-dic-2026

## Contexto
El repo actual (`mejoresiagratis-code/lumiai-app`) es **público**, contiene `google-services.json`, keystore de debug, IDs reales de AdMob y huellas SHA-1 en la documentación, y arrastra 86 versiones de parches. La v2 se construye desde cero con otra arquitectura (multi-módulo, sin cuentas, sin FGS en MVP).

## Opciones
| Opción | A favor | En contra |
|---|---|---|
| A. Rama `v2` en el repo actual | Cero configuración | Mezcla historia, sigue público, CI y docs viejos interfieren |
| B. **Repo nuevo privado `lumiai-v2`** | Historia limpia, privado, CI y `AGENTS.md` desde el commit 1, el original queda como referencia | Hay que copiar secretos de CI |
| C. Proyecto Play nuevo + repo nuevo | Ficha limpia | Repetir pruebas cerradas si aplica; se pierde lo ya hecho en Play |

## Decisión propuesta
**B**: repo nuevo privado. El repo actual se congela (solo lectura, rama `main` protegida) y se enlaza desde `docs/LESSONS.md`.

**Paquete** (decisión del propietario):
- Recomendado: **reutilizar `com.mejoresiagratis.lumiai`** si la ficha actual solo está en pruebas cerradas: conserva ficha, testers y progreso de la cuenta. Requiere la misma clave de subida y `versionCode` > 86.
- Alternativa: paquete nuevo si se quiere una ficha y marca nuevas (se reinicia el proceso de prueba cerrada si la cuenta lo exige).

## Consecuencias
- Secretos en GitHub Secrets del repo nuevo: keystore de subida, contraseñas, `google-services.json` (base64), IDs AdMob.
- `firebase` y AdMob: misma app si se reutiliza el paquete.
