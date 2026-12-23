#!/usr/bin/env python3
"""Store pictures: puts the logo on the scenes that `test/run.sh Hornea portada film W H side away file.jpg` renders. portadas.py folder"""
import io, os, sys
from PIL import Image, ImageDraw, ImageFont, ImageFilter
from fontTools.ttLib import TTFont
R = os.path.dirname(os.path.abspath(__file__)) + '/..'; D = sys.argv[1]; S = R + '/publicar'
def letra(n, t):
    f = TTFont(f'{R}/tools/fonts/{n}'); f.flavor = None; b = io.BytesIO(); f.save(b); b.seek(0); return ImageFont.truetype(b, t)
TINTA, AMAR, ROJO, CREMA = (23, 20, 28, 255), (246, 178, 28, 255), (228, 58, 36, 255), (248, 242, 228, 255)
def logo(ancho, lema):
    """The same logo as the title screen, at any size, with the motto under it."""
    k = 4; im = Image.new('RGBA', (1500 * k // 2, 620 * k // 2)); d = ImageDraw.Draw(im); f = letra('lilita-one-latin-400-normal.woff', 200 * k // 2); u = k // 2; x, y = 60 * u, 110 * u; w = d.textlength('TRASTAZO', f)
    d.text((x + 9 * u, y + 13 * u), 'TRASTAZO', TINTA[:3] + (150,), f, stroke_width=20 * u, stroke_fill=TINTA[:3] + (150,)); d.text((x, y), 'TRASTAZO', AMAR, f, stroke_width=17 * u, stroke_fill=TINTA)
    s = 168 * u; c = Image.new('RGBA', (s + 40 * u,) * 2); e = ImageDraw.Draw(c); e.rounded_rectangle((20 * u, 20 * u, 20 * u + s, 20 * u + s), 38 * u, ROJO, TINTA, 10 * u); g = letra('lilita-one-latin-400-normal.woff', 150 * u); e.text((20 * u + s / 2, 20 * u + s / 2), '2', CREMA, g, 'mm', stroke_width=8 * u, stroke_fill=TINTA)
    im = im.rotate(2.6, Image.BICUBIC, center=(x, y + 100 * u)); c = c.rotate(-6, Image.BICUBIC); im.alpha_composite(c, (int(x + w + 2 * u), y - 40 * u))
    if lema: d = ImageDraw.Draw(im); d.text((x + 6 * u, y + 262 * u), lema, CREMA, letra('rubik-latin-600-normal.woff', 58 * u), stroke_width=8 * u, stroke_fill=TINTA)
    im = im.crop(im.getbbox()); return im.resize((ancho, im.height * ancho // im.width), Image.LANCZOS)
def pon(fondo, sale, w, h, x, y, ancho, lema='Tú te caes. Ellos graban.'):
    a = Image.open(f'{D}/{fondo}.jpg').convert('RGBA').resize((w, h), Image.LANCZOS); l = logo(ancho, lema); s = Image.new('RGBA', a.size); s.paste((10, 6, 24, 120), (x, y), l.getchannel('A')); a.alpha_composite(s.filter(ImageFilter.GaussianBlur(w / 110))); a.alpha_composite(l, (x, y)); a = a.convert('RGB'); a.save(f'{S}/{sale}', **({'quality': 92} if sale.endswith('jpg') else {})); print(sale, a.size, os.path.getsize(f'{S}/{sale}') // 1024, 'KB')
if __name__ == '__main__': os.makedirs(S, exist_ok=True); pon('itch', 'itch-portada-630x500.png', 630, 500, 14, 14, 470); pon('neon', 'gamejolt-miniatura-1920x1080.jpg', 1920, 1080, 60, 90, 1080); pon('cab_castillo', 'gamejolt-cabecera-2000x500.jpg', 2000, 500, 520, 36, 620)
