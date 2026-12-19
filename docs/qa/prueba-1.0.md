# Prueba de la 1.0 en el S26 Ultra (APK de laboratorio)

> **Recomendado:** usa la prueba guiada del propio APK (Principal → Laboratorio Samsung → ▶ Prueba guiada 1.0). Hace sola lo medible, pregunta Sí/No el resto y genera un informe para Descargar/Compartir/Copiar. Esta tabla es la versión manual equivalente.

APK: artefacto `lumiai-v2-lab-N` del último run verde. En el APK de prueba los anuncios son **de prueba de Google** y la compra solo funciona si tu cuenta es tester de licencias y `pro_lifetime` existe en Play Console.

| # | Qué probar | Esperado |
|---|---|---|
| 1 | Abrir la app por primera vez | Formulario de consentimiento de anuncios (si estás en la UE). Luego, banners de prueba entre tarjetas |
| 2 | Linterna arriba + intensidad | Igual que en el spike |
| 3 | Pantalla: tono, temperatura, brillo, apagado automático | La luz cambia en vivo; los controles se ocultan a los 4 s; tocar los muestra |
| 4 | SOS · Flash (Samsung) | Primera vez: explicación + permiso de cámara. Después, sin parpadeo de la notificación de Samsung |
| 5 | SOS · Pantalla y Ambos; vibración | Pantalla roja intermitente; tocar para parar |
| 6 | Salir de SOS o ir a inicio | El SOS se para |
| 7 | Estrobo sin Pro | Abre la pantalla Pro |
| 8 | Pro → "Ver 3 vídeos" | Aviso de 3 anuncios → 3 vídeos de prueba seguidos sin tocar nada más → "Modos Pro desbloqueados" y cuenta atrás de 5:00 |
| 9 | Cortar la tanda en el vídeo 2 | Al volver: "Vídeos vistos: 1 de 3" y el botón pide los que faltan |
| 10 | Estrobo con Pro temporal; esperar a 0:00 | El estrobo se para y vuelve a la pantalla Pro |
| 11 | Ajustes → color Cian sin Pro | Abre la pantalla Pro. Ámbar y Dinámico sí se aplican |
| 12 | Volver de Ajustes o de Estrobo varias veces | Como mucho un intersticial cada 3 min, ninguno en la primera sesión |
| 13 | Widget de linterna en el escritorio | Un toque enciende/apaga; refleja el "Desactivar" de Samsung |
| 14 | Mantener pulsado el icono | Accesos: Linterna, SOS, Pantalla |
| 15 | Compra `pro_lifetime` (tester) | Desaparecen todos los anuncios; colores y Estrobo abiertos; "Restaurar compra" lo recupera tras reinstalar |
