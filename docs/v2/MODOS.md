# Vistas de cada modo (diseño elegido)

Estilo: el de la propuesta 1 (fondo oscuro cálido, forma expresiva grande con brillo, deslizador ondulado, chips). Cada modo tiene su propia forma (`MaterialShapes`) que se transforma al iniciar/parar. Barra superior: atrás, nombre, chip `Pro` (bloqueado) o cuenta atrás `Pro 4:12` (temporal activo). Banner adaptativo abajo salvo en vistas a pantalla completa.

## Principal
Linterna fija arriba (interruptor, intensidad). Debajo una tarjeta por fila: Pantalla, SOS, Estrobo, [banner], Morse, Baliza, Lámpara de color, [banner], Letrero LED, Música, Alerta sonora. Etiquetas `Pro` y `Nuevo` (el modo de la última actualización).

| Modo | Gratis/Pro | Opciones | Versión |
|---|---|---|---|
| Linterna | Gratis | Intensidad (API 33+), apagado automático (nunca/5/15/30 min), encender al abrir, vibrar al encender, accesos rápidos | 1.0 |
| Pantalla | Gratis | Temperatura 2700–6500 K, brillo, preajustes (blanca/cálida/lectura nocturna), forzar brillo máximo, apagado a 10 min | 1.0 |
| SOS | Gratis | Fuente (LED/pantalla/ambos), velocidad, pantalla roja intermitente, vibración. Sin intersticial | 1.0 |
| Estrobo | Pro | Frecuencia 1–15 Hz, duración del destello, preajustes, fuente, aviso de fotosensibilidad | 1.1 |
| Morse | Pro | Mensaje, vista previa ·/—, velocidad (ppm), repetir, fuente | 1.2 |
| Baliza | Pro | Intervalo, duración del destello, doble destello, apagado automático | 1.3 |
| Lámpara de color | Pro | Color, efecto (fija/respirar/arcoíris/vela), velocidad, brillo | 1.4 |
| Letrero LED | Pro | Texto, color, tamaño, velocidad, dirección/parpadeo, pantalla completa apaisada | 1.5 |
| Música | Pro | Nivel en vivo, sensibilidad, reacciona a (ritmo/graves/todo), fuente. Pide micrófono al entrar | 1.6 |
| Alerta sonora | Pro | Lista de sonidos con interruptor, aviso con (flash/pantalla/ambas), sensibilidad | 1.7 |

## Hoja de desbloqueo
Al tocar un modo con candado: explica que se desbloquean **todos** los modos Pro **5 minutos** con **2 rondas de 3 anuncios** (progreso por ronda, botón "Ver anuncio N de 6") y que los anuncios del resto de la app siguen. Segunda opción: **Pro para siempre 2,99 € · sin anuncios**. Al caducar el temporal, un modo Pro en uso se detiene con aviso y vuelve el candado.
