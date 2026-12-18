# Pack gráfico de LumiAI (1.0)

Todo se genera con `python3 tools/brand/build_assets.py && node tools/brand/render.js`
(Chromium de Playwright). Para cambiar un texto o color, edita esos scripts y vuelve a generar.

## Para la ficha de Google Play
| Archivo | Uso en Play Console | Especificación |
|---|---|---|
| `icon-512.png` | Icono de la app | 512×512, PNG 32 bits, sin esquinas (Play aplica la máscara) |
| `feature-graphic.png` | Gráfico destacado | 1024×500, PNG 24 bits sin alfa |
| `screenshots/screenshot-01…08.png` | Capturas de teléfono (en este orden) | 1080×1920 (9:16), PNG 24 bits sin alfa |

Textos de las capturas (sin "gratis", "n.º 1", "mejor" ni precios de oferta, como pide Play):
1. Luz al instante · 2. Luz de pantalla a tu gusto · 3. SOS cuando más lo necesitas · 4. Estrobo de 1 a 15 destellos ·
5. Siempre a mano · 6. Tu color, tu estilo · 7. Pro con un único pago · 8. Claro, oscuro o automático.

Las pantallas de las capturas reproducen la interfaz real de la 1.0 (mismos textos, colores y formas de `HomeScreen`,
`ScreenLightScreen`, `SosScreen`, `StrobeScreen`, `ProScreen`). No muestran banners. Si la interfaz cambia, regenera.

## En la app (`app/src/main/res`)
- Icono adaptativo: `drawable/ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml` (iconos temáticos de Android 13+).
- Splash: `drawable/ic_splash.xml`.
- Ajustes rápidos y widget: `drawable/ic_tile_torch.xml` (blanco tintable), `ic_tile_torch_amber.xml`; vista previa del widget `drawable-nodpi/widget_preview.png`.
- Acceso directo del icono: `drawable/ic_shortcut.xml`.
- Glifos de modos (24 dp, tintables, para dibujar dentro de `ExpressiveBlob`): `drawable/ic_mode_{torch,screen,sos,strobe,morse,beacon,led,music,sound,pro}.xml`.
  Aún no se usan en el código; `modes/*.png` y `preview-modes.png` muestran cómo quedan.

## Vistas previas
`preview-icon-masks.png` (círculo, redondeado, temático), `preview-modes.png`, `preview-tile-widget.png`.
