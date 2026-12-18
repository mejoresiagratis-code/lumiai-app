# Seguridad de los datos (Play Console) — LumiAI v2 1.0

| Pregunta | Respuesta |
|---|---|
| ¿Recoge o comparte datos de usuario? | **Sí** (solo por el SDK de anuncios de Google AdMob) |
| ¿Cifrado en tránsito? | Sí (AdMob usa HTTPS) |
| ¿El usuario puede pedir que se borren? | No hay datos propios en servidor; los de AdMob se gestionan con el ID de publicidad (restablecer/eliminar en Android) |

Tipos de datos declarados (recogidos y compartidos por AdMob, finalidad **Publicidad o marketing**, **Analíticas**, **Prevención de fraude/seguridad**):
- **Identificadores del dispositivo u otros identificadores**: ID de publicidad.
- **Actividad en la app**: interacciones con anuncios.
- **Información y rendimiento de la app**: registros de fallos y diagnósticos del SDK.
- **Ubicación aproximada**: derivada de la IP.

No se recogen: datos personales, financieros, de salud, mensajes, fotos/vídeos (la cámara solo controla el flash), audio, archivos, calendario, contactos ni ubicación precisa.
Compras: las gestiona Google Play; la app no recibe datos de pago.
