# Vistas de cada modo (diseño elegido)

Reglas de layout: los grupos de opciones van **en una sola línea** como ButtonGroup conectado de columnas iguales (`connected button group`); si no caben, se acortan las etiquetas o se usa deslizador, nunca saltos de línea libres. Paletas de color en una fila de muestras.

Estilo: el de la propuesta 1 (fondo oscuro cálido, forma expresiva grande con brillo, deslizador ondulado, chips). Cada modo tiene su propia forma (`MaterialShapes`) que se transforma al iniciar/parar. Barra superior: atrás, nombre, chip `Pro` (bloqueado) o cuenta atrás `Pro 4:12` (temporal activo). Banner adaptativo abajo salvo en vistas a pantalla completa.

## Principal
Linterna fija arriba (interruptor, intensidad). Debajo una tarjeta por fila: Pantalla, SOS, Estrobo, [banner], Morse, Baliza, Letrero LED, [banner], Música, Alerta sonora. Etiquetas `Pro` y `Nuevo` (el modo de la última actualización).

| Modo | Gratis/Pro | Opciones | Versión |
|---|---|---|---|
| Linterna | Gratis | Intensidad (API 33+), apagado automático (nunca/5/15/30 min), encender al abrir, vibrar al encender, accesos rápidos | 1.0 |
| Pantalla · pestaña Blanca | Gratis | Temperatura 2700–6500 K, brillo, preajuste (neutra/cálida/nocturna), forzar brillo máximo, apagado automático | 1.0 |
| Pantalla · pestaña Color | Pro | Color (fila de muestras), efecto (fija/respirar/arcoíris/vela), velocidad, brillo; vista previa en vivo. Sustituye al antiguo modo Lámpara de color | 1.4 |
| SOS | Gratis | Fuente (LED/pantalla/ambos), velocidad, pantalla roja intermitente, vibración. Sin intersticial | 1.0 |
| Estrobo | Pro | Frecuencia 1–15 Hz, duración del destello, preajustes, fuente, aviso de fotosensibilidad | 1.1 |
| Morse | Pro | Mensaje, vista previa ·/—, velocidad (ppm), repetir, fuente | 1.2 |
| Baliza | Pro | Intervalo, duración del destello, doble destello, apagado automático | 1.3 |
| Letrero LED | Pro | Texto, color, tamaño, velocidad, dirección/parpadeo, pantalla completa apaisada | 1.5 |
| Música | Pro | Nivel en vivo, sensibilidad, reacciona a (ritmo/graves/todo), fuente. Pide micrófono al entrar | 1.6 |
| Alerta sonora | Pro | Lista de sonidos con interruptor, aviso con (flash/pantalla/ambas), sensibilidad | 1.7 |

## Color del tema (Ajustes)
Tema claro/oscuro/sistema y **color de acento**: Ámbar (por defecto) y Dinámico (Material You, del fondo de pantalla) gratis; Cian, Coral, Lima y Violeta con Pro para siempre (propuesta). Implementación: semilla de color → esquema completo con material-kolor, guardado en DataStore. Va en la 1.0 porque todo el diseño usa tokens.

## Hoja de desbloqueo y tanda de anuncios
Al tocar un modo con candado: **un solo botón** "Ver 3 vídeos seguidos · Pro 5 min". Los 3 recompensados se reproducen encadenados sin más toques (cada uno se precarga mientras se ve el anterior), con indicador "Anuncio N de 3". Al completar el tercero se desbloquean **todos** los modos Pro 5 minutos y se abre el modo. Si un vídeo falla al cargar, los completos ya vistos se conservan y se ofrece continuar; cerrar un anuncio antes de tiempo cancela la tanda sin perder los vistos. Los anuncios del resto de la app siguen. Segunda opción: **Pro para siempre 2,99 € · sin anuncios**. Al caducar, un modo Pro en uso se detiene con aviso y vuelve el candado.
