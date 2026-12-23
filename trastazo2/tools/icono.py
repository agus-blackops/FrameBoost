#!/usr/bin/env python3
"""Makes the app icon from the pictures of the star that `test/run.sh Hornea icono` leaves in build/."""
import math, os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
os.chdir(os.path.dirname(os.path.abspath(__file__)) + '/..')
L = lambda i: np.asarray(Image.open(f'build/icono{i}.png').convert('RGB')).astype(float)
b, b0, w, w0 = L(0), L(1), L(2), L(3)
a = np.clip(1 - (w - b).mean(2) / np.maximum(1, (w0 - b0).mean(2)), 0, 1); a = np.clip((a - .06) / .88, 0, 1)
c = np.where(a[..., None] > .02, (b - b0 * (1 - a[..., None])) / np.maximum(a[..., None], .02), b)
star = Image.fromarray(np.dstack([np.clip(c, 0, 255), a * 255]).astype(np.uint8), 'RGBA').crop((40, 170, 894, 1024))

def fondo(n):
    """Comic burst: violet rays and a yellow bang behind."""
    s = n * 3; im = Image.new('RGB', (s, s)); d = ImageDraw.Draw(im); cx, cy = s * .5, s * .52; y, x = np.mgrid[0:s, 0:s]
    r = np.hypot(x - cx, y - cy) / s; k = np.clip(r / .72, 0, 1)[..., None]; im = Image.fromarray((np.array([112, 62, 190]) * (1 - k) + np.array([38, 22, 84]) * k).astype(np.uint8)); d = ImageDraw.Draw(im, 'RGBA')
    for i in range(14):
        q = 2 * math.pi * (i + .3) / 14; e = math.pi / 28; d.polygon([(cx, cy), (cx + s * math.cos(q - e), cy + s * math.sin(q - e)), (cx + s * math.cos(q + e), cy + s * math.sin(q + e))], fill=(255, 255, 255, 20))
    def pico(rr, col, g, off):
        p = []; m = 13
        for i in range(m * 2): q = math.pi * i / m + off; v = rr * (1 if i % 2 == 0 else g) * (1 + .07 * math.sin(i * 2.4)); p.append((cx + v * math.cos(q), cy + v * math.sin(q)))
        d.polygon(p, fill=col)
    pico(s * .400, (24, 18, 40, 255), .70, .1); pico(s * .375, (232, 62, 38, 255), .70, .1); pico(s * .300, (255, 196, 44, 255), .68, .1); pico(s * .215, (255, 240, 190, 255), .70, .1)
    return im.resize((n, n), Image.LANCZOS)
def figura(n, k):
    """The star with a sticker outline, k of the width of the icon."""
    m = int(n * k); s = star.resize((m, m), Image.LANCZOS); o = Image.new('RGBA', (n, n)); o.paste(s, (int(n * .5 - m * .5 + n * .0), int(n * .5 - m * .43)), s); al = o.getchannel('A')
    def borde(px, col): t = al.filter(ImageFilter.GaussianBlur(px * .55)).point(lambda v: min(255, max(0, int((v - 18) * 6)))); i = Image.new('RGBA', (n, n), col + (0,)); i.putalpha(t); return i
    r = borde(n * .030, (24, 18, 40)); r.alpha_composite(borde(n * .016, (255, 255, 255))); r.alpha_composite(o); return r

N = 1024; bg = fondo(N).convert('RGBA'); full = bg.copy(); full.alpha_composite(figura(N, 1.12)); masc = Image.new('L', (N, N), 0); ImageDraw.Draw(masc).rounded_rectangle((0, 0, N - 1, N - 1), N * .22, fill=255); red = full.copy(); red.putalpha(masc)
os.makedirs('dist', exist_ok=True); os.makedirs('pc/res', exist_ok=True); red.resize((512, 512), Image.LANCZOS).save('dist/trastazo2-logo-512.png'); red.resize((128, 128), Image.LANCZOS).save('pc/res/icono.png')
red.save('pc/res/trastazo2.ico', sizes=[(16, 16), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)])
fg = figura(N, .78)     # adaptive icon: the launcher only guarantees the middle two thirds
bg2 = Image.new('RGBA', (N, N)); m = int(N * .80); bg2 = fondo(N * 2).resize((int(N * 1.0), int(N * 1.0)), Image.LANCZOS).convert('RGBA')
for q, d in (('mdpi', 1), ('hdpi', 1.5), ('xhdpi', 2), ('xxhdpi', 3), ('xxxhdpi', 4)):
    p = f'android/res/mipmap-{q}'; os.makedirs(p, exist_ok=True); red.resize((int(48 * d),) * 2, Image.LANCZOS).save(p + '/ic_launcher.png'); fg.resize((int(108 * d),) * 2, Image.LANCZOS).save(p + '/ic_fg.png'); bg2.convert('RGB').resize((int(108 * d),) * 2, Image.LANCZOS).save(p + '/ic_bg.png')
prev = Image.new('RGBA', (1024, 512), (200, 200, 205, 255)); prev.alpha_composite(red.resize((480, 480)), (16, 16)); ad = bg2.copy(); ad.alpha_composite(fg); ad = ad.crop((N // 6, N // 6, N * 5 // 6, N * 5 // 6)).resize((480, 480)); mk = Image.new('L', (480, 480), 0); ImageDraw.Draw(mk).ellipse((0, 0, 479, 479), fill=255); ad.putalpha(mk); prev.alpha_composite(ad, (528, 16)); prev.save('build/icono_prueba.png')
