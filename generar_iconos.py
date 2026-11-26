"""Genera la imagen de Kip (la gatita de Kiply) en todos los formatos que usa el proyecto.

Uso:  python generar_iconos.py          (los PNG/ICO necesitan Microsoft Edge o Chrome y `pip install pillow`)

Escribe:
  HTML/kip.svg                                   (logo de la web)
  app/src/main/res/drawable/ic_launcher_foreground.xml   (gatita, dentro de la zona segura)
  app/src/main/res/drawable/ic_launcher_background.xml   (negativo de película)
  app/src/main/res/drawable/ic_launcher_monochrome.xml   (silueta para iconos temáticos)
  app/src/main/res/drawable/ic_notification.xml          (silueta pequeña de las notificaciones)
  HTML/favicon.png, favicon.ico, apple-touch-icon.png, social.png

Las coordenadas son las mismas que usa mascot/Mascot.kt (espacio de 200 x 200).
"""
import os
import shutil
import subprocess
import sys
import tempfile

ROOT = os.path.dirname(os.path.abspath(__file__))
HTML = os.path.join(ROOT, "HTML")
RES = os.path.join(ROOT, "app", "src", "main", "res", "drawable")


def ell(cx, cy, rx, ry):
    return f"M{cx - rx},{cy} a{rx},{ry} 0 1,0 {2 * rx},0 a{rx},{ry} 0 1,0 {-2 * rx},0 Z"


def star(cx, cy, r):
    k = r / 11.0
    pts = [(0, -11), (3.2, -3.6), (11.2, -2.8), (5.2, 2.6), (7, 10.5), (0, 6.3), (-7, 10.5), (-5.2, 2.6), (-11.2, -2.8), (-3.2, -3.6)]
    return "M" + " L".join(f"{cx + x * k:.2f},{cy + y * k:.2f}" for x, y in pts) + " Z"


FUR = ("#FFD49A", "#FF9F52", 16, 160)
BODY = ("#FFB86B", "#F07F2E", 138, 194)
LINE = "#B85414"
CREAM = "#FFF3DF"
PINK = "#FF9EBF"
STRIPE = "#E5762E"
LASH = "#5A2A10"
MOUTH = "#7A3A1A"

HEAD = "M26,108 C26,70 58,48 100,48 C142,48 174,70 174,108 C174,142 142,160 100,160 C58,160 26,142 26,108 Z"
BODYP = "M58,176 C54,150 70,138 100,138 C130,138 146,150 142,176 C140,190 126,194 100,194 C74,194 60,190 58,176 Z"
EAR_L = "M34,92 C26,64 28,36 34,22 C37,15 45,16 50,20 L86,50 C70,54 46,68 34,92 Z"
EAR_R = "M166,92 C174,64 172,36 166,22 C163,15 155,16 150,20 L114,50 C130,54 154,68 166,92 Z"

# Cada forma: d, fill, grad (c1, c2, y1, y2) opcional, stroke, sw, fa (opacidad del relleno), cap
CAT = [
    dict(d="M132,176 C178,186 194,148 176,112 C172,104 164,106 167,114 C178,140 166,166 130,164 Z", fill="#F59A44", grad=BODY, stroke=LINE, sw=2.4),
    dict(d="M176,112 C172,104 164,106 167,114 C172,126 172,136 168,146 C178,138 182,124 176,112 Z", fill=CREAM),
    dict(d="M158,168 C166,164 170,158 172,150", stroke="#D9701F", sw=3),
    dict(d=BODYP, fill="#F59A44", grad=BODY, stroke=LINE, sw=2.4),
    dict(d="M82,160 C82,150 118,150 118,160 C120,178 112,190 100,190 C88,190 80,178 82,160 Z", fill=CREAM),
    dict(d=ell(80, 186, 15, 9), fill=CREAM, stroke=LINE, sw=2.2),
    dict(d=ell(120, 186, 15, 9), fill=CREAM, stroke=LINE, sw=2.2),
    dict(d="M74,142 C90,152 110,152 126,142", stroke="#FF4FA3", sw=7),
    dict(d=ell(100, 153, 6.5, 6.5), fill="#FFD60A", stroke="#C99A00", sw=1.8),
    dict(d=EAR_L, fill="#FFB86B", grad=FUR, stroke=LINE, sw=2.4),
    dict(d=EAR_R, fill="#FFB86B", grad=FUR, stroke=LINE, sw=2.4),
    dict(d="M42,78 C38,60 38,46 41,36 C42,33 45,33 47,35 L68,52 C58,56 48,64 42,78 Z", fill=PINK),
    dict(d="M158,78 C162,60 162,46 159,36 C158,33 155,33 153,35 L132,52 C142,56 152,64 158,78 Z", fill=PINK),
    dict(d=HEAD, fill="#FFB86B", grad=FUR, stroke=LINE, sw=2.6),
    dict(d=ell(78, 74, 40, 20), fill="#FFFFFF", fa=0.22),
    dict(d="M100,52 V69 M85,54 L88,67 M115,54 L112,67 M30,100 H44 M31,112 H43 M170,100 H156 M169,112 H157", stroke=STRIPE, sw=4),
    dict(d="M64,128 C64,114 82,112 100,122 C118,112 136,114 136,128 C136,146 118,156 100,156 C82,156 64,146 64,128 Z", fill=CREAM),
    dict(d=ell(48, 128, 13, 8), fill="#FF6FA8", fa=0.5),
    dict(d=ell(152, 128, 13, 8), fill="#FF6FA8", fa=0.5),
    dict(d=ell(68, 106, 16, 19), fill="#FFFFFF", stroke="#8A4A1E", sw=1.6),
    dict(d=ell(132, 106, 16, 19), fill="#FFFFFF", stroke="#8A4A1E", sw=1.6),
    dict(d=ell(68, 108, 12.5, 15.5), fill="#19C9B8"),
    dict(d=ell(132, 108, 12.5, 15.5), fill="#19C9B8"),
    dict(d=ell(68, 108, 6.2, 11), fill="#0E1230"),
    dict(d=ell(132, 108, 6.2, 11), fill="#0E1230"),
    dict(d=ell(63, 101, 4.6, 4.6) + " " + ell(127, 101, 4.6, 4.6) + " " + ell(73, 115, 2.3, 2.3) + " " + ell(137, 115, 2.3, 2.3), fill="#FFFFFF"),
    dict(d="M52,94 C49,91 47,88 45,85 M54,89 C52,85 51,82 50,79 M148,94 C151,91 153,88 155,85 M146,89 C148,85 149,82 150,79", stroke=LASH, sw=2.4),
    dict(d="M94,125 C94,122 106,122 106,125 C106,129 101,131 100,132 C99,131 94,129 94,125 Z", fill="#FF6F9F", stroke="#C23D6E", sw=1.2),
    dict(d="M100,132 V136 M100,136 C98,141 91,142 88,138 M100,136 C102,141 109,142 112,138", stroke=MOUTH, sw=2.4),
    dict(d=star(150, 49, 11), fill="#FFD60A", stroke="#C99A00", sw=1.6),
]
WHISKERS = dict(d="M60,128 L18,120 M60,133 L16,134 M61,138 L22,148 M140,128 L182,120 M140,133 L184,134 M139,138 L178,148", stroke="#7A4A2A", sw=1.8, sa=0.55)


def svg_shape(s, gid):
    a = [f'd="{s["d"]}"']
    a.append(f'fill="url(#g{gid})"' if "grad" in s else (f'fill="{s["fill"]}"' if "fill" in s else 'fill="none"'))
    if "fa" in s:
        a.append(f'fill-opacity="{s["fa"]}"')
    if "stroke" in s:
        a.append(f'stroke="{s["stroke"]}" stroke-width="{s["sw"]}" stroke-linecap="round" stroke-linejoin="round"')
        if "sa" in s:
            a.append(f'stroke-opacity="{s["sa"]}"')
    return "<path " + " ".join(a) + "/>"


def cat_svg_body():
    defs, out = [], []
    for i, s in enumerate(CAT + [WHISKERS]):
        if "grad" in s:
            c1, c2, y1, y2 = s["grad"]
            defs.append(f'<linearGradient id="g{i}" gradientUnits="userSpaceOnUse" x1="0" y1="{y1}" x2="0" y2="{y2}"><stop offset="0" stop-color="{c1}"/><stop offset="1" stop-color="{c2}"/></linearGradient>')
        out.append(svg_shape(s, i))
    return "".join(defs), "\n  ".join(out)


def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)
    print("escrito", os.path.relpath(path, ROOT))


def kip_svg():
    defs, body = cat_svg_body()
    perf = "".join(f'<rect x="{x}" y="{y}" width="13" height="12" rx="3"/>' for y in (16, 172) for x in range(8, 200, 26))
    parts = [
        '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 200">',
        f'  <defs>{defs}<linearGradient id="bg" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#2B1D6B"/><stop offset="1" stop-color="#0F0A28"/></linearGradient><clipPath id="r"><rect width="200" height="200" rx="44"/></clipPath></defs>',
        '  <g clip-path="url(#r)">',
        '  <rect width="200" height="200" fill="url(#bg)"/>',
        # tira de pelicula: dos bandas con cuadraditos blancos arriba y abajo
        '  <rect y="8" width="200" height="36" fill="#0A0618"/><rect y="156" width="200" height="36" fill="#0A0618"/>',
        f'  <g fill="#FFFFFF">{perf}</g>',
        '  </g>',
        '  <g transform="translate(26 22) scale(0.74)">',
        '  <ellipse cx="100" cy="191" rx="52" ry="6.5" fill="#000" opacity="0.3"/>',
        f'  {body}',
        '  </g>',
        '</svg>',
    ]
    return "\n".join(parts) + "\n"


# --- Vector drawables de Android -------------------------------------------------

def avd_path(s, indent="        "):
    attrs = [f'android:pathData="{s["d"]}"']
    pre, post = "", ""
    if "stroke" in s:
        attrs += [f'android:strokeColor="{argb(s["stroke"])}"', f'android:strokeWidth="{s["sw"]}"', 'android:strokeLineCap="round"', 'android:strokeLineJoin="round"']
        if "sa" in s:
            attrs.append(f'android:strokeAlpha="{s["sa"]}"')
    if "grad" in s:
        c1, c2, y1, y2 = s["grad"]
        gradient = (f'\n{indent}    <aapt:attr name="android:fillColor"><gradient android:type="linear" android:startX="0" android:startY="{y1}" android:endX="0" android:endY="{y2}">'
                    f'<item android:offset="0" android:color="{argb(c1)}"/><item android:offset="1" android:color="{argb(c2)}"/></gradient></aapt:attr>')
        return f'{indent}<path\n{indent}    ' + f'\n{indent}    '.join(attrs) + f'>{gradient}\n{indent}</path>'
    if "fill" in s:
        attrs.append(f'android:fillColor="{argb(s["fill"])}"')
        if "fa" in s:
            attrs.append(f'android:fillAlpha="{s["fa"]}"')
    return f'{indent}<path\n{indent}    ' + f'\n{indent}    '.join(attrs) + ' />'


def argb(c):
    return "#FF" + c[1:] if len(c) == 7 else c


K_ICON = 0.27  # el gato ocupa ~54 dp, centrado en la zona segura (66 dp)


def launcher_foreground():
    tx, ty = 54 - 100 * K_ICON, 52 - 100 * K_ICON
    body = chr(10).join(avd_path(s) for s in CAT)
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Generado por generar_iconos.py. Kip (gatita) dentro de la zona segura del icono adaptativo (centro de 66 dp). -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <group android:translateX="{tx:.2f}" android:translateY="{ty:.2f}" android:scaleX="{K_ICON}" android:scaleY="{K_ICON}">
{body}
    </group>
</vector>
'''


BANDS = (13, 75)      # y de arriba de cada banda (alto 20) en el lienzo de 108
PERF_Y = (19.5, 81.5)  # y de arriba de cada fila de perforaciones (cuadrado de 7)


def launcher_background():
    """Tira de película: fondo índigo oscuro, dos bandas negras arriba y abajo con cuadraditos blancos (perforaciones)."""
    perf = " ".join(f"M{x},{y} h7 v7 h-7 Z" for y in PERF_Y for x in range(-2, 112, 14))
    bands = " ".join(f"M0,{y} h108 v20 h-108 Z" for y in BANDS)
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Generado por generar_iconos.py. Fondo del icono de Kiply: negativo de película (índigo oscuro con perforaciones blancas). -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path android:pathData="M0,0h108v108h-108z">
        <aapt:attr name="android:fillColor">
            <gradient android:type="linear" android:startX="0" android:startY="0" android:endX="108" android:endY="108">
                <item android:offset="0" android:color="#FF2B1D6B" />
                <item android:offset="1" android:color="#FF0F0A28" />
            </gradient>
        </aapt:attr>
    </path>
    <path android:fillColor="#FF0A0618" android:pathData="{bands}" />
    <path android:fillColor="#FFFFFFFF" android:pathData="{perf}" />
</vector>
'''


def silhouette_xml(with_body, indent="        "):
    """Orejas (y cuerpo) como relleno normal; cabeza con huecos de ojos y nariz (evenOdd). Así los solapes no se vacían."""
    eyes = ell(68, 108, 11, 14) + " " + ell(132, 108, 11, 14)
    nose = "M94,125 C94,122 106,122 106,125 C106,129 101,131 100,132 C99,131 94,129 94,125 Z"
    out = [f'{indent}<path android:fillColor="#FFFFFFFF" android:pathData="{EAR_L} {EAR_R}" />']
    if with_body:
        out.append(f'{indent}<path android:fillColor="#FFFFFFFF" android:pathData="{BODYP}" />')
    out.append(f'{indent}<path android:fillColor="#FFFFFFFF" android:fillType="evenOdd" android:pathData="{HEAD} {eyes} {nose}" />')
    return chr(10).join(out)


def launcher_monochrome():
    tx, ty = 54 - 100 * K_ICON, 52 - 100 * K_ICON
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Generado por generar_iconos.py. Silueta de Kip para los iconos temáticos de Android 13+. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <group android:translateX="{tx:.2f}" android:translateY="{ty:.2f}" android:scaleX="{K_ICON}" android:scaleY="{K_ICON}">
{silhouette_xml(True)}
    </group>
</vector>
'''


def notification_icon():
    # Solo cabeza y orejas, ampliadas para llenar el cuadro de 24 dp.
    k = 24 / 160.0
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Generado por generar_iconos.py. Icono monocromo de las notificaciones (cabeza de Kip). -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
    <group android:translateX="{-20 * k:.3f}" android:translateY="{-14 * k + 1:.3f}" android:scaleX="{k:.5f}" android:scaleY="{k:.5f}">
{silhouette_xml(False)}
    </group>
</vector>
'''


# --- PNG con el navegador (Edge / Chrome sin ventana) -----------------------------------

def browser():
    for p in (r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe", r"C:\Program Files\Microsoft\Edge\Application\msedge.exe",
              r"C:\Program Files\Google\Chrome\Application\chrome.exe", r"C:\Program Files (x86)\Google\Chrome\Application\chrome.exe"):
        if os.path.exists(p):
            return p
    return shutil.which("msedge") or shutil.which("chrome") or shutil.which("google-chrome")


def shot(exe, html_text, out, w, h, transparent=True):
    with tempfile.TemporaryDirectory() as d:
        page = os.path.join(d, "p.html")
        with open(page, "w", encoding="utf-8") as f:
            f.write(html_text)
        cmd = [exe, "--headless", "--disable-gpu", "--hide-scrollbars", f"--window-size={w},{h}", f"--screenshot={out}"]
        if transparent:
            cmd.append("--default-background-color=00000000")
        cmd.append("file:///" + page.replace("\\", "/"))
        subprocess.run(cmd, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=60)
    print("escrito", os.path.relpath(out, ROOT), "(OK)" if os.path.exists(out) else "(FALLÓ)")


def main():
    svg = kip_svg()
    write(os.path.join(HTML, "kip.svg"), svg)
    write(os.path.join(RES, "ic_launcher_foreground.xml"), launcher_foreground())
    write(os.path.join(RES, "ic_launcher_background.xml"), launcher_background())
    write(os.path.join(RES, "ic_launcher_monochrome.xml"), launcher_monochrome())
    write(os.path.join(RES, "ic_notification.xml"), notification_icon())
    exe = browser()
    if not exe:
        print("No encuentro Edge/Chrome: se omiten los PNG (favicon, apple-touch-icon, social).")
        return
    inline = svg.replace("<svg ", '<svg width="100%" height="100%" ', 1)
    page = lambda w, h, extra="": f"<html><body style='margin:0;overflow:hidden;background:transparent'>{extra}<div style='width:{w}px;height:{h}px'>{inline}</div></body></html>"
    shot(exe, page(256, 256), os.path.join(HTML, "favicon.png"), 256, 256)
    shot(exe, page(180, 180), os.path.join(HTML, "apple-touch-icon.png"), 180, 180, transparent=False)
    banner = ("<html><body style='margin:0;width:1200px;height:630px;background:radial-gradient(circle at 20% 0,#3b2290,#1a1030 60%);display:flex;align-items:center;justify-content:center;gap:48px;font-family:Segoe UI,sans-serif;color:#fff'>"
              f"<div style='width:380px;height:380px'>{inline}</div><div><div style='font-size:120px;font-weight:800'>Kiply</div><div style='font-size:40px;color:#c9b8ff'>by DSK</div></div></body></html>")
    shot(exe, banner, os.path.join(HTML, "social.png"), 1200, 630, transparent=False)
    try:
        from PIL import Image
        Image.open(os.path.join(HTML, "favicon.png")).save(os.path.join(HTML, "favicon.ico"), sizes=[(16, 16), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)])
        print("escrito HTML/favicon.ico")
    except Exception as e:  # pillow ausente
        print("favicon.ico omitido:", e)


if __name__ == "__main__":
    sys.exit(main())
