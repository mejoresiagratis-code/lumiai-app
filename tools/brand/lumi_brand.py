"""Piezas comunes del pack de marca de LumiAI: formas, glifos y colores.

Lo usan build_assets.py (genera los recursos Android y los PNG de Play).
Sin dependencias: solo genera texto SVG / VectorDrawable.
"""
import math

# Paleta (igual que core/designsystem/Theme.kt)
AMBER = "#FFD25E"
AMBER_LIGHT = "#FFE9A8"
AMBER_DEEP = "#FFB52E"
ON_AMBER = "#2A1D00"
BG = "#17130A"
BG_LOW = "#120F07"
SURF = "#231D10"
SURF_HI = "#2C2514"
SURF_HIGHEST = "#362E1A"
ON_BG = "#FFF3D1"
ON_VAR = "#C9B98A"
TERTIARY = "#FF6B6B"
SOS_RED = "#E53935"
ACCENTS = {
    "Ámbar": "#FFD25E", "Cian": "#6FE3D4", "Coral": "#FFB4A6",
    "Lima": "#C5EC6B", "Violeta": "#CFBCFF", "Dinámico": "#AEC6FF",
}


def blob_path(lobes, depth, r, cx, cy, rot=0.0, points=240, close=True):
    """Misma fórmula que ExpressiveBlob.blobPath, en texto de path SVG/Android."""
    out = []
    for i in range(points):
        a = i / points * 2 * math.pi
        rr = r * (1 - depth + depth * math.cos(lobes * a))
        x = cx + rr * math.cos(a + rot)
        y = cy + rr * math.sin(a + rot)
        out.append(("M" if i == 0 else "L") + f"{x:.2f},{y:.2f}")
    return " ".join(out) + (" Z" if close else "")


def circle_path(cx, cy, r, ccw=False):
    """Círculo como path (dos arcos). ccw=True para restar con evenOdd/nonZero."""
    s = 0 if ccw else 1
    return (f"M{cx - r:.2f},{cy:.2f} A{r:.2f},{r:.2f} 0 1,{s} {cx + r:.2f},{cy:.2f} "
            f"A{r:.2f},{r:.2f} 0 1,{s} {cx - r:.2f},{cy:.2f} Z")


# ---------------------------------------------------------------- glifos 24x24
# Cada glifo es una lista de (tipo, path) en un lienzo de 24x24:
#   "f" = relleno, "s" = trazo de 2 px con extremos redondeados.
GLYPHS = {
    # Linterna: cabeza ancha, cuerpo, botón y tres rayos.
    "torch": [
        ("f", "M7,7.5 h10 v1.6 l-2.6,3.6 v8.1 a1.7,1.7 0 0 1 -1.7,1.7 h-1.4 a1.7,1.7 0 0 1 -1.7,-1.7 v-8.1 L7,9.1 Z"),
        ("s", "M12,1.8 v2.6 M6.2,3.2 l1.5,2 M17.8,3.2 l-1.5,2"),
    ],
    # Pantalla: móvil con la pantalla encendida y rayos a los lados.
    "screen": [
        ("f", "M9,2.5 h6 a2.2,2.2 0 0 1 2.2,2.2 v14.6 a2.2,2.2 0 0 1 -2.2,2.2 h-6 a2.2,2.2 0 0 1 -2.2,-2.2 V4.7 A2.2,2.2 0 0 1 9,2.5 Z "
              "M9.2,5.2 v12.4 h5.6 V5.2 Z"),
        ("f", "M10.2,6.2 h3.6 v10.4 h-3.6 Z"),
        ("s", "M3,9 l1.6,0.8 M3,15 l1.6,-0.8 M21,9 l-1.6,0.8 M21,15 l-1.6,-0.8"),
    ],
    # SOS: triángulo de aviso con exclamación (hueco).
    "sos": [
        ("f", "M12,2.6 c0.7,0 1.3,0.4 1.7,1 l8.2,14.6 c0.8,1.4 -0.2,3.1 -1.7,3.1 H3.8 c-1.5,0 -2.5,-1.7 -1.7,-3.1 L10.3,3.6 c0.4,-0.6 1,-1 1.7,-1 Z "
              "M10.9,8.6 v5.6 a1.1,1.1 0 0 0 2.2,0 V8.6 a1.1,1.1 0 0 0 -2.2,0 Z "
              "M12,16.2 a1.35,1.35 0 1 0 0.01,0 Z"),
    ],
    # Estrobo: rayo.
    "strobe": [
        ("f", "M13.6,1.8 L4.8,13.4 h6 l-1.6,8.8 L19.2,10 h-6.2 Z"),
    ],
    # Morse: punto-raya en dos filas.
    "morse": [
        ("f", "M5,8.5 a2,2 0 1 0 0.01,0 Z M10,6.5 h9 a2,2 0 0 1 0,4 h-9 a2,2 0 0 1 0,-4 Z "
              "M5,15.5 h9 a2,2 0 0 1 0,4 h-9 a2,2 0 0 1 0,-4 Z M19,15.5 a2,2 0 1 0 0.01,0 Z"),
    ],
    # Baliza: punto central y ondas.
    "beacon": [
        ("f", "M12,9.6 a2.4,2.4 0 1 0 0.01,0 Z"),
        ("s", "M8.2,8.2 a5.4,5.4 0 0 0 0,7.6 M15.8,8.2 a5.4,5.4 0 0 1 0,7.6 "
              "M5,5 a9.9,9.9 0 0 0 0,14 M19,5 a9.9,9.9 0 0 1 0,14"),
    ],
    # Letrero LED: panel con matriz de puntos.
    "led": [
        ("s", "M4.5,5.5 h15 a2.5,2.5 0 0 1 2.5,2.5 v8 a2.5,2.5 0 0 1 -2.5,2.5 h-15 A2.5,2.5 0 0 1 2,16 V8 A2.5,2.5 0 0 1 4.5,5.5 Z"),
        ("f", " ".join(f"M{x},{y} a1,1 0 1 0 0.01,0 Z" for x, y in
                       [(6, 9), (6, 12), (6, 15), (9, 15), (12.5, 9), (12.5, 12), (12.5, 15), (16.5, 9), (18, 12), (16.5, 15)])),
    ],
    # Música: corchea doble.
    "music": [
        ("f", "M9,5.6 L19,3 v11.8 a2.9,2.9 0 1 1 -2,-2.75 V7.4 l-6,1.6 v8.3 a2.9,2.9 0 1 1 -2,-2.75 Z"),
    ],
    # Alerta sonora: campana.
    "sound": [
        ("f", "M12,2.5 a1.4,1.4 0 0 1 1.4,1.4 v0.5 a6,6 0 0 1 4.6,5.8 v4.2 l1.8,2.4 a0.8,0.8 0 0 1 -0.6,1.3 H4.8 a0.8,0.8 0 0 1 -0.6,-1.3 L6,14.4 v-4.2 a6,6 0 0 1 4.6,-5.8 v-0.5 A1.4,1.4 0 0 1 12,2.5 Z "
              "M9.6,19.4 h4.8 a2.4,2.4 0 0 1 -4.8,0 Z"),
    ],
    # Pro: destello de cuatro puntas.
    "pro": [
        ("f", "M12,2 C12.8,7.6 14.4,9.2 20,10 C14.4,10.8 12.8,12.4 12,18 C11.2,12.4 9.6,10.8 4,10 C9.6,9.2 11.2,7.6 12,2 Z "
              "M18.5,15 C18.8,17 19.5,17.7 21.5,18 C19.5,18.3 18.8,19 18.5,21 C18.2,19 17.5,18.3 15.5,18 C17.5,17.7 18.2,17 18.5,15 Z"),
    ],
}

# Lóbulos de cada modo (HomeScreen.kt). La linterna principal usa 9.
LOBES = {"torch": 9, "screen": 4, "sos": 3, "strobe": 12, "morse": 6,
         "beacon": 5, "led": 2, "music": 10, "sound": 7, "pro": 8}

NAMES_ES = {"torch": "Linterna", "screen": "Pantalla", "sos": "SOS", "strobe": "Estrobo",
            "morse": "Morse", "beacon": "Baliza", "led": "Letrero LED", "music": "Música",
            "sound": "Alerta sonora", "pro": "Pro"}


def glyph_svg(name, color, x=0, y=0, size=24, stroke=2.0):
    """Glifo como grupo SVG colocado en (x, y) con lado size."""
    k = size / 24
    parts = []
    for kind, d in GLYPHS[name]:
        if kind == "f":
            parts.append(f'<path d="{d}" fill="{color}" fill-rule="evenodd"/>')
        else:
            parts.append(f'<path d="{d}" fill="none" stroke="{color}" stroke-width="{stroke}" '
                         f'stroke-linecap="round" stroke-linejoin="round"/>')
    return f'<g transform="translate({x:.2f},{y:.2f}) scale({k:.4f})">{"".join(parts)}</g>'


def glyph_vector(name, color="#FFFFFFFF", size_dp=24):
    """VectorDrawable 24x24 tintable del glifo."""
    paths = []
    for kind, d in GLYPHS[name]:
        if kind == "f":
            paths.append(f'    <path android:fillColor="{color}" android:fillType="evenOdd"\n'
                         f'        android:pathData="{d}" />')
        else:
            paths.append(f'    <path android:strokeColor="{color}" android:strokeWidth="2"\n'
                         f'        android:strokeLineCap="round" android:strokeLineJoin="round"\n'
                         f'        android:pathData="{d}" />')
    return ('<?xml version="1.0" encoding="utf-8"?>\n'
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            f'    android:width="{size_dp}dp" android:height="{size_dp}dp"\n'
            '    android:viewportWidth="24" android:viewportHeight="24">\n'
            + "\n".join(paths) + "\n</vector>\n")


def glyph_vector_group(name, color, tx, ty, scale):
    """Glifo como <group> dentro de otro VectorDrawable."""
    paths = []
    for kind, d in GLYPHS[name]:
        if kind == "f":
            paths.append(f'        <path android:fillColor="{color}" android:fillType="evenOdd" android:pathData="{d}" />')
        else:
            paths.append(f'        <path android:strokeColor="{color}" android:strokeWidth="2" android:strokeLineCap="round"'
                         f' android:strokeLineJoin="round" android:pathData="{d}" />')
    return (f'    <group android:translateX="{tx:.2f}" android:translateY="{ty:.2f}" '
            f'android:scaleX="{scale:.4f}" android:scaleY="{scale:.4f}">\n' + "\n".join(paths) + "\n    </group>")
