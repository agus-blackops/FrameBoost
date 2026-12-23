#!/usr/bin/env python3
"""Edits the official trailer: montaje.py folder [from to] -> pictures of that part (raw video on stdout); montaje.py folder sonido -> folder/mezcla.wav; montaje.py folder foto t file.png
folder holds what tools/trailer_rueda.sh films (f/) and what test/Banda.java plays (audio/). 120 beats per minute: every cut falls on one."""
import io, math, os, random, subprocess, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter, ImageChops
from fontTools.ttLib import TTFont
R = os.path.dirname(os.path.abspath(__file__)) + '/..'; D = sys.argv[1]; W, H, FPS, FIN = 1920, 1080, 60, 68.0
TINTA, AMAR, ROJO, CREMA, BLANCO = (23, 20, 28), (246, 178, 28), (228, 58, 36), (248, 242, 228), (255, 255, 255)
LILITA, RUBIK = 'lilita-one-latin-400-normal.woff', 'rubik-latin-600-normal.woff'; _f = {}
def letra(n, t):
    if (n, t) not in _f: f = TTFont(f'{R}/tools/fonts/{n}'); f.flavor = None; b = io.BytesIO(); f.save(b); b.seek(0); _f[n, t] = ImageFont.truetype(b, t)
    return _f[n, t]

# ---- the cut: start, end, shot, second of the shot where it starts, how much it is stretched
MONTAJE = [(0, 3.5, 's01', 0, 1), (3.5, 6, 's02', 0, 1), (6, 7.317, 'claqueta', 0, 1), (7.317, 9.117, 's04', 0, 1), (9.117, 11, 's05', 0, 1), (11, 12, 'cinco', 0, 1),
    (12, 12.5, 'l1', 0, 1), (12.5, 13, 'l2', 0, 1), (13, 13.5, 'l3', 0, 1), (13.5, 14, 'l4', 0, 1), (14, 14.5, 'l5', 0, 1), (14.5, 16, 's07', 0, 1), (16, 18, 's08', 0, 1), (18, 20.1, 's09', 0, 1), (20.1, 22, 's10', 0, 1), (22, 24, 's11', 0, 1),
    (24, 26, 's12', 0, 1), (26, 28, 's13', 0, 1), (28, 30, 's14', 0, 1),
    (30, 30.5, 'r1', 0, 1), (30.5, 31, 'r2', 0, 1), (31, 31.5, 'r3', 0, 1), (31.5, 32, 'r4', 0, 1), (32, 32.5, 'r5', 0, 1), (32.5, 33, 'd1', 0, 1), (33, 33.5, 'd2', 0, 1), (33.5, 34, 'd3', 0, 1), (34, 34.5, 'd4', 0, 1), (34.5, 35, 'd5', 0, 1), (35, 36, 'd6', 0, 1), (36, 38.5, 'carteles', 0, 1), (38.5, 40, 'f1', .3, 1), (40, 42, 'f2', .3, 1),
    (42, 44.15, 's15', .15, 1), (44.15, 46, 's24', 0, 1), (46, 47.25, 's18', .5, 1), (47.25, 48, 's16', .1, 1), (48, 50, 's19', 0, 1), (50, 50.5, 's20', .2, 1), (50.5, 51, 's23', .3, 1), (51, 51.5, 's17', .3, 1), (51.5, 52, 's21', .2, 1), (52, 56, 's22', 0, 1), (56, FIN, 'final', 0, 1)]
def plano(t):
    for m in MONTAJE:
        if m[0] <= t + 1e-6 < m[1]: return m
    return MONTAJE[-1]
class Rollo:
    """Frames of a shot, in order."""
    def __init__(s, n): s.p = subprocess.Popen(['ffmpeg', '-v', 'fatal', '-i', f'{D}/f/{n}.mp4', '-vf', f'scale={W}:{H}:in_color_matrix=bt709', '-f', 'rawvideo', '-pix_fmt', 'rgb24', '-'], stdout=subprocess.PIPE); s.i = -1; s.im = None
    def en(s, i):
        while s.i < i:
            b = s.p.stdout.read(W * H * 3)
            if len(b) < W * H * 3: break
            s.im = b; s.i += 1
        return Image.frombuffer('RGB', (W, H), s.im, 'raw', 'RGB', 0, 1).copy()
rollos = {}
def cuadro(n, t):
    if n not in rollos:
        for k in list(rollos): rollos.pop(k).p.kill()
        rollos[n] = Rollo(n)
    return rollos[n].en(int(round(t * FPS)))

# ---- lettering
def recorta(im, m=6): b = im.getbbox(); return im.crop((max(0, b[0] - m), max(0, b[1] - m), min(im.width, b[2] + m), min(im.height, b[3] + m)))
def gordo(txt, t, col=AMAR, sub=None, giro=2.6, fondo=ROJO):
    """Fat poster letters with outline and drop, like the logo; sub: a red label under them."""
    f = letra(LILITA, t); w = int(f.getlength(txt)); im = Image.new('RGBA', (w + t, t * 3)); d = ImageDraw.Draw(im); x, y = t // 2, t // 2; o = max(4, t // 12)
    d.text((x + t // 22, y + t // 15), txt, TINTA + (170,), f, stroke_width=o, stroke_fill=TINTA + (170,)); d.text((x, y), txt, col + (255,), f, stroke_width=o, stroke_fill=TINTA + (255,))
    if sub: g = letra(LILITA, t * 40 // 100); v = int(g.getlength(sub)); X = x + w // 2 - v // 2; Y = y + int(t * 1.22); p = t // 7; d.rounded_rectangle((X - p, Y - p // 2, X + v + p, Y + t * 48 // 100 + p // 2), p, fondo + (255,), TINTA + (255,), max(3, t // 26)); d.text((X, Y), sub, CREMA + (255,), g)
    return recorta(im.rotate(giro, Image.BICUBIC, expand=True))
def suelta(c, t):
    """One letter in two layers of the same size, outline and face, so that a letter never hides its neighbour."""
    f = letra(LILITA, t); o = t // 12; w = int(f.getlength(c)); q = [Image.new('RGBA', (w + t, t * 2)) for _ in range(2)]; x, y = t // 2, t // 3; d = ImageDraw.Draw(q[0]); d.text((x + t // 22, y + t // 15), c, TINTA + (170,), f, stroke_width=o, stroke_fill=TINTA + (170,)); d.text((x, y), c, TINTA + (255,), f, stroke_width=o, stroke_fill=TINTA + (255,)); ImageDraw.Draw(q[1]).text((x, y), c, AMAR + (255,), f); return q
def fino(txt, t, aire=0.0, col=CREMA):
    """Serious letters, spaced out."""
    f = letra(RUBIK, t); w = sum(f.getlength(c) + aire for c in txt); im = Image.new('RGBA', (int(w) + 80, t * 2)); s = Image.new('RGBA', im.size); x = 40.0
    for c in txt: ImageDraw.Draw(im).text((x, t // 3), c, col + (255,), f); x += f.getlength(c) + aire
    s.paste((0, 0, 0, 200), (0, 0), im.getchannel('A')); s = s.filter(ImageFilter.GaussianBlur(9)); s.alpha_composite(s); s.alpha_composite(im); return s
def pega(a, s, cx, cy, k=1.0, al=1.0, giro=0):
    """Sprite centred at a point, scaled, turned and faded."""
    if al <= .003 or k <= .02: return
    if giro: s = s.rotate(giro, Image.BICUBIC, expand=True)
    if abs(k - 1) > .002: s = s.resize((max(1, int(s.width * k)), max(1, int(s.height * k))), Image.BILINEAR)
    m = s.getchannel('A')
    if al < .997: m = m.point(lambda v: int(v * al))
    a.paste(s.convert('RGB'), (int(round(cx - s.width / 2)), int(round(cy - s.height / 2))), m)
_s = {}
def una(k, f):
    if k not in _s: _s[k] = f()
    return _s[k]
def suave(x): x = min(1, max(0, x)); return x * x * (3 - 2 * x)
def golpe(u): return 1 + 1.5 * math.exp(-u * 26) - .07 * math.exp(-u * 9) * math.sin(u * 38)    # slams in and rebounds a little
# fat titles: from, to, text, size, label, x, y, colour
GORDOS = [(8.0, 9.117, '¡ACCIÓN!', 250, None, 960, 890, AMAR), (14.5, 16, '20 ESCENAS', 190, None, 960, 200, AMAR), (18, 20.1, '60 CLAQUETAS', 170, 'POR GANAR', 960, 850, AMAR), (22, 24, 'GRAVEDAD:', 170, 'OPCIONAL', 960, 850, AMAR), (28.5, 30, '¿OTRA TOMA?', 170, None, 960, 890, AMAR),
    (30, 32.5, 'VÍSTELO COMO QUIERAS', 150, None, 960, 915, AMAR), (32.5, 36, 'ELIGE QUIÉN DIRIGE', 105, None, 960, 120, CREMA), (36, 38.5, 'ESTRENA TU PELÍCULA', 150, None, 960, 150, AMAR), (38.6, 40, 'Y A LA CRÍTICA LE ENCANTA', 98, None, 1215, 925, (120, 214, 96)), (40.5, 42, '…O NO.', 190, None, 1215, 890, (240, 92, 70)),
    (42.5, 44.15, 'FÍSICA DE VERDAD', 170, 'MOTOR PROPIO: WALLOP 2', 960, 850, AMAR), (48.5, 50, 'PLATÓ LIBRE', 160, '35 OBJETOS. CERO NORMAS.', 960, 925, AMAR)]
# the directors, with the colour of each one
DIRES = {'d1': ('PILAR TRUENO', 'CLÁSICA', (238, 84, 84)), 'd2': ('RITA MAMPORRO', 'PURO GOLPE', (250, 110, 70)), 'd3': ('GRETA SILENCIO', 'ARTE Y ENSAYO', (232, 232, 238)), 'd4': ('SIMÓN ETRÍA', 'TODO CENTRADO', (242, 176, 186)), 'd5': ('PACO BOBINA', 'SERIE B', (84, 206, 140)), 'd6': ('BRUNO BOMBAZO', 'SUPERPRODUCCIÓN', AMAR)}
PELIS = {'l1': ('OESTE', (232, 144, 42)), 'l2': ('NEÓN', (255, 42, 144)), 'l3': ('CASTILLO', (96, 190, 96)), 'l4': ('LA LUNA', (70, 184, 240)), 'l5': ('PIRATAS', (40, 200, 178))}
FINOS = [(.7, 3.4, 'TODA ESTRELLA DE CINE…', 58, 880), (3.8, 5.9, '…TIENE A ALGUIEN QUE SE CAE POR ELLA.', 58, 880), (24.35, 25.95, 'NINGÚN ESPECIALISTA SUFRIÓ DAÑOS.*', 60, 940), (26.4, 27.9, '* Bueno, uno sí.', 50, 940), (52.6, 53.95, 'TÚ TE CAES.', 76, 1010), (54.1, 55.45, 'ELLOS GRABAN.', 76, 1010)]
def barras(t):    # black bars of the films that take themselves seriously
    if 6 <= t < 7.317: return 0
    if t < 8: return 138
    if t < 8.2: return int(138 * (1 - suave((t - 8) / .2)))
    if 52 <= t < 56: return int(138 * suave((t - 52) / .35))
    return 0
FLASH = [(8.0, .85), (30, .55), (30.5, .3), (31, .3), (31.5, .3), (32, .3), (32.5, .45), (33, .2), (33.5, .2), (34, .2), (34.5, .2), (36, .4), (42.0, .7), (56.0, 1.0), (60.0, .55), (60.5, .35), (64.0, .3)]
TIEMBLA = [(8.0, 16), (11, 8), (35.05, 14), (36, 9), (36.5, 9), (37, 9), (37.5, 9), (38, 12), (40.0, 6), (42.0, 18), (45.3, 10), (56.0, 22), (60.0, 20), (60.5, 16), (64.0, 10), (65.25, 7)]

# ---- the clapperboard
def tablilla():
    k = Image.new('RGBA', (1000, 640)); d = ImageDraw.Draw(k); d.rounded_rectangle((20, 20, 980, 620), 26, (34, 30, 42, 255), CREMA + (255,), 7); f, g = letra(RUBIK, 34), letra(LILITA, 92)
    d.line((20, 220, 980, 220), CREMA + (255,), 5); d.line((20, 420, 980, 420), CREMA + (255,), 5); d.line((500, 220, 500, 420), CREMA + (255,), 5)
    d.text((56, 44), 'PELÍCULA', (170, 162, 180, 255), f); d.text((56, 92), 'TRASTAZO 2', AMAR + (255,), g); d.text((56, 236), 'ESCENA', (170, 162, 180, 255), f); d.text((56, 290), '1', CREMA + (255,), g); d.text((536, 236), 'TOMA', (170, 162, 180, 255), f); d.text((536, 290), '47', CREMA + (255,), g); d.text((56, 436), 'ESPECIALISTA', (170, 162, 180, 255), f); d.text((56, 490), 'TRASTO', CREMA + (255,), g); return k
def palo():
    k = Image.new('RGBA', (1000, 96)); m = Image.new('L', k.size); ImageDraw.Draw(m).rounded_rectangle((20, 6, 980, 90), 14, 255); d = ImageDraw.Draw(k); d.rectangle((0, 0, 1000, 96), CREMA + (255,))
    for x in range(-60, 1100, 150): d.polygon(((x, 96), (x + 75, 96), (x + 135, 0), (x + 60, 0)), (34, 30, 42, 255))
    k.putalpha(m); return k
def claqueta(t):
    a = Image.new('RGB', (W, H), (12, 10, 15)); u = t - 6; y = 335 + 900 * (1 - suave(u / .3)) ** 2; g = 27 * suave((u - .25) / .3); g = g if u < .9 else g * max(0, 1 - ((u - .9) / .1) ** 2); s = una('tab', tablilla); p = una('palo', palo)
    dy = 10 * math.exp(-(u - 1) * 18) * math.cos((u - 1) * 60) if u >= 1 else 0; x0, y0 = 460, y + dy; a.paste(s.convert('RGB'), (int(x0), int(y0)), s.getchannel('A'))
    L = Image.new('RGBA', (1300, 1300)); L.alpha_composite(p, (150, 1000)); L = L.rotate(g, Image.BICUBIC, center=(180, 1080)); a.paste(L.convert('RGB'), (int(x0 - 150), int(y0 - 1000 - 80)), L.getchannel('A')); return a
def rayas(t, c1, c2):
    b = una(('ray', c1), lambda: rayas0(c1, c2)); o = int(t * 260) % 240; return b.crop((o, 0, o + W, H))
def rayas0(c1, c2):
    b = Image.new('RGB', (W + 240, H), c1); d = ImageDraw.Draw(b)
    for x in range(-1200, W + 500, 240): d.polygon(((x, H), (x + 120, H), (x + 120 + 620, 0), (x + 620, 0)), c2)
    return b

# ---- the studio
CARTELES = ['oeste_pilar', 'neon_bruno', 'castillo_simon', 'luna_greta', 'pirata_paco']    # posters made by the game (test/Rodaje.java), in folder/carteles
def cartel(i):
    p = Image.open(f'{D}/carteles/cartel_{CARTELES[i]}.png').convert('RGBA').resize((352, 528), Image.LANCZOS); a = Image.new('RGBA', (420, 596)); ImageDraw.Draw(a).rounded_rectangle((26, 30, 398, 578), 12, (10, 8, 14, 150)); a = a.filter(ImageFilter.GaussianBlur(7)); ImageDraw.Draw(a).rounded_rectangle((26, 26, 393, 569), 10, CREMA + (255,)); a.alpha_composite(p, (34, 34)); return a
def carteles(t):
    a = rayas(t, (74, 44, 104), (66, 38, 94)); u = t - 36
    for i in range(5):
        v = u - i * .5
        if v >= 0: x = 960 + (i - 2) * 362; y = 640 + (i % 2) * 26 + 6 * math.sin(u * 2 + i); pega(a, una(('ca', i), lambda: cartel(i)), 960 + (x - 960) * min(1.5, golpe(v)), y, golpe(v), 1, (-4, 3, -2.5, 3.5, -3)[i] + 1.2 * math.sin(u * 1.7 + i * 2))
    return a
def critica(a, u, d):
    """The screen of the reviews, closing in on the marks."""
    z = 1 + .24 * suave(u / d * 1.15); w, h = W / z, H / z; X = (W - w) * .97; Y = (H - h) * .10; return a.resize((W, H), Image.BICUBIC, box=(X, Y, X + w, Y + h))
def estilo(n, a, t):
    """Every director sees the world in their own way, as in the game."""
    if n == 'd3': g = np.asarray(a.convert('L')).astype(np.float32); g = np.clip((g - 118) * 1.12 + 112, 0, 255) + np.random.default_rng(int(t * 60)).normal(0, 7, g.shape); return Image.fromarray(np.clip(g, 0, 255).astype(np.uint8)).convert('RGB')
    if n == 'd4': return Image.blend(a, Image.new('RGB', a.size, (255, 196, 190)), .20)
    if n == 'd5':
        b = np.asarray(a).astype(np.float32); b = np.stack([np.roll(b[..., 0], 9, 1), b[..., 1], np.roll(b[..., 2], -9, 1)], -1); b[::4] *= .72; b[1::4] *= .86; k = int(t * 900) % H; b[k:k + 46] = np.roll(b[k:k + 46], 34, 1) * 1.15 + 14; a = Image.fromarray(np.clip(b, 0, 255).astype(np.uint8)); ImageDraw.Draw(a).text((70, 60), 'PLAY', CREMA, letra(RUBIK, 64)); ImageDraw.Draw(a).polygon(((262, 72), (262, 122), (306, 97)), CREMA)
    return a

# ---- the end card
def logo(ancho):
    import importlib.util as iu; q = iu.spec_from_file_location('portadas', f'{R}/tools/portadas.py'); m = iu.module_from_spec(q); q.loader.exec_module(m); return m.logo(ancho, None)
def marca(n, col, txt):
    """A store's own symbol with its name."""
    p = subprocess.run(['rsvg-convert', '-h', '104', f'{R}/tools/marcas/{n}.svg'], capture_output=True, check=True).stdout; i = Image.open(io.BytesIO(p)).convert('RGBA'); f = letra(RUBIK, 68); w = int(f.getlength(txt)); im = Image.new('RGBA', (i.width + w + 130, 160)); d = ImageDraw.Draw(im); d.rounded_rectangle((3, 3, im.width - 4, 156), 34, (18, 15, 23, 235), col + (255,), 5)
    im.paste(col + (255,), (42, 28), i.getchannel('A')); d.text((42 + i.width + 32, 80), txt, BLANCO + (255,), f, 'lm'); return im
def letrita():
    L = ['Windows 10 y 11  ·  Android 13 o superior  ·  Linux y macOS (con Java)', 'Todas las imágenes están hechas con Wallop 2, el motor del juego, y cámaras de cine. Ningún especialista virtual ha cobrado por este tráiler.', 'Trastazo 2 © 2026. Los nombres y logotipos de itch.io y Game Jolt son marcas de sus respectivos propietarios.']
    im = Image.new('RGBA', (W, 150)); d = ImageDraw.Draw(im)
    for k, x in enumerate(L): d.text((W / 2, 24 + k * 44), x, (CREMA if k == 0 else (190, 182, 198)) + (255,), letra(RUBIK, 32 if k == 0 else 24), 'mm')
    return im
def telon():
    """Behind the end card: the last picture of the walk, out of focus."""
    p = subprocess.run(['ffmpeg', '-v', 'error', '-sseof', '-0.6', '-i', f'{D}/f/s22.mp4', '-frames:v', '1', '-f', 'image2pipe', '-c:v', 'png', '-'], capture_output=True).stdout; a = Image.open(io.BytesIO(p)).convert('RGB').resize((W + 200, H + 113)).filter(ImageFilter.GaussianBlur(26)); n = np.asarray(a).astype(np.float32); y, x = np.mgrid[0:n.shape[0], 0:n.shape[1]].astype(np.float32); q = ((x / n.shape[1] - .5) ** 2 * 1.6 + (y / n.shape[0] - .5) ** 2 * 2.2); k = np.clip(.62 - q * .95, .10, 1)[..., None]; n = n * k * np.array([1, .78, .72]) + np.array(TINTA) * (1 - k) * .8; return Image.fromarray(np.clip(n, 0, 255).astype(np.uint8))
_r = random.Random(3); CHISPAS = [(_r.random() * W, _r.random(), .5 + _r.random(), 2 + _r.random() * 5, _r.random() * 6) for _ in range(90)]
def final(t):
    b = una('telon', telon); o = una('oscuro', lambda: Image.eval(una('telon', telon), lambda v: int(v * .6))); f = suave((t - 47.6) / .5); a = (Image.blend(b, o, f) if 0 < f < 1 else (o if f >= 1 else b)); u = t - 44; dx = int(100 + 60 * math.sin(u * .18)); a = a.crop((dx, 40 + int(20 * math.sin(u * .23)), dx + W, 40 + int(20 * math.sin(u * .23)) + H)); d = ImageDraw.Draw(a)
    for x, y, v, r, h in CHISPAS: Y = H * (1 - (y + u * .12 * v) % 1); X = x + 40 * math.sin(u * v + h); r *= 1 if t < 48 else suave((880 - Y) / 90); q = .5 + .5 * math.sin(u * 5 * v + h); d.ellipse((X - r / 2, Y - r / 2, X + r / 2, Y + r / 2), (255, int(110 + 110 * q), int(30 + 60 * q)))
    L = una('logo', lambda: logo(1240)); m = suave((t - 47.55) / .42); pega(a, L, 960, 520 + (150 - 520) * m, golpe(u) * (1 + .012 * u * (1 - m)) * (1 + (.47 - 1) * m))
    if t >= 48:
        T = 330; F = letra(LILITA, T); x = 960 - F.getlength('OUT NOW') / 2
        for capa in (0, 1):
            X0 = x
            for k, c in enumerate('OUT NOW'):
                w = F.getlength(c); v = t - (48 if k < 3 else 48.5)
                if c != ' ' and v >= 0:
                    z = golpe(v); X, Y, G = X0 + w / 2, 500, 0
                    if k == 6 and t > 53.25: q = t - 53.25; G = -(15 - 15 * math.exp(-q * 3.2) * math.cos(q * 15)); Y += 26 * suave(q / .12); X += 10 * suave(q / .12)    # the last letter comes loose
                    pega(a, una(('g', c), lambda: suelta(c, T))[capa], 960 + (X - 960) * z, Y, z, 1, G)
                X0 += w
    I, J = una('itch', lambda: marca('itchdotio', (250, 92, 92), 'itch.io')), una('jolt', lambda: marca('gamejolt', (204, 255, 0), 'Game Jolt')); tot = I.width + J.width + 60; x = 960 - tot / 2
    if t >= 49: pega(a, I, x + I.width / 2, 790, golpe(t - 49))
    if t >= 49.5: pega(a, J, x + I.width + 60 + J.width / 2, 790, golpe(t - 49.5))
    if t >= 50: pega(a, una('mini', letrita), 960, 975 + 14 * (1 - suave((t - 50) / .5)), 1, suave((t - 50) / .5))
    return a

def pinta(t):
    ini, fin, n, e, k = plano(t); u = t - ini
    if n == 'claqueta': a = claqueta(t)
    elif n == 'cinco': a = rayas(t, AMAR, (238, 160, 18)); pega(a, una('5', lambda: gordo('5 PELÍCULAS', 300, CREMA, None)), 960, 540, golpe(u) * (1 + u * .05))
    elif n == 'final': a = final(t - 12)    # its own clock: the name at 44, OUT NOW at 48
    elif n == 'carteles': a = carteles(t)
    elif n in ('f1', 'f2'): a = critica(cuadro(n, e + u / k), u, fin - ini)
    elif n in DIRES: a = estilo(n, cuadro(n, e + u / k), t)
    else: a = cuadro(n, e + u / k)
    z = 1.0; dx = dy = 0.0
    if 8 <= t < 24 or 30 <= t < 52:
        if n not in ('claqueta', 'cinco', 'final', 'carteles', 'f1', 'f2'): z += .05 * math.exp(-u * 14)
    for q, f in TIEMBLA:
        if q <= t < q + .6: v = f * math.exp(-(t - q) * 9); dx += v * math.sin(t * 97); dy += v * math.cos(t * 83); z = max(z, 1 + 2.2 * v / H)
    if z > 1.0005: w, h = W / z, H / z; X, Y = (W - w) / 2 + dx / z, (H - h) / 2 + dy / z; X = min(max(0, X), W - w); Y = min(max(0, Y), H - h); a = a.resize((W, H), Image.BICUBIC, box=(X, Y, X + w, Y + h))
    if n in PELIS: q, c = PELIS[n]; pega(a, una(('p', n), lambda: gordo(q, 230, c)), 960, 850, golpe(u))
    if n in DIRES: q, x, c = DIRES[n]; pega(a, una(('d', n), lambda: gordo(q, 150, c, x)), 960, 880, golpe(u))
    for p, q, txt, s, sub, x, y, c in GORDOS:
        if p <= t < q: v = t - p; w = q - t; pega(a, una(('t', txt), lambda: gordo(txt, s, c, sub)), x, y, golpe(v) * (1 + v * .02) * (1 + 1.2 * max(0, 1 - w / .08)), min(1, w / .08))
    b = barras(t)
    if b: a.paste((0, 0, 0), (0, 0, W, b)); a.paste((0, 0, 0), (0, H - b, W, H))
    for p, q, txt, s, y in FINOS:
        if p <= t < q: v = t - p; pega(a, una(('f', txt), lambda: fino(txt, s, 4 if txt[0] != '*' else 0)), 960, y, 1 + v * .018, suave(v / .35) * suave((q - t) / .25))
    for q, f in FLASH:
        if q <= t < q + .5: v = f * math.exp(-(t - q) * 11); a = Image.blend(a, Image.new('RGB', a.size, (255, 246, 226)), v)
    v = min(1, t / .8) * min(1, max(0, FIN - .05 - t) / .6)
    return a if v >= 1 else Image.eval(a, lambda x: int(x * suave(v)))

# ---- sound
def sonido():
    HZ = 44100; N = int(FIN * HZ); mus = np.fromfile(f'{D}/audio/musica.pcm', '<i2').reshape(-1, 2).astype(np.float32)[:N] / 32768; tt = np.arange(N) / HZ; efe = np.zeros((N, 2), np.float32); rng = np.random.default_rng(4); onda = {}
    def on(n):
        if n not in onda: onda[n] = np.fromfile(f'{D}/audio/onda_{n}.pcm', '<i2').astype(np.float32) / 32768
        return onda[n]
    def pon(x, t, l, r, ritmo=1.0, corta=None):
        if ritmo != 1: x = np.interp(np.arange(0, len(x) - 1, ritmo), np.arange(len(x)), x).astype(np.float32)
        i = int(t * HZ); x = x[:max(0, N - i)].copy()
        if corta is not None: c = int((corta - t) * HZ); g = int(.22 * HZ); x[c + g:] = 0; q = x[max(0, c):c + g]; q *= np.linspace(1, 0, g)[:len(q)]
        efe[i:i + len(x), 0] += x * l; efe[i:i + len(x), 1] += x * r
    n = 0
    for ini, fin, s, e, k in MONTAJE:
        if s in ('claqueta', 'cinco', 'final', 'carteles', 'f1', 'f2'): continue
        ult = {}
        for L in open(f'{D}/f/{s}.txt'):
            t, nom, l, r, tono, vel = L.split(); t, l, r, tono, vel = map(float, (t, l, r, tono, vel)); T = ini + (t - e) * k
            if T < ini - 1e-6 or T >= fin or nom in ('logro', 'claqueta', 'accion', 'corten', 'fanfarria', 'punto', 'clic') or T - ult.get(nom, -9) < .055 or max(l, r) < .02: continue
            ult[nom] = T; g = 1.0 if nom in ('explosion', 'canon', 'cristal') else .8; pon(on(nom), T, l * g, r * g, tono * (.6 + .4 * vel), None if nom in ('explosion', 'canon') and fin != 24 else fin); n += 1
    def bum(t, v, f=46): d = np.arange(int(2.2 * HZ)) / HZ; x = np.sin(2 * np.pi * (f * d + f * 1.6 / 14 * (1 - np.exp(-d * 14)))) * np.exp(-d * 3.4) + .5 * np.convolve(rng.standard_normal(len(d)), np.ones(60) / 60, 'same') * 3 * np.exp(-d * 6); pon((np.tanh(x * 1.5) * .7).astype(np.float32), t, v, v)
    def sube(a, b, v): d = np.arange(int((b - a) * HZ)) / ((b - a) * HZ); r = rng.standard_normal(len(d)); q = np.diff(r, prepend=0); x = (np.convolve(r, np.ones(24) / 24, 'same') * 1.6 * (1 - d) + q * .35 * d) * d ** 2.2 + .22 * np.sin(np.cumsum(2 * np.pi * (140 + 900 * d ** 2) / HZ)) * d ** 2; pon(x.astype(np.float32), a, v, v)
    def fiu(t, v): d = np.arange(int(.32 * HZ)) / (.32 * HZ); r = rng.standard_normal(len(d)); x = np.convolve(r, np.ones(10) / 10, 'same') * np.sin(np.pi * d) ** 2; pon(x.astype(np.float32), t - .16, v, v)
    for t, v in ((.6, .5), (3.5, .6), (6, .45), (8, .9), (11, .5), (30, .5), (32.5, .4), (36, .35), (36.5, .35), (37, .35), (37.5, .35), (38, .45), (42, .9), (56, 1.0), (60, .95), (60.5, .8), (64, .6)): bum(t, v)
    for a, b, v in ((6.1, 8, .5), (29, 30, .4), (41.4, 42, .35), (54.2, 56, .55), (59, 60, .45)): sube(a, b, v)
    for t in (11, 12, 12.5, 13, 13.5, 14, 14.5, 18, 22, 28.5, 30, 30.5, 31, 31.5, 32, 32.5, 33, 33.5, 34, 34.5, 36, 36.5, 37, 37.5, 38, 38.6, 40, 42.5, 48.5, 50, 50.5, 51, 51.5, 61, 61.5): fiu(t, .5)
    pon(on('claqueta'), 7.0, 1, 1); pon(on('accion'), 7.08, .55, .55); pon(on('corten'), 24.0, .5, .5); pon(on('claqueta'), 29.5, .9, .9); pon(on('accion'), 29.55, .5, .5); pon(on('punto'), 61, .5, .5); pon(on('punto'), 61.5, .5, .5, 1.12); pon(on('crac'), 65.25, .9, .9); pon(on('muelle'), 65.32, .5, .5); pon(on('ay2'), 65.7, .6, .6); pon(on('viento'), 0, .25, .25)
    for i in range(5): pon(on('clic'), 30 + i * .5, .7, .7); pon(on('blando'), 36 + i * .5, .8, .8, .9 + i * .05)
    pon(on('aplauso'), 38.6, .55, .55, 1, 39.9); pon(on('logro'), 39.3, .4, .4); pon(on('no'), 40.5, .5, .5); pon(on('blando'), 40.55, 1, 1, .7)
    g = np.interp(tt, [0, 7.4, 7.5, 7.98, 8, 23.9, 24, 29.9, 30, 41.9, 42, 51.9, 52, 55.9, 56, 59.9, 60, FIN], [1.5, 1.5, .5, .5, 1, 1, 1.1, 1.1, 1.15, 1.15, 1.05, 1.05, 1.5, 1.7, 1.5, 1.5, 1.08, 1.08]).astype(np.float32); env = np.abs(efe).max(1); w = int(.05 * HZ); env = np.convolve(env, np.ones(w) / w, 'same'); agacha = 1 / (1 + .5 * np.clip(env - .15, 0, 1))    # the music steps back when something blows up
    x = mus * (g * agacha)[:, None] * 1.25 + np.tanh(efe * .8) * .62; f = np.clip((FIN - .1 - tt) / .8, 0, 1); x *= f[:, None]; print('efectos', n, 'pico', float(np.abs(x).max())); (x * .5).astype('<f4').tofile(f'{D}/mezcla.pcm')
    base = ['ffmpeg', '-hide_banner', '-y', '-f', 'f32le', '-ar', '44100', '-ac', '2', '-i', f'{D}/mezcla.pcm', '-af']; cad = 'highpass=f=28,acompressor=threshold=-20dB:ratio=2.4:attack=15:release=180:makeup=1'
    r = subprocess.run(base + [cad + ',ebur128', '-f', 'null', '-'], capture_output=True, text=True).stderr; lufs = float(r.rsplit('I:', 1)[1].split()[0]); sube_db = -14 - lufs; print('sonaba a', lufs, 'LUFS')
    subprocess.run(base + [f'{cad},volume={sube_db:.2f}dB,aresample=192000,alimiter=limit=0.7:attack=3:release=60:level=false,aresample=48000', '-ar', '48000', f'{D}/mezcla.wav'], check=True, stderr=subprocess.DEVNULL)

if __name__ == '__main__':
    if sys.argv[2] == 'sonido': sonido()
    elif sys.argv[2] == 'foto': pinta(float(sys.argv[3])).save(sys.argv[4])
    else:
        for i in range(int(round(float(sys.argv[2]) * FPS)), int(round(float(sys.argv[3]) * FPS))): sys.stdout.buffer.write(pinta(i / FPS).tobytes())
