"""Genera los PNG/ICO de la web dibujando a Kip con Pillow (pip install pillow). No necesita cairo.

Uso:  python generar_iconos.py
Crea HTML/favicon.png, HTML/favicon.ico, HTML/apple-touch-icon.png y HTML/social.png (banner 1200x630).
HTML/kip.svg es la versión vectorial (la que usa la web).
"""
import os

from PIL import Image, ImageDraw

HTML = os.path.join(os.path.dirname(os.path.abspath(__file__)), "HTML")
S = 8  # supermuestreo para suavizar bordes


def kip(size):
    n = size * S
    k = n / 108.0
    im = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)

    def P(*pts):
        return [(pts[i] * k, pts[i + 1] * k) for i in range(0, len(pts), 2)]

    def E(cx, cy, rx, ry, fill):
        d.ellipse([(cx - rx) * k, (cy - ry) * k, (cx + rx) * k, (cy + ry) * k], fill=fill)

    # Fondo con degradado violeta -> rosa y esquinas redondeadas
    bg = Image.new("RGBA", (n, n))
    px = bg.load()
    for y in range(n):
        for x in range(n):
            t = (x + y) / (2 * n)
            px[x, y] = (int(106 + (255 - 106) * t), int(61 + (79 - 61) * t), int(232 + (163 - 232) * t), 255)
    mask = Image.new("L", (n, n), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, n - 1, n - 1], radius=int(24 * k), fill=255)
    im.paste(bg, (0, 0), mask)
    d = ImageDraw.Draw(im)

    d.polygon(P(86, 14, 88, 21, 95, 23, 88, 25, 86, 32, 84, 25, 77, 23, 84, 21), fill=(255, 224, 102, 255))
    orange, pink, cream, ink = (255, 138, 61, 255), (255, 158, 181, 255), (255, 241, 214, 255), (43, 33, 64, 255)
    d.polygon(P(29, 24, 47, 40, 30, 54), fill=orange)
    d.polygon(P(79, 24, 61, 40, 78, 54), fill=orange)
    d.polygon(P(33, 31, 42, 40, 34, 47), fill=pink)
    d.polygon(P(75, 31, 66, 40, 74, 47), fill=pink)
    E(54, 61.5, 27, 24.5, orange)
    d.pieslice([29 * k, 52 * k, 79 * k, 98 * k], 0, 180, fill=cream)
    E(35, 66, 4, 3, (255, 111, 181, 150))
    E(73, 66, 4, 3, (255, 111, 181, 150))
    E(43.2, 58, 4.2, 5, ink)
    E(64.8, 58, 4.2, 5, ink)
    E(43.4, 56, 1.4, 1.6, (255, 255, 255, 255))
    E(65, 56, 1.4, 1.6, (255, 255, 255, 255))
    d.polygon(P(50.5, 69, 57.5, 69, 54, 73), fill=ink)
    d.arc([49 * k, 73 * k, 54 * k, 79 * k], 0, 180, fill=ink, width=max(1, int(1.4 * k)))
    d.arc([54 * k, 73 * k, 59 * k, 79 * k], 0, 180, fill=ink, width=max(1, int(1.4 * k)))
    return im.resize((size, size), Image.LANCZOS)


kip(256).save(os.path.join(HTML, "favicon.png"))
kip(180).save(os.path.join(HTML, "apple-touch-icon.png"))
kip(256).save(os.path.join(HTML, "favicon.ico"), sizes=[(16, 16), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)])

banner = Image.new("RGB", (1200, 630), (26, 16, 48))
icon = kip(460)
banner.paste(icon, (370, 85), icon)
banner.save(os.path.join(HTML, "social.png"))
print("Listo: favicon.png, favicon.ico, apple-touch-icon.png, social.png")
