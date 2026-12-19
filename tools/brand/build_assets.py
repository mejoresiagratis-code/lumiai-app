"""Genera el pack de marca de LumiAI.

Uso:  python3 tools/brand/build_assets.py   (desde la raíz del repo)
      node tools/brand/render.js            (pasa los HTML a PNG con Chromium/Playwright)

Escribe:
  app/src/main/res/...           icono adaptativo, monocromo, splash, glifos de modos, acceso rápido
  docs/play/assets/_html/*.html  fuentes de las imágenes de Play (las borra render.js no; se pueden revisar)
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from lumi_brand import *  # noqa: E402,F403

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
RES = os.path.join(ROOT, "app", "src", "main", "res")
HTML = os.path.join(ROOT, "docs", "play", "assets", "_html")
os.makedirs(HTML, exist_ok=True)
jobs = []  # (html, png, w, h, omitBackground)


def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(text)


# ====================================================================== icono
# Lienzo adaptativo 108x108; zona segura círculo r=33 centrado.
ORB = blob_path(9, 0.10, 27.5, 54, 54, rot=-math.pi / 2)
LENS = circle_path(54, 54, 12.5)
CORE = circle_path(54, 54, 5.2)
RING_MONO = ORB + " " + circle_path(54, 54, 12.5, ccw=True) + " " + CORE

AAPT = 'xmlns:aapt="http://schemas.android.com/aapt"'

fg = f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Generado por tools/brand/build_assets.py. Orbe de 9 lóbulos con lente y núcleo de luz. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android" {AAPT}
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
    <path android:pathData="{circle_path(54, 54, 40)}">
        <aapt:attr name="android:fillColor">
            <gradient android:type="radial" android:centerX="54" android:centerY="54" android:gradientRadius="40">
                <item android:offset="0.55" android:color="#55FFC23A" />
                <item android:offset="1" android:color="#00FFC23A" />
            </gradient>
        </aapt:attr>
    </path>
    <path android:pathData="{ORB}">
        <aapt:attr name="android:fillColor">
            <gradient android:type="radial" android:centerX="46" android:centerY="44" android:gradientRadius="40">
                <item android:offset="0" android:color="#FFFFEDB5" />
                <item android:offset="0.55" android:color="#FFFFD25E" />
                <item android:offset="1" android:color="#FFFFB52E" />
            </gradient>
        </aapt:attr>
    </path>
    <path android:fillColor="{ON_AMBER}" android:pathData="{LENS}" />
    <path android:pathData="{CORE}">
        <aapt:attr name="android:fillColor">
            <gradient android:type="radial" android:centerX="54" android:centerY="54" android:gradientRadius="5.2">
                <item android:offset="0" android:color="#FFFFFFFF" />
                <item android:offset="1" android:color="#FFFFD25E" />
            </gradient>
        </aapt:attr>
    </path>
</vector>
'''
write(os.path.join(RES, "drawable", "ic_launcher_foreground.xml"), fg)

bg = f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Generado por tools/brand/build_assets.py. Fondo oscuro cálido con halo. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android" {AAPT}
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
    <path android:pathData="M0,0 H108 V108 H0 Z">
        <aapt:attr name="android:fillColor">
            <gradient android:type="radial" android:centerX="54" android:centerY="50" android:gradientRadius="76">
                <item android:offset="0" android:color="#FF3A2C12" />
                <item android:offset="0.6" android:color="#FF1D170B" />
                <item android:offset="1" android:color="#FF120F07" />
            </gradient>
        </aapt:attr>
    </path>
</vector>
'''
write(os.path.join(RES, "drawable", "ic_launcher_background.xml"), bg)

mono = f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Generado por tools/brand/build_assets.py. Iconos temáticos (Android 13+): orbe con lente hueca. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#FFFFFFFF" android:fillType="evenOdd" android:pathData="{ORB} {circle_path(54, 54, 12.5)} {CORE}" />
</vector>
'''
write(os.path.join(RES, "drawable", "ic_launcher_monochrome.xml"), mono)

write(os.path.join(RES, "mipmap-anydpi-v26", "ic_launcher.xml"), '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />
</adaptive-icon>
''')

# Splash (Android 12+): icono sin fondo, cabe en el círculo de 2/3.
splash = fg.replace("Orbe de 9 lóbulos con lente y núcleo de luz.", "Icono del splash (mismo orbe que el launcher).")
write(os.path.join(RES, "drawable", "ic_splash.xml"), splash)

# ============================================================ glifos de modos
for name in GLYPHS:
    write(os.path.join(RES, "drawable", f"ic_mode_{name}.xml"),
          "<!-- Generado por tools/brand/build_assets.py. Glifo tintable para dibujar dentro de ExpressiveBlob. -->\n"
          + glyph_vector(name).replace('<?xml version="1.0" encoding="utf-8"?>\n', ""))

# Acceso rápido (Ajustes rápidos) y widget: linterna blanca tintable.
write(os.path.join(RES, "drawable", "ic_tile_torch.xml"), glyph_vector("torch"))
write(os.path.join(RES, "drawable", "ic_tile_torch_amber.xml"), glyph_vector("torch", "#FFFFC04D"))

# Acceso directo del icono (pulsación larga): orbe ámbar con linterna oscura.
sc_orb = blob_path(9, 0.10, 22, 24, 24, rot=-math.pi / 2)
shortcut = f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Generado por tools/brand/build_assets.py. Icono del acceso directo "Linterna". -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="48dp" android:height="48dp"
    android:viewportWidth="48" android:viewportHeight="48">
    <path android:fillColor="{BG}" android:pathData="{circle_path(24, 24, 24)}" />
    <path android:fillColor="{AMBER}" android:pathData="{sc_orb}" />
{glyph_vector_group("torch", ON_AMBER, 12, 12, 1.0)}
</vector>
'''
write(os.path.join(RES, "drawable", "ic_shortcut.xml"), shortcut)


# ============================================================ HTML de render
FONT = "'Inter Display','Inter','Noto Sans Devanagari',system-ui,sans-serif"
BASE_CSS = f"""
*{{box-sizing:border-box;margin:0;padding:0}}
html,body{{background:transparent;font-family:{FONT};-webkit-font-smoothing:antialiased}}
"""


def page(name, body, w, h, css="", transparent=False, out_dir="docs/play/assets", fname=None):
    html = (f"<!DOCTYPE html><html><head><meta charset='utf-8'><style>{BASE_CSS}"
            f"body{{width:{w}px;height:{h}px;overflow:hidden}}{css}</style></head><body>{body}</body></html>")
    p = os.path.join(HTML, name + ".html")
    write(p, html)
    jobs.append({"html": p, "png": os.path.join(ROOT, out_dir, (fname or name) + ".png"), "w": w, "h": h,
                 "transparent": transparent})


def svg(w, h, inner, vb=None, extra=""):
    vb = vb or f"0 0 {w} {h}"
    return f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="{vb}" {extra}>{inner}</svg>'


def icon_svg_inner(full_bg=True):
    """Icono completo en lienzo 108 (igual que el adaptativo)."""
    defs = """<defs>
      <radialGradient id="bg" cx="54" cy="50" r="76" gradientUnits="userSpaceOnUse">
        <stop offset="0" stop-color="#3A2C12"/><stop offset=".6" stop-color="#1D170B"/><stop offset="1" stop-color="#120F07"/></radialGradient>
      <radialGradient id="halo" cx="54" cy="54" r="40" gradientUnits="userSpaceOnUse">
        <stop offset=".55" stop-color="#FFC23A" stop-opacity=".33"/><stop offset="1" stop-color="#FFC23A" stop-opacity="0"/></radialGradient>
      <radialGradient id="orb" cx="46" cy="44" r="40" gradientUnits="userSpaceOnUse">
        <stop offset="0" stop-color="#FFEDB5"/><stop offset=".55" stop-color="#FFD25E"/><stop offset="1" stop-color="#FFB52E"/></radialGradient>
      <radialGradient id="core" cx="54" cy="54" r="5.2" gradientUnits="userSpaceOnUse">
        <stop offset="0" stop-color="#FFFFFF"/><stop offset="1" stop-color="#FFD25E"/></radialGradient>
    </defs>"""
    bgp = '<rect width="108" height="108" fill="url(#bg)"/>' if full_bg else ""
    return (defs + bgp + f'<path d="{circle_path(54, 54, 40)}" fill="url(#halo)"/>'
            f'<path d="{ORB}" fill="url(#orb)"/><path d="{LENS}" fill="{ON_AMBER}"/><path d="{CORE}" fill="url(#core)"/>')


# --- Icono de Play 512x512 (sin esquinas: Play aplica la máscara) ---------------
page("icon-512", svg(512, 512, icon_svg_inner(), vb="14 14 80 80"), 512, 512)
# Vistas previas de máscaras para la galería (círculo, squircle, temático).
page("preview-icon-masks", f"""
<div style="display:flex;gap:36px;padding:36px;background:#2b2b2b;width:100%;height:100%;align-items:center;justify-content:center">
 <div style="text-align:center;color:#ddd;font-size:20px">{svg(200,200,f'<clipPath id="c"><circle cx="54" cy="54" r="45"/></clipPath><g clip-path="url(#c)">'+icon_svg_inner()+'</g>',vb="9 9 90 90")}<p>Círculo</p></div>
 <div style="text-align:center;color:#ddd;font-size:20px"><div style="width:200px;height:200px;border-radius:30%;overflow:hidden">{svg(200,200,icon_svg_inner(),vb="9 9 90 90")}</div><p>Redondeado</p></div>
 <div style="text-align:center;color:#ddd;font-size:20px"><div style="width:200px;height:200px;border-radius:50%;overflow:hidden;background:#E8DEF8">{svg(200,200,f'<path fill="#4A4458" fill-rule="evenodd" d="{ORB} {circle_path(54,54,12.5)} {CORE}"/>',vb="9 9 90 90")}</div><p>Temático</p></div>
 <div style="text-align:center;color:#ddd;font-size:20px"><div style="width:200px;height:200px;border-radius:50%;overflow:hidden;background:#3B4F6B">{svg(200,200,f'<path fill="#D6E3FF" fill-rule="evenodd" d="{ORB} {circle_path(54,54,12.5)} {CORE}"/>',vb="9 9 90 90")}</div><p>Temático oscuro</p></div>
</div>""", 1000, 320)

# --- Glifos sueltos y tarjetas de modo ---------------------------------------
for name in GLYPHS:
    lob = LOBES[name]
    col = TERTIARY if name == "pro" else AMBER
    inner = (f'<path d="{blob_path(lob, 0.12, 46, 48, 48, rot=-math.pi/2)}" fill="{col}"/>'
             + glyph_svg(name, ON_AMBER, 26, 26, 44, stroke=2.2))
    page(f"mode-{name}", svg(96, 96, inner), 96, 96, transparent=True, out_dir="docs/play/assets/modes")

# Tira de todos los modos para la galería.
cells = "".join(
    f'<div style="display:flex;flex-direction:column;align-items:center;gap:10px;width:150px">'
    f'{svg(96,96,f"""<path d="{blob_path(LOBES[n],0.12,46,48,48,rot=-math.pi/2)}" fill="{TERTIARY if n=="pro" else AMBER}"/>"""+glyph_svg(n,ON_AMBER,26,26,44,2.2))}'
    f'<span style="color:{ON_BG};font-size:20px;font-weight:600">{NAMES_ES[n]}</span></div>' for n in GLYPHS)
page("preview-modes", f'<div style="background:{BG};width:100%;height:100%;display:flex;flex-wrap:wrap;gap:28px 10px;padding:36px;justify-content:center;align-content:center">{cells}</div>', 900, 420)

# --- Acceso rápido, widget y splash (vistas previas) ----------------------------
tile_glyph = glyph_svg("torch", "#1B1B1F", 0, 0, 28)
page("preview-tile-widget", f"""
<div style="background:linear-gradient(160deg,#30343c,#14161a);width:100%;height:100%;padding:40px;display:flex;gap:40px;align-items:center;justify-content:center;font-family:{FONT}">
  <div style="display:flex;flex-direction:column;gap:12px;align-items:center">
    <div style="display:flex;align-items:center;gap:14px;background:#FFD25E;border-radius:999px;padding:18px 28px 18px 20px;width:300px">
      <div style="width:44px;height:44px;border-radius:50%;background:rgba(0,0,0,.08);display:flex;align-items:center;justify-content:center">{svg(28,28,glyph_svg("torch","#2A1D00",0,0,28))}</div>
      <div><div style="font-weight:700;font-size:20px;color:#2A1D00">LumiAI</div><div style="font-size:16px;color:#4b3a10">Encendida</div></div></div>
    <div style="display:flex;align-items:center;gap:14px;background:#3a3d44;border-radius:999px;padding:18px 28px 18px 20px;width:300px">
      <div style="width:44px;height:44px;border-radius:50%;background:rgba(255,255,255,.08);display:flex;align-items:center;justify-content:center">{svg(28,28,glyph_svg("torch","#E3E3E8",0,0,28))}</div>
      <div><div style="font-weight:700;font-size:20px;color:#E3E3E8">LumiAI</div><div style="font-size:16px;color:#aaa">Apagada</div></div></div>
    <span style="color:#ccc;font-size:18px">Ajustes rápidos</span>
  </div>
  <div style="display:flex;flex-direction:column;gap:12px;align-items:center">
    <div style="display:flex;gap:18px">
      <div style="width:120px;height:120px;border-radius:32px;background:#FFD25E;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:6px">{svg(48,48,glyph_svg("torch",BG,0,0,48))}<b style="color:{BG};font-size:16px">Encendida</b></div>
      <div style="width:120px;height:120px;border-radius:32px;background:{BG};display:flex;flex-direction:column;align-items:center;justify-content:center;gap:6px">{svg(48,48,glyph_svg("torch","#FFC04D",0,0,48))}<b style="color:#F3E6CF;font-size:16px">Apagada</b></div>
    </div>
    <span style="color:#ccc;font-size:18px">Widget 1×1</span>
  </div>
  <div style="display:flex;flex-direction:column;gap:12px;align-items:center">
    <div style="width:150px;height:260px;border-radius:26px;background:{BG};display:flex;align-items:center;justify-content:center;border:3px solid #444">{svg(110,110,icon_svg_inner(False),vb="0 0 108 108")}</div>
    <span style="color:#ccc;font-size:18px">Splash</span>
  </div>
</div>""", 1200, 400)

# Vista previa del widget para el selector de widgets (va a res/drawable-nodpi).
page("widget_preview", f"""<div style="width:180px;height:180px;border-radius:48px;background:#FFD25E;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:8px">
{svg(72,72,glyph_svg("torch",BG,0,0,72,2))}<b style="color:{BG};font-size:24px;font-family:{FONT}">Linterna</b></div>""",
     180, 180, transparent=True, out_dir="app/src/main/res/drawable-nodpi")




# ================================================================ idiomas
# Cada idioma = tools/brand/i18n/<código>.json (textos de marketing) + strings.xml de la app (textos de la interfaz,
# app/src/main/res/values-<android_qualifier>/). La app es la única fuente de los textos de interfaz.
import re
import xml.etree.ElementTree as ET

I18N = os.path.join(os.path.dirname(__file__), "i18n")


def load_strings(qualifier):
    """strings.xml del idioma, con el inglés (values/) y el idioma base (values-es para b+es+419) como respaldo.
    Los <plurals> se guardan como dict {cantidad: texto}; S() elige la forma."""
    chain = [""]
    if qualifier:
        if qualifier.startswith("b+"):
            chain.append(qualifier.split("+")[1])
        chain.append(qualifier)
    out = {}
    for q in chain:
        p = os.path.join(RES, "values" + ("-" + q if q else ""), "strings.xml")
        if os.path.exists(p):
            root = ET.parse(p).getroot()
            for e in root.iter("string"):
                out[e.get("name")] = _unescape(e.text or "")
            for e in root.iter("plurals"):
                out[e.get("name")] = {i.get("quantity"): _unescape(i.text or "") for i in e.iter("item")}
    return out


def _unescape(s):
    return s.replace("\\'", "'").replace('\\"', '"')


def plural_form(lang, n):
    """Reglas CLDR de enteros para los idiomas de la app."""
    if lang == "ru":
        if n % 10 == 1 and n % 100 != 11:
            return "one"
        if 2 <= n % 10 <= 4 and not 12 <= n % 100 <= 14:
            return "few"
        return "many"
    if lang in ("in", "id"):
        return "other"
    if lang in ("fr", "hi", "pt"):
        return "one" if n in (0, 1) else "other"
    return "one" if n == 1 else "other"


STR = {}
LOC = "es"
QUAL = "es"


def S(name, *args, qty=None):
    """Texto de la interfaz; convierte %1$d / %1$s / %% de Android. En plurales la forma sale de qty
    (por defecto, el primer argumento)."""
    s = STR[name]
    if isinstance(s, dict):
        n = qty if qty is not None else args[0]
        lang = QUAL.split("+")[1] if QUAL.startswith("b+") else QUAL.split("-")[0]
        s = s.get(plural_form(lang, n), s["other"])
    for i, a in enumerate(args, 1):
        s = re.sub(rf"%{i}\$[ds]", str(a), s)
    return s.replace("%%", "%")


# ============================================================ capturas
PHONE_W, PHONE_H = 412, 892   # dp lógicos de pantalla (Galaxy S26 Ultra ≈ 412 dp de ancho)


def theme_vars(accent=AMBER, light=False):
    if light:
        return dict(bg="#FFF8EE", surf="#F4E7CF", surfhi="#EEDFC2", on="#1F1B13", onvar="#4F4632",
                    prim="#745B00", onprim="#FFFFFF", primc=accent, onprimc="#2A1D00", tert="#B3261E", blob="#745B00")
    return dict(bg=BG, surf=SURF, surfhi=SURF_HI, on=ON_BG, onvar=ON_VAR, prim=accent, onprim=ON_AMBER,
                primc=accent, onprimc=ON_AMBER, tert=TERTIARY, blob=accent)


def status_bar(color):
    return (f'<div class="sb" style="color:{color}"><span>9:41</span><span class="sbr">'
            f'<i style="border-color:{color}"></i>{S("intensity_value", 100)}</span></div>')


def blob_svg(lobes, color, size, glyph=None, gcol=ON_AMBER, depth=0.12):
    inner = f'<path d="{blob_path(lobes, depth, size/2, size/2, size/2, rot=-math.pi/2)}" fill="{color}"/>'
    if glyph:
        g = size * 0.46
        inner += glyph_svg(glyph, gcol, (size - g) / 2, (size - g) / 2, g, 2.2)
    return svg(size, size, inner)


def wavy(width, frac, active, inactive, thumb):
    """WavySlider aproximado: onda en la parte activa, línea recta en la inactiva."""
    x1 = max(10, width * frac)
    pts = []
    x = 0
    while x <= x1:
        pts.append(f"{x:.1f},{12 + 3.2 * math.sin(x / 6):.2f}")
        x += 1.5
    return svg(width, 24, f'<polyline points="{" ".join(pts)}" fill="none" stroke="{active}" stroke-width="5" stroke-linecap="round"/>'
               f'<line x1="{x1 + 10}" y1="12" x2="{width - 3}" y2="12" stroke="{inactive}" stroke-width="5" stroke-linecap="round"/>'
               f'<rect x="{x1 - 2}" y="0" width="5" height="24" rx="2.5" fill="{thumb}"/>')


def seg(options, sel, t):
    items = "".join(
        f'<div class="seg {"on" if i == sel else ""}" style="{"background:" + t["primc"] + ";color:" + t["onprimc"] if i == sel else "border-color:" + t["onvar"] + "55;color:" + t["on"]}">'
        f'{"✓ " if i == sel else ""}{o}</div>' for i, o in enumerate(options))
    return f'<div class="segs">{items}</div>'


def section(title, inner, t):
    return f'<div class="sec" style="background:{t["surf"]}"><div class="lab" style="color:{t["onvar"]}">{title}</div>{inner}</div>'


def header(title, t):
    return f'<div class="hdr"><span style="color:{t["prim"]}">← {S("back")}</span><b style="color:{t["on"]}">{title}</b></div>'


def mode_row(glyph, lobes, title, desc, pro, t, locked=False):
    badge = f'<span class="pro" style="background:{t["tert"]}">Pro</span>' if pro else ""
    right = (f'<span style="color:{t["tert"]};font-size:14px;font-weight:600">{S("unlock")}</span>' if locked
             else f'<span style="color:{t["prim"]};font-size:28px">›</span>')
    return (f'<div class="row" style="background:{t["surf"]}">{blob_svg(lobes, t["blob"], 44, glyph, t["bg"])}'
            f'<div class="rt"><div><b style="color:{t["on"]}">{title}</b>{badge}</div>'
            f'<small style="color:{t["onvar"]}">{desc}</small></div>{right}</div>')


def home(t, on=True, level=0.7, locked=True):
    card_bg, card_fg = (t["primc"], t["onprimc"]) if on else (t["surfhi"], t["on"])
    blob_col = t["onprimc"] if on else t["blob"]
    return f'''<div class="scr" style="background:{t["bg"]}">{status_bar(t["on"])}
  <div class="top"><b style="color:{t["on"]}">LumiAI</b><span style="color:{t["tert"]}">{S("get_pro")}</span><span style="color:{t["prim"]}">{S("settings")}</span></div>
  <div class="hero" style="background:{card_bg};color:{card_fg}">
    <div class="hr">{blob_svg(9, blob_col, 70, "torch", card_bg)}<div><div style="font-size:14px;font-weight:600">{S("torch")}</div>
      <div style="font-size:26px;font-weight:800">{S("torch_on") if on else S("torch_off")}</div></div></div>
    <div style="font-size:13px;font-weight:600;margin:10px 0 4px">{S("intensity")} · {S("intensity_value", round(level*100))}</div>
    {wavy(348, level, card_fg, card_fg + "40", card_fg)}
  </div>
  {mode_row("screen", 4, S("mode_screen"), S("mode_screen_desc"), False, t)}
  {mode_row("sos", 3, S("mode_sos"), S("mode_sos_desc"), False, t)}
  {mode_row("strobe", 12, S("mode_strobe"), S("mode_strobe_desc"), True, t, locked)}
</div>'''


PHONE_CSS = f"""
.shot{{width:1080px;height:1920px;position:relative;overflow:hidden}}
.cap{{position:absolute;left:80px;right:80px;top:110px;text-align:center}}
.cap h2{{font-size:76px;line-height:1.05;font-weight:800;letter-spacing:-1.5px}}
.cap p{{font-size:38px;margin-top:22px;font-weight:500;opacity:.85}}
.phone{{position:absolute;left:50%;top:470px;transform:translateX(-50%) scale(1.86);transform-origin:top center;
  width:{PHONE_W + 20}px;height:{PHONE_H + 20}px;border-radius:44px;background:#0b0b0b;padding:10px;
  box-shadow:0 30px 80px rgba(0,0,0,.55),0 0 0 2px #3a3a3a inset}}
.scr{{width:{PHONE_W}px;height:{PHONE_H}px;border-radius:36px;overflow:hidden;padding:0 16px;position:relative;font-family:{FONT}}}
.sb{{height:40px;display:flex;justify-content:space-between;align-items:center;font-size:14px;font-weight:600;padding:0 10px}}
.sb i{{display:inline-block;width:22px;height:11px;border:1.5px solid;border-radius:3px;margin-right:6px;vertical-align:-1px}}
.top{{display:flex;align-items:center;gap:16px;height:52px;font-size:15px;font-weight:700}} .top b{{font-size:24px;font-weight:800;flex:1}}
.hero{{border-radius:32px;padding:16px;margin-bottom:10px}} .hr{{display:flex;align-items:center;gap:14px}}
.row{{display:flex;align-items:center;gap:12px;border-radius:24px;padding:12px 14px;margin-bottom:10px}}
.rt{{flex:1}} .rt b{{font-size:17px}} .rt small{{font-size:13px;display:block;margin-top:2px}}
.pro{{color:#fff;font-size:11px;font-weight:700;border-radius:6px;padding:1px 6px;margin-left:6px;vertical-align:2px}}
.hdr{{display:flex;align-items:center;gap:14px;height:52px;font-size:15px;font-weight:600}} .hdr b{{font-size:22px;font-weight:800}}
.sec{{border-radius:24px;padding:14px;margin-bottom:12px}} .lab{{font-size:14px;font-weight:600;margin-bottom:10px}}
.segs{{display:flex;gap:2px}} .seg{{flex:1;text-align:center;font-size:14px;font-weight:600;padding:10px 4px;border:1px solid transparent}}
.segs .seg:first-child{{border-radius:20px 6px 6px 20px}} .segs .seg:last-child{{border-radius:6px 20px 20px 6px}}
.segs .seg:not(:first-child):not(:last-child){{border-radius:6px}}
.btn{{border-radius:24px;text-align:center;font-weight:700;font-size:16px;padding:14px}}
"""


def shot(n, title, sub, screen_html, bg_css, cap_color=ON_BG, extra="", scale=1.86, top=470):
    page(f"{LOC}-screenshot-{n}", f'''<div class="shot" style="{bg_css}">{extra}
  <div class="cap" style="color:{cap_color}"><h2>{title}</h2><p>{sub}</p></div>
  <div class="phone" style="transform:translateX(-50%) scale({scale});top:{top}px">{screen_html}</div></div>''', 1080, 1920, css=PHONE_CSS, out_dir=f"docs/play/assets/{LOC}/screenshots", fname=f"screenshot-{n}")


def build_locale(loc):
    global STR, LOC, QUAL
    LOC = loc
    cfg = json.load(open(os.path.join(I18N, loc + ".json"), encoding="utf-8"))
    QUAL = cfg["android_qualifier"] or "en"
    STR = load_strings(cfg["android_qualifier"])
    C = cfg["shots"]
    out = f"docs/play/assets/{loc}"
    names = {"torch": S("torch"), "screen": S("mode_screen"), "sos": S("mode_sos"), "strobe": S("mode_strobe")}

    # --- gráfico destacado 1024x500
    fg_orb = blob_path(9, 0.10, 150, 290, 250, rot=-math.pi / 2)
    chips = "".join(
        f'<div class="chip">{svg(30,30,glyph_svg(n,AMBER,0,0,30))}<span>{names[n]}</span></div>'
        for n in ["torch", "screen", "sos", "strobe"])
    page(f"{loc}-feature-graphic", f"""
<div class="fg">
 {svg(1024,500,f'''<defs>
   <radialGradient id="g1" cx="290" cy="250" r="420" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#4A3712"/><stop offset=".45" stop-color="#1F180B"/><stop offset="1" stop-color="#120F07"/></radialGradient>
   <radialGradient id="halo" cx="290" cy="250" r="260" gradientUnits="userSpaceOnUse"><stop offset=".5" stop-color="#FFC23A" stop-opacity=".35"/><stop offset="1" stop-color="#FFC23A" stop-opacity="0"/></radialGradient>
   <radialGradient id="orb" cx="240" cy="190" r="230" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#FFEDB5"/><stop offset=".55" stop-color="#FFD25E"/><stop offset="1" stop-color="#FFB52E"/></radialGradient>
   <radialGradient id="core" cx="290" cy="250" r="30" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#fff"/><stop offset="1" stop-color="#FFD25E"/></radialGradient>
  </defs>
  <rect width="1024" height="500" fill="url(#g1)"/>
  <circle cx="290" cy="250" r="260" fill="url(#halo)"/>
  <path d="{blob_path(4,0.12,46,120,420,0.3)}" fill="#FFD25E" opacity=".10"/>
  <path d="{blob_path(12,0.10,34,470,80,0.1)}" fill="#FFD25E" opacity=".10"/>
  <path d="{fg_orb}" fill="url(#orb)"/>
  <circle cx="290" cy="250" r="68" fill="{ON_AMBER}"/>
  <circle cx="290" cy="250" r="29" fill="url(#core)"/>''')}
 <div class="txt">
   <h1>LumiAI</h1>
   <p>{cfg["tagline"]}</p>
   <div class="chips">{chips}</div>
 </div>
</div>""", 1024, 500, out_dir=out, fname="feature-graphic", css=f"""
.fg{{position:relative;width:1024px;height:500px}} .fg>svg{{position:absolute;inset:0}}
.txt{{position:absolute;left:488px;right:24px;top:0;bottom:0;display:flex;flex-direction:column;justify-content:center;gap:14px}}
h1{{font-size:96px;font-weight:800;letter-spacing:-3px;color:{ON_BG};line-height:1}}
p{{font-size:32px;color:{AMBER_LIGHT};font-weight:500;line-height:1.15}}
.chips{{display:flex;flex-wrap:wrap;gap:8px;margin-top:14px}}
.chip{{display:flex;align-items:center;gap:8px;background:{SURF_HI};border-radius:999px;padding:8px 14px 8px 8px;color:{ON_BG};font-size:18px;font-weight:600}}
""")

    t = theme_vars()
    pct = lambda n: S("intensity_value", n)
    switch = (f'<span style="width:52px;height:32px;border-radius:16px;background:{AMBER};position:relative;flex:none">'
              f'<i style="position:absolute;right:4px;top:4px;width:24px;height:24px;border-radius:50%;background:{ON_AMBER}"></i></span>')

    # 1. Inicio con la linterna encendida
    shot("01", *C["01"], home(t, True, 0.7), DARK_BG, scale=2.25, top=440)

    # 2. Pantalla blanca cálida
    scr2 = f'''<div class="scr" style="background:#FFC58F;padding:0">{status_bar("#3a2a10")}
 <div style="position:absolute;left:0;right:0;top:250px;bottom:0;background:rgba(23,19,10,.95);border-radius:32px 32px 0 0;padding:16px">
  {header(S("mode_screen"), t)}
  <div style="margin:4px 0 12px">{seg([S("screen_tab_white"), S("screen_tab_color")], 0, t)}</div>
  {section(S("screen_preset"), seg([S("screen_preset_cold"), S("screen_preset_neutral"), S("screen_preset_warm"), S("screen_preset_night")], 2, t), t)}
  {section(S("screen_temperature", 3200), wavy(348, 0.13, t["prim"], t["on"] + "40", t["on"]), t)}
  {section(S("screen_brightness", 85), wavy(348, 0.85, t["prim"], t["on"] + "40", t["on"]), t)}
  {section(S("screen_timer"), seg([S("screen_timer_never")] + [S("minutes_short", m) for m in (5, 15, 30)], 1, t), t)}
 </div></div>'''
    shot("02", *C["02"], scr2, "background:radial-gradient(110% 70% at 50% 75%,#FFD8A8 0%,#C98A3A 45%,#3B2A10 100%)")

    # 3. SOS
    scr3 = f'''<div class="scr" style="background:{BG}">{status_bar(ON_BG)}{header(S("mode_sos"), t)}
 <div style="display:flex;justify-content:center;margin:26px 0 30px;filter:drop-shadow(0 0 40px {SOS_RED}aa)">{blob_svg(3, SOS_RED, 220, "sos", "#fff")}</div>
 <div class="btn" style="background:{SOS_RED};color:#fff;margin-bottom:14px">{S("stop")}</div>
 {section(S("sos_source"), seg([S("sos_led"), S("sos_screen"), S("sos_both")], 2, t), t)}
 {section(S("speed"), seg([S("speed_slow"), S("speed_normal"), S("speed_fast")], 1, t), t)}
 {section(S("extras"), f'<div style="display:flex;align-items:center;justify-content:space-between;gap:10px;color:{ON_BG};font-size:16px">{S("vibrate")}{switch}</div>', t)}
</div>'''
    shot("03", *C["03"], scr3, "background:radial-gradient(110% 70% at 50% 45%,#5A1512 0%,#22100B 55%,#120F07 100%)")

    # 4. Estrobo
    scr4 = f'''<div class="scr" style="background:{BG}">{status_bar(ON_BG)}{header(S("mode_strobe"), t)}
 <div style="display:flex;justify-content:center;margin:26px 0 30px;filter:drop-shadow(0 0 40px {AMBER}aa)">{blob_svg(12, AMBER, 220, "strobe", ON_AMBER, 0.1)}</div>
 <div class="btn" style="background:{AMBER};color:{ON_AMBER};margin-bottom:14px">{S("stop")}</div>
 {section(S("strobe_frequency", 8), wavy(348, 0.5, t["prim"], t["on"] + "40", t["on"]), t)}
 {section(S("sos_source"), seg([S("sos_led"), S("sos_screen"), S("sos_both")], 0, t), t)}
 <p style="color:{ON_VAR};font-size:13px;padding:0 6px">{S("strobe_warning")}</p>
</div>'''
    shot("04", *C["04"], scr4, DARK_BG)

    # 5. Ajustes rápidos + widget + accesos directos
    q = cfg["qs_other"]
    def tile(g, lab, bgc, fgc):
        ic = svg(22, 22, glyph_svg(g, fgc, 0, 0, 22)) if g else f'<span style="width:22px;height:22px;border-radius:50%;background:{fgc}33"></span>'
        return (f'<div style="flex:1;border-radius:999px;padding:12px;display:flex;align-items:center;gap:8px;background:{bgc};'
                f'color:{fgc};font-size:13px;font-weight:700">{ic}{lab}</div>')
    grey = ("#3a3d44", "#E3E3E8")
    apps = "".join(f'<div style="width:62px;height:62px;border-radius:50%;background:{c}"></div>' for c in ["#5b6b8a", "#7a5b8a", "#4f7a68"])
    sc = "".join(f'<div style="display:flex;align-items:center;gap:10px;color:#E3E3E8;font-size:15px;padding:6px">{svg(30,30,glyph_svg(g,AMBER,0,0,30))}{lab}</div>'
                 for g, lab in [("torch", S("shortcut_torch")), ("sos", S("mode_sos")), ("screen", S("mode_screen"))])
    scr5 = f'''<div class="scr" style="background:linear-gradient(170deg,#2b3550,#141826 60%,#0d0f17);padding:0">
 <div style="background:#1d2027;border-radius:0 0 32px 32px;padding:14px 16px 18px">
  <div class="sb" style="color:#E3E3E8;padding:0 4px"><span>9:41</span><span>{pct(100)}</span></div>
  <div style="color:#E3E3E8;font-size:34px;font-weight:300;margin:4px 4px 14px">9:41</div>
  <div style="display:flex;gap:8px;margin-bottom:8px">{tile("torch", S("tile_label"), AMBER, ON_AMBER)}{tile(None, q[0], *grey)}</div>
  <div style="display:flex;gap:8px">{tile(None, q[1], *grey)}{tile(None, q[2], *grey)}</div>
 </div>
 <div style="padding:40px 30px;display:flex;gap:28px;align-items:flex-end">
  <div style="width:110px;height:110px;border-radius:30px;background:{AMBER};display:flex;flex-direction:column;align-items:center;justify-content:center;gap:4px">{svg(44,44,glyph_svg("torch",BG,0,0,44))}<b style="color:{BG};font-size:14px">{S("torch_on")}</b></div>
  <div style="display:flex;flex-direction:column;align-items:center;gap:6px"><div style="width:68px;height:68px;border-radius:50%;overflow:hidden">{svg(68,68,icon_svg_inner(),vb="9 9 90 90")}</div><span style="color:#fff;font-size:13px">LumiAI</span></div>
 </div>
 <div style="position:absolute;left:150px;top:420px;background:#2a2d36;box-shadow:0 10px 30px #0008;border-radius:22px;padding:10px;width:230px">{sc}</div>
 <div style="position:absolute;bottom:40px;left:0;right:0;display:flex;justify-content:center;gap:26px">{apps}</div>
</div>'''
    shot("05", *C["05"], scr5, "background:radial-gradient(110% 70% at 50% 40%,#2E3B5A 0%,#151A28 60%,#0B0D14 100%)")

    # 6. Color de acento (cian)
    tc = theme_vars(ACCENTS["Cian"])
    acc = [("accent_amber", "#FFD25E"), ("accent_cyan", "#6FE3D4"), ("accent_coral", "#FFB4A6"),
           ("accent_lime", "#C5EC6B"), ("accent_violet", "#CFBCFF"), ("accent_dynamic", "#AEC6FF")]
    sw = "".join(
        f'<div style="display:flex;flex-direction:column;align-items:center;gap:6px;width:54px"><div style="width:44px;height:44px;border-radius:50%;background:{c};'
        f'{"box-shadow:0 0 0 3px " + BG + ",0 0 0 5px " + c if k == "accent_cyan" else ""}"></div><span style="font-size:10px;color:{ON_VAR};max-width:58px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap">{S(k)}</span></div>'
        for k, c in acc)
    row_screen = mode_row("screen", 4, S("mode_screen"), S("mode_screen_desc"), False, tc)
    scr6 = home(tc, True, 0.55, locked=False).replace(
        "</div>\n  " + row_screen, "</div>\n  "
        + f'<div class="sec" style="background:{SURF}"><div class="lab" style="color:{ON_VAR}">{S("accent")} · {S("accent_cyan")}</div><div style="display:flex;justify-content:space-between">{sw}</div></div>'
        + row_screen)
    shot("06", *C["06"], scr6, "background:radial-gradient(110% 70% at 50% 35%,#0F4A45 0%,#10221F 55%,#0A1210 100%)", scale=2.1)

    # 7. Pro
    scr7 = f'''<div class="scr" style="background:{BG}">{status_bar(ON_BG)}{header(S("pro_title"), t)}
 <div style="display:flex;justify-content:center;margin:12px 0 18px">{blob_svg(8, TERTIARY, 130, "pro", "#fff")}</div>
 {section(S("pro_lifetime_title"), f'<p style="color:{ON_BG};font-size:15px;line-height:1.4;margin-bottom:12px">{S("pro_lifetime_body")}</p><div class="btn" style="background:{AMBER};color:{ON_AMBER}">{S("pro_buy", cfg["price"]) if cfg.get("price") else cfg["buy_plain"]}</div><div style="text-align:center;color:{AMBER};font-size:14px;font-weight:600;margin-top:10px">{S("pro_restore")}</div>', t)}
 {section(S("pro_temp_title", 5), f'<p style="color:{ON_BG};font-size:15px;line-height:1.4;margin-bottom:12px">{S("pro_temp_body", 3, 5, qty=5)}</p><div class="btn" style="background:{SURF_HIGHEST};color:{AMBER_LIGHT}">{S("pro_batch_start", 3)}</div>', t)}
</div>'''
    shot("07", *C["07"], scr7, DARK_BG)

    # 8. Tema claro
    tl = theme_vars(AMBER, light=True)
    shot("08", *C["08"], home(tl, False, 0.8),
         "background:radial-gradient(110% 70% at 50% 35%,#FFF6DD 0%,#F6DFA8 60%,#E9C57A 100%)", cap_color="#2A1D00", scale=2.25, top=500)


DARK_BG = "background:radial-gradient(120% 70% at 50% 30%,#3E2E10 0%,#1D170B 55%,#120F07 100%)"
# Idiomas: los que se pasen por línea de órdenes, o todos los de tools/brand/i18n/.
locales = sys.argv[1:] or sorted(f[:-5] for f in os.listdir(I18N) if f.endswith(".json"))
for loc in locales:
    build_locale(loc)

write(os.path.join(HTML, "jobs.json"), json.dumps(jobs, indent=1))
print(f"{len(jobs)} páginas listas en {HTML} (idiomas: {', '.join(locales)})")
