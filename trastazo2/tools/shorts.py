#!/usr/bin/env python3
"""Edits the vertical videos (1080x1920, 60 fps) for YouTube Shorts and the like: shorts.py folder name file.mp4 (picture and sound); shorts.py folder name foto t file.png; shorts.py folder nombres
folder holds the shots of tools/shorts.txt (f/), the sounds and themes of test/Banda.java (audio/) and ficha.png, the reviews screen in 4K. Lettering and stores' badges come from tools/montaje.py.
Every cut falls on a beat of the theme. Nothing to read goes under y=1450 or at the right edge: the app draws its own buttons there."""
import importlib.util, math, os, subprocess, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
s_ = importlib.util.spec_from_file_location('montaje', os.path.dirname(os.path.abspath(__file__)) + '/montaje.py'); M = importlib.util.module_from_spec(s_); s_.loader.exec_module(M)
D = sys.argv[1]; W, H, FPS = 1080, 1920, 60; M.W, M.H, M.D = W, H, D
AMAR, CREMA, ROJO, VERDE = M.AMAR, M.CREMA, (240, 92, 70), (120, 214, 96)

# a cut: seconds, shot (or fin, nota, prensa, abuela), second of the shot where it starts, titles (from, to or None, text with / between lines, size, y or (x, y), colour, label)
def n5(k, txt, col=AMAR, de=0): return [(de, None, str(k), 330, 330, CREMA, None), (de, None, txt, 150, 1330, col, None)]
o, c, g, v = 60 / 104, 60 / 132, 60 / 100, 60 / 112
TRAJES = ['VAQUERO', 'PUNKI', 'VIKINGO', 'POLLO ESPACIAL', 'SANDÍA CON ALAS', 'ESQUELETO ELEGANTE', 'PAYASO DE FIESTA', 'REY EN LLAMAS']
SHORTS = {
    'Short1-Top5': dict(musica=[(0, 'oeste')], cortes=[(6 * o, 'a1', 0, [(0, 3 * o, 'TOP 5/TRASTAZOS', 210, 420, AMAR, None)] + n5(5, 'LA VENTANA', de=3 * o)), (4 * o, 'a2', 0, n5(4, 'EL CAÑÓN')), (3 * o, 'a3', 0, [(.25, None, 'FRENOS:', 170, 1290, AMAR, 'NO INCLUIDOS')]),
        (5 * o, 'a4', 0, n5(3, 'LA CAMPANA')), (6 * o, 'a5', 0, n5(2, 'EL DEPÓSITO')), (3 * o, 'a6', 0, n5(1, 'LA PLAYA')), (6 * o, 'a8', 0, []), (4 * o, 'a7', 0, [(2 * o, None, '¿OTRA TOMA?', 160, 1330, AMAR, None)]), (5 * o, 'fin', '¿CUÁL FUE/EL MEJOR?', [])],
        metros=[(6, 'a6', 330, None)]),
    'Short2-Cero-por-ciento': dict(musica=[(0, 'luna')], cortes=[(4 * g, 'b1', 0, [(0, None, 'HICE UNA PELÍCULA/EN LA LUNA', 130, 340, AMAR, None)]), (4 * g, 'g2', 1.3, [(0, None, 'DI TODO DE MÍ', 140, 340, AMAR, None)]), (4 * g, 'b2', 0, [(0, None, 'EL DIRECTOR QUERÍA/EXPLOSIONES', 130, 340, ROJO, None)]),
        (4 * g, 'b4', 0, [(.6, None, 'NO HUBO EXPLOSIONES.', 0, 420, CREMA, None)]), (5 * g, 'nota', 0, [(0, None, 'Y LA CRÍTICA DIJO…', 115, 250, CREMA, None)]), (5 * g, 'prensa', 0, [(0, None, 'LA PRENSA', 150, 400, ROJO, None), (1.7 * g, None, 'CERO EXPLOSIONES.', 110, 1090, CREMA, None), (2.9 * g, None, 'QUIERO HABLAR CON/EL ENCARGADO.', 110, 1280, CREMA, None)]), (5 * g, 'abuela', 0, [(0, None, 'PERO MI ABUELA…', 125, 400, VERDE, None), (1.9 * g, None, 'HA IDO A VERLA/ONCE VECES.', 135, 1190, CREMA, None)]),
        (3 * g, 'b5', 0, [(0, None, '¡GRACIAS,/ABUELA!', 170, 350, AMAR, None)]), (5 * g, 'fin', '¿TÚ LA VERÍAS?', [])]),
    'Short3-Elige-traje': dict(musica=[(0, 'neon')], cortes=[(4 * v, f'c{i + 1}', 0, [(0, None, str(i + 1), 300, (165, 480), CREMA, None), (0, None, x, 125, 1360, AMAR, None)]) for i, x in enumerate(TRAJES)] + [(6 * v, 'fin', 'ESCRIBE/TU NÚMERO', [])], siempre=[(0, 32 * v, '¿CUÁL TE PONDRÍAS?', 115, 250, AMAR, None)]),
    'Short4-Llueven-pianos': dict(musica=[(0, 'castillo')], cortes=[(6 * c, 'e1', 0, [(0, None, 'EL TIEMPO HOY:', 125, 290, CREMA, None), (3 * c, None, 'PIANOS', 270, 500, AMAR, None)]), (6 * c, 'e2', 0, [(0, None, 'PARAGUAS:', 170, 330, AMAR, 'NO SIRVE')]), (6 * c, 'e3', 0, [(0, None, 'SENSACIÓN TÉRMICA:', 115, 290, CREMA, None), (3 * c, None, '¡AY!', 270, 500, ROJO, None)]),
        (6 * c, 'e4', 0, [(0, None, 'TRASTO:', 170, 330, AMAR, 'NI UN RASGUÑO')]), (6 * c, 'fin', '¿QUÉ LLUEVE/MAÑANA?', [])]),
    'Short5-Tierra-o-Luna': dict(musica=[(0, 'castillo'), (10 * c, 'luna')], cortes=[(10 * c, 'g1', 0, [(0, 3 * c, '¿DÓNDE SE VUELA/MÁS LEJOS?', 135, 380, AMAR, None), (3 * c, None, 'LA TIERRA', 140, 1410, VERDE, None)]), (11 * g, 'g2', 0, [(0, None, 'LA LUNA', 150, 1330, (120, 200, 250), 'LA TIERRA: 22 M')]), (5 * g, 'fin', '¿Y AHORA/ADÓNDE?', [])],
        metros=[(0, 'g1', 330, 3 * c), (1, 'g2', 330, 0)]),
}
if sys.argv[2] == 'nombres': print('\n'.join(SHORTS)); sys.exit()
S = SHORTS[sys.argv[2]]; C = S['cortes']; INI = [sum(x[0] for x in C[:i]) for i in range(len(C) + 1)]; FIN = INI[-1]
def oido(n):    # what is heard in a shot
    p = f'{D}/f/{n}.txt'; return [(float(a), b, *map(float, r)) for a, b, *r in (L.split() for L in open(p))] if os.path.exists(p) else []
GOLPES = [(INI[i] + t - x[2], 26 if q == 'explosion' else 16) for i, x in enumerate(C) if x[1] not in ('fin', 'nota', 'prensa', 'abuela') for t, q, l, r, *_ in oido(x[1]) if q in ('explosion', 'canon', 'piano') and max(l, r) > .12 and x[2] <= t < x[2] + x[0]]
POS = {n: [list(map(float, L.split())) for L in open(f'{D}/f/{n}.pos')] for _, n, _, _ in S.get('metros', [])}
for i, *_ in S.get('metros', []): POS.setdefault(C[i][1], [list(map(float, L.split())) for L in open(f'{D}/f/{C[i][1]}.pos')])

def bloque(txt, t, col, sub):
    """Lines of fat letters, one under the other, never wider than the picture."""
    if t == 0: return M.fino(txt, 62, 3)
    q = [];
    for k, x in enumerate(L := txt.split('/')): z = min(t, int(t * 930 / max(1, M.letra(M.LILITA, t).getlength(x)))); q.append(M.gordo(x, z, col, sub if k == len(L) - 1 else None))
    paso = min(int(i.height * .86) for i in q) if len(q) > 1 else 0; im = Image.new('RGBA', (max(i.width for i in q), paso * (len(q) - 1) + q[-1].height))
    for k, i in enumerate(q): im.alpha_composite(i, ((im.width - i.width) // 2, k * paso))
    return im
def carta(b, w):
    """A piece of the reviews screen with its round corners."""
    i = Image.open(f'{D}/ficha.png').convert('RGB').crop([2 * x for x in b]); m = Image.new('L', i.size, 0); ImageDraw.Draw(m).rounded_rectangle((2, 2, i.width - 3, i.height - 3), 36, 255); i.putalpha(m); i = i.resize((w, w * i.height // i.width), Image.LANCZOS)
    a = Image.new('RGBA', (i.width + 60, i.height + 60)); ImageDraw.Draw(a).rounded_rectangle((34, 40, i.width + 30, i.height + 36), 34, (8, 6, 12, 190)); a = a.filter(ImageFilter.GaussianBlur(10)); a.alpha_composite(i, (30, 30)); return a
def estudio(n, t, u):
    a = M.rayas(t, (74, 44, 104), (66, 38, 94)); p = M.una('cartel', lambda: carta((142, 32, 760, 950), 640))
    if n == 'nota':
        M.pega(a, p, 540, 800, M.golpe(u) * (1 + u * .015), 1, -2.5 + math.sin(t * 1.4))
        if u >= 3 * g * .7: M.pega(a, M.una('cero', lambda: carta((812, 156, 1155, 324), 800)), 500, 1270, M.golpe(u - 3 * g * .7), 1, 2)
        return a
    e = .8 * g
    if u >= e: M.pega(a, M.una(n, lambda: carta((1355, 795, 1877, 989) if n == 'prensa' else (813, 583, 1335, 777), 940)), 540, 790, M.golpe(u - e) * (1 + (u - e) * .012), 1, -1.2 if n == 'prensa' else 1.2)
    return a
def final(t, u, pregunta):
    n = [x for x in C if os.path.exists(f'{D}/f/{x[1]}.mp4')][-1]
    def telon():
        a = ultimo(n[1], n[2] + n[0] - 1 / FPS).resize((W + 120, H + 214)).filter(ImageFilter.GaussianBlur(24)); return Image.eval(a, lambda x: int(x * .5))
    b = M.una('telon', telon); x = 60 + int(40 * math.sin(u * .5)); a = b.crop((x, 100, x + W, 100 + H)); d = ImageDraw.Draw(a)
    for X, y, w, r, h in M.CHISPAS[:60]: X = (X * W / 1920 + 30 * math.sin(u * w + h)); Y = H * (1 - (y + u * .10 * w) % 1); q = .5 + .5 * math.sin(u * 5 * w + h); d.ellipse((X - r / 2, Y - r / 2, X + r / 2, Y + r / 2), (255, int(110 + 110 * q), int(30 + 60 * q)))
    M.pega(a, M.una('pre', lambda: bloque(pregunta, 165, CREMA, None)), 540, 430, M.golpe(u)); k = u - .45
    if k >= 0: M.pega(a, M.una('logo', lambda: M.logo(880)), 540, 840, M.golpe(k) * (1 + .012 * k))
    if k >= .4: M.pega(a, M.una('gratis', lambda: M.gordo('GRATIS EN PC Y ANDROID', 84, AMAR, None, 0)), 540, 1060, M.golpe(k - .4))
    I, J = M.una('itch', lambda: M.marca('itchdotio', (250, 92, 92), 'itch.io')), M.una('jolt', lambda: M.marca('gamejolt', (204, 255, 0), 'Game Jolt')); z = .86; x = 540 - (I.width + J.width + 40) * z / 2
    if k >= .7: M.pega(a, I, x + I.width * z / 2, 1210, z * M.golpe(k - .7)); M.pega(a, J, x + (I.width + 40 + J.width / 2) * z, 1210, z * M.golpe(k - .7))
    if k >= .95: M.pega(a, M.una('enl', lambda: M.fino('ENLACE EN EL CANAL', 46, 4)), 540, 1345, 1, M.suave((k - .95) / .3))
    return a
def ultimo(n, t):
    if n in M.rollos: return M.cuadro(n, t)
    p = subprocess.run(['ffmpeg', '-v', 'error', '-ss', f'{t:.3f}', '-i', f'{D}/f/{n}.mp4', '-frames:v', '1', '-f', 'rawvideo', '-pix_fmt', 'rgb24', '-'], capture_output=True).stdout; return Image.frombytes('RGB', (W, H), p[:W * H * 3]) if p else ultimo(n, t - .05)

def pinta(t):
    i = max(k for k in range(len(C)) if INI[k] <= t + 1e-6); d, n, e, tit = C[i]; u = t - INI[i]
    if n == 'fin': a = final(t, u, e)
    elif n in ('nota', 'prensa', 'abuela'): a = estudio(n, t, u)
    else: a = M.cuadro(n, e + u)
    z = 1.0; dx = dy = 0.0
    if i and n not in ('fin', 'nota', 'prensa', 'abuela', 'b4'): z += .06 * math.exp(-u * 13)
    for q, f in GOLPES:
        if q <= t < q + .6: k = f * math.exp(-(t - q) * 9); dx += k * math.sin(t * 97); dy += k * math.cos(t * 83); z = max(z, 1 + 2.4 * k / W)
    if z > 1.0005: w, h = W / z, H / z; X, Y = (W - w) / 2 + dx / z, (H - h) / 2 + dy / z; X = min(max(0, X), W - w); Y = min(max(0, Y), H - h); a = a.resize((W, H), Image.BICUBIC, box=(X, Y, X + w, Y + h))
    for p, q, *r in [(INI[i] + p, INI[i] + (d if q is None else q), *r) for p, q, *r in tit] + S.get('siempre', []):
        if p - 1e-6 <= t < q - 1e-6: txt, s, y, col, sub = r; k = t - p; M.pega(a, M.una((txt, s, col), lambda: bloque(txt, s, col, sub)), *(y if isinstance(y, tuple) else (540, y)), (M.golpe(k) if s else 1) * (1 + min(k, 3) * .015), 1 if s else M.suave(k / .3))
    for m, base, y, de in S.get('metros', []):    # how far the star has flown, measured in the game
        if m == i and u >= (de or 0): b, L = POS[base][0], POS[n]; p = L[min(len(L) - 1, int(round((e + u) * FPS)))]; m = int(round(math.hypot(p[1] - b[1], p[3] - b[3]))); M.pega(a, M.una(('m', m), lambda: M.gordo(f'{m} M', 260, CREMA, None)), 540, y)
    if i and n != 'b4' and u < .4: a = Image.blend(a, Image.new('RGB', a.size, (255, 246, 226)), .38 * math.exp(-u * 13))
    return a

def sonido(sale):
    HZ = 44100; N = int(FIN * HZ); mus = np.zeros((N, 2), np.float32); efe = np.zeros((N, 2), np.float32); rng = np.random.default_rng(4); tt = np.arange(N) / HZ; onda = {}; Q = S['musica'] + [(FIN, None)]
    for (t, n), (f, _) in zip(Q, Q[1:]): x = np.fromfile(f'{D}/audio/tema_{n}.pcm', '<i2').reshape(-1, 2).astype(np.float32) / 32768; i, j = int(t * HZ), min(N, int(f * HZ)); mus[i:j] = np.resize(x, (j - i, 2)) if len(x) < j - i else x[:j - i]; w = min(400, j - i); mus[j - w:j] *= np.linspace(1, 0, w)[:, None]
    def on(n):
        if n not in onda: onda[n] = np.fromfile(f'{D}/audio/onda_{n}.pcm', '<i2').astype(np.float32) / 32768
        return onda[n]
    def pon(x, t, l, r, ritmo=1.0, corta=None):
        if ritmo != 1: x = np.interp(np.arange(0, len(x) - 1, ritmo), np.arange(len(x)), x).astype(np.float32)
        i = max(0, int(t * HZ)); x = x[:max(0, N - i)].copy()
        if corta is not None: q = int((corta - t) * HZ); k = int(.22 * HZ); x[q + k:] = 0; y = x[max(0, q):q + k]; y *= np.linspace(1, 0, k)[:len(y)]
        efe[i:i + len(x), 0] += x * l; efe[i:i + len(x), 1] += x * r
    def bum(t, w): d = np.arange(int(1.6 * HZ)) / HZ; x = np.sin(2 * np.pi * (46 * d + 5.3 * (1 - np.exp(-d * 14)))) * np.exp(-d * 4) + np.convolve(rng.standard_normal(len(d)), np.ones(60) / 60, 'same') * 1.5 * np.exp(-d * 7); pon((np.tanh(x * 1.5) * .7).astype(np.float32), t, w, w)
    def fiu(t, w): d = np.arange(int(.3 * HZ)) / (.3 * HZ); x = np.convolve(rng.standard_normal(len(d)), np.ones(10) / 10, 'same') * np.sin(np.pi * d) ** 2; pon(x.astype(np.float32), t - .15, w, w)
    for i, (d, n, e, tit) in enumerate(C):
        a, z = INI[i], INI[i + 1]; ult = {}
        if i: fiu(a, .5)
        if n not in ('fin', 'nota', 'prensa', 'abuela'):
            for t, q, l, r, tono, vel in oido(n):
                T = a + t - e
                if T < a - 1e-6 or T >= z or q in ('logro', 'claqueta', 'accion', 'corten', 'fanfarria', 'punto', 'clic') or T - ult.get(q, -9) < .055 or max(l, r) < .02: continue
                ult[q] = T; k = 1.0 if q in ('explosion', 'canon', 'cristal') else .8; pon(on(q), T, l * k, r * k, tono * (.6 + .4 * vel), None if q in ('explosion', 'canon') else z)
        for p, q, txt, s, *_ in tit:
            if s: pon(on('blando'), a + p, .7, .7, 1.05)
        if n == 'fin': bum(a, .7); bum(a + .45, .6); pon(on('punto'), a + 1.15, .45, .45)
        if n == 'nota': pon(on('no'), a + 2.1 * g, .8, .8); bum(a + 2.1 * g, .8)
        if n == 'prensa': pon(on('blando'), a + .8 * g, 1, 1, .8); pon(on('ay2'), a + 3.4 * g, .6, .6)
        if n == 'abuela': pon(on('logro'), a + .8 * g, .6, .6); pon(on('aplauso'), a + 1.2 * g, .5, .5, 1, z + 3 * g)
        if n == 'b4': pon(on('viento'), a, .8, .8, 1, z)
        if n[0] == 'c': pon(on('clic'), a, .7, .7)
    bum(0, .5); gan = np.ones(N, np.float32)
    for i, x in enumerate(C):
        if x[1] == 'b4': gan *= 1 - .93 * np.clip(np.minimum((tt - INI[i]) / .05, (INI[i + 1] - tt) / .05), 0, 1).astype(np.float32)    # the silence of a joke that nobody laughs at
    env = np.abs(efe).max(1); w = int(.05 * HZ); env = np.convolve(env, np.ones(w) / w, 'same'); x = mus * (gan / (1 + .5 * np.clip(env - .15, 0, 1)))[:, None] * 1.1 + np.tanh(efe * .8) * .62; x *= np.clip((FIN - tt) / .35, 0, 1)[:, None]; (x * .5).astype('<f4').tofile(sale + '.pcm')
    base = ['ffmpeg', '-hide_banner', '-y', '-f', 'f32le', '-ar', '44100', '-ac', '2', '-i', sale + '.pcm', '-af']; cad = 'highpass=f=28,acompressor=threshold=-20dB:ratio=2.4:attack=15:release=180:makeup=1'
    r = subprocess.run(base + [cad + ',ebur128', '-f', 'null', '-'], capture_output=True, text=True).stderr; db = -14 - float(r.rsplit('I:', 1)[1].split()[0])
    subprocess.run(base + [f'{cad},volume={db:.2f}dB,aresample=192000,alimiter=limit=0.7:attack=3:release=60:level=false,aresample=48000', '-ar', '48000', sale], check=True, stderr=subprocess.DEVNULL); os.remove(sale + '.pcm')

if __name__ == '__main__':
    if sys.argv[3] == 'foto': pinta(float(sys.argv[4])).save(sys.argv[5])
    else:
        wav = f'{D}/{sys.argv[2]}.wav'; sonido(wav); N = int(round(FIN * FPS))
        p = subprocess.Popen(['ffmpeg', '-v', 'error', '-y', '-f', 'rawvideo', '-pix_fmt', 'rgb24', '-s', f'{W}x{H}', '-r', str(FPS), '-i', '-', '-i', wav, '-map', '0:v', '-map', '1:a', '-c:v', 'libx264', '-preset', 'medium', '-crf', '20', '-maxrate', '12M', '-bufsize', '24M', '-profile:v', 'high', '-vf', 'scale=out_color_matrix=bt709,format=yuv420p',
            '-colorspace', 'bt709', '-color_primaries', 'bt709', '-color_trc', 'bt709', '-c:a', 'aac', '-b:a', '320k', '-aac_pns', '0', '-aac_tns', '0', '-aac_is', '0', '-shortest', '-movflags', '+faststart', sys.argv[3]], stdin=subprocess.PIPE)
        for i in range(N): p.stdin.write(pinta(i / FPS).tobytes())
        p.stdin.close(); p.wait(); print(sys.argv[2], f'{FIN:.2f} s'); sys.exit(p.returncode)
