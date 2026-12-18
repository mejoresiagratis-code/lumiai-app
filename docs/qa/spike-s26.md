# Spike S0 — linterna en Samsung S26 Ultra (ADR-002)

Objetivo: decidir con datos cómo controla v2 el LED en One UI 8.5 sin repetir los problemas de v1
(doble notificación, parpadeo de la tarjeta del sistema en patrones).

## Preparación
1. Descarga el APK `lumiai-v2-lab-N` del último run verde de **Actions → LumiAI v2 build** (rama `v2`).
2. Instálalo. Se llama **"LumiAI v2 lab"** (id `com.mejoresiagratis.lumiai.v2dev`) y convive con la app de Play.
3. Anota: modelo, versión de One UI, parche de seguridad. Repite lo esencial en un Pixel si hay uno a mano.
4. En la app: pantalla principal → fila **Laboratorio Samsung** (solo en el APK lab). Acepta el permiso de cámara
   cuando lo pida (solo hace falta para el modo "sesión de cámara").
5. Ten a mano la grabación de pantalla del sistema para las pruebas marcadas con 🎥.

## Pruebas
Marca ✅/❌ y escribe lo que veas. El registro del laboratorio guarda hora (ms) y origen (APP/SISTEMA)
de cada cambio; pulsa **Marcar** antes de cada prueba, **Parpadeo** si ves parpadear la notificación, y haz captura del registro al terminar.

| # | Prueba | Cómo | Qué anotar |
|---|---|---|---|
| 1 | Continuo en segundo plano | Enciende desde la tarjeta principal, ve a inicio, espera 30 min | ¿Sigue encendida? ¿Cuántas notificaciones/tarjetas ves? (esperado: solo la de Samsung) |
| 2 | Quitar de Recientes | Con la linterna encendida, cierra la app desde Recientes | ¿Se apaga? ¿Cuánto tarda? |
| 3 | "Desactivar" de Samsung | Enciende en la app, pulsa "Desactivar" en la notificación o en la Now Bar | ¿La app y nuestro tile pasan a apagado? Retardo en el registro (< 300 ms esperado) |
| 4 | Tile de Samsung | Apaga/enciende con el tile de linterna del panel rápido de Samsung | El registro muestra el cambio con origen SISTEMA |
| 5 | Nuestro tile | Añade el tile "LumiAI" al panel rápido; úsalo junto al de Samsung | Ambos tiles coherentes siempre |
| 6 🎥 | SOS vía API de linterna | Laboratorio → ▶ SOS · API de linterna, 20 s | ¿Parpadea la notificación/tarjeta del sistema? ¿Ritmo regular? |
| 7 🎥 | Estrobo vía API de linterna | Laboratorio → ▶ Estrobo 8 Hz · API de linterna, 20 s | Igual que 6 |
| 8 🎥 | SOS vía sesión de cámara | Laboratorio → ▶ SOS · sesión de cámara, 20 s | ¿Aparece la tarjeta de linterna? ¿Punto verde de privacidad? ¿Ritmo regular? |
| 9 🎥 | Estrobo vía sesión de cámara | Laboratorio → ▶ Estrobo 8 Hz · sesión de cámara, 20 s | Igual que 8, y si el LED aguanta la frecuencia |
| 10 | Intensidad | Mueve el deslizador de la tarjeta principal de un extremo a otro | ¿Cuántos niveles distintos se notan? ¿Algún apagado al cambiar? |
| 11 | Cámara ocupada | Abre la cámara de Samsung y vuelve a la app; intenta encender | Mensaje de error claro y recuperación al cerrar la cámara |

## Resultado
Copia la tabla con tus resultados al final de `docs/adr/ADR-002-samsung-linterna.md` (o pásasela a Claude para que la
copie), y sube los vídeos al issue del spike. Con eso se decide si los patrones de 1.1 van por sesión de cámara.
