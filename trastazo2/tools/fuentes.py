#!/usr/bin/env python3
"""Bakes the two typefaces (Lilita One, Rubik; SIL Open Font License) and the game's own icons into one distance-field atlas."""
import numpy as np, os, io, math
from PIL import Image, ImageDraw, ImageFont
from fontTools.ttLib import TTFont
from scipy.ndimage import distance_transform_edt
H = os.path.dirname(os.path.abspath(__file__)); OUT = H + '/../assets/ui'
A = 1024; SP = 7                                     # atlas size, spread in atlas pixels
CH = ''.join(chr(c) for c in range(32, 127)) + '¡¿áéíóúüñÁÉÍÓÚÜÑ·×°ºª«»…–—“”‘’€©%'
def ttf(p): f = TTFont(p); f.flavor = None; b = io.BytesIO(); f.save(b); b.seek(0); return b
def sdf(big, k):
    """Distance field of a k-times bigger bitmap."""
    a = np.asarray(big) > 127; h, w = a.shape
    d = distance_transform_edt(a) - distance_transform_edt(~a); d = d[:h // k * k, :w // k * k].reshape(h // k, k, w // k, k).mean((1, 3)) / k
    return (np.clip(0.5 + d / (2 * SP), 0, 1) * 255 + 0.5).astype(np.uint8)

atlas = np.zeros((A, A), np.uint8); cx = cy = 1; rowh = 0; lines = []
def put(g):
    global cx, cy, rowh
    h, w = g.shape
    if cx + w + 1 > A: cx = 1; cy += rowh + 1; rowh = 0
    assert cy + h < A, 'atlas full'
    atlas[cy:cy + h, cx:cx + w] = g; r = (cx, cy, w, h); cx += w + 1; rowh = max(rowh, h); return r

for name, path, px in (('titulo', 'lilita-one-latin-400-normal.woff', 50), ('texto', 'rubik-latin-600-normal.woff', 40)):
    k = 8; f = ImageFont.truetype(ttf(f'{H}/fonts/{path}'), px * k); asc, desc = f.getmetrics()
    lines.append(f'F {name} {px} {asc / k:.2f} {(asc + desc) / k:.2f}')
    for c in CH:
        l, t, r, b = f.getbbox(c); adv = f.getlength(c) / k
        if r <= l or b <= t: lines.append(f'G {ord(c)} 0 0 0 0 0 0 {adv:.3f}'); continue
        x0 = math.floor(l / k) - SP; y0 = math.floor(t / k) - SP; w = math.ceil(r / k) + SP - x0; h = math.ceil(b / k) + SP - y0
        im = Image.new('L', (w * k, h * k)); ImageDraw.Draw(im).text((-x0 * k, -y0 * k), c, font=f, fill=255)
        x, y, w, h = put(sdf(im, k)); lines.append(f'G {ord(c)} {x} {y} {w} {h} {x0} {y0} {adv:.3f}')

# ------------------------------------------------------------------ icons (drawn here, 0..100 units)
S = 8; C = 58; M = 512
def P(d, pts, f=255): d.polygon([(x * U, y * U) for x, y in pts], fill=f)
def E(d, x, y, r, f=255, r2=None): r2 = r2 or r; d.ellipse([(x - r) * U, (y - r2) * U, (x + r) * U, (y + r2) * U], fill=f)
def L(d, pts, w, f=255):
    d.line([(x * U, y * U) for x, y in pts], fill=f, width=int(w * U), joint='curve')
    for x, y in pts: E(d, x, y, w / 2, f)
def R(d, x0, y0, x1, y1, r=0, f=255): d.rounded_rectangle([x0 * U, y0 * U, x1 * U, y1 * U], r * U, fill=f)
def ARC(d, x, y, r, a0, a1, w, f=255):
    n = 40; L(d, [(x + r * math.cos(math.radians(a0 + (a1 - a0) * i / n)), y + r * math.sin(math.radians(a0 + (a1 - a0) * i / n))) for i in range(n + 1)], w, f)
def star(d, x, y, r, r2, n, rot=-90, f=255): P(d, [(x + (r if i % 2 == 0 else r2) * math.cos(math.radians(rot + i * 180 / n)), y + (r if i % 2 == 0 else r2) * math.sin(math.radians(rot + i * 180 / n))) for i in range(2 * n)], f)
W = C - 2 * SP; U = W * S / 100.0
def i_salto(d): E(d, 58, 17, 10); L(d, [(54, 34), (46, 56)], 15); L(d, [(54, 36), (76, 22)], 8); L(d, [(53, 38), (30, 34)], 8); L(d, [(47, 56), (64, 66), (58, 84)], 10); L(d, [(46, 57), (30, 70), (14, 64)], 10); L(d, [(24, 94), (76, 94)], 6)
def i_trastazo(d): star(d, 62, 62, 40, 20, 9, 10); E(d, 62, 62, 13, 0); E(d, 30, 30, 11); L(d, [(38, 38), (52, 52)], 13); L(d, [(20, 48), (34, 44)], 8); L(d, [(48, 20), (44, 34)], 8); L(d, [(6, 14), (18, 22)], 6); L(d, [(22, 4), (30, 13)], 6)
def i_puno(d): R(d, 24, 30, 80, 78, 14); [R(d, 24 + i * 14, 20, 37 + i * 14, 50, 6) for i in range(4)]; [L(d, [(38 + i * 14, 24), (38 + i * 14, 46)], 2.6, 0) for i in range(3)]; R(d, 14, 48, 56, 66, 8); L(d, [(20, 68.5), (54, 68.5)], 3, 0); R(d, 34, 78, 74, 96, 4)
def i_mano(d): R(d, 28, 44, 76, 84, 14); [L(d, [(34 + i * 12.5, 50), (34 + i * 12.5, [22, 14, 16, 26][i])], 10.5) for i in range(4)]; L(d, [(32, 70), (14, 52)], 11); R(d, 36, 80, 70, 96, 5)
def i_lento(d): E(d, 50, 56, 36); E(d, 50, 56, 26, 0); L(d, [(50, 56), (50, 38)], 7); L(d, [(50, 56), (62, 62)], 7); R(d, 42, 6, 58, 18, 3); L(d, [(80, 22), (86, 28)], 8)
def i_pausa(d): R(d, 20, 14, 42, 86, 6); R(d, 58, 14, 80, 86, 6)
def i_play(d): P(d, [(24, 12), (86, 50), (24, 88)]); L(d, [(24, 12), (86, 50), (24, 88), (24, 12)], 6)
def i_repetir(d): ARC(d, 50, 52, 32, -60, 230, 11); P(d, [(40, 2), (72, 22), (44, 42)])
def i_camara(d): R(d, 6, 38, 66, 86, 8); E(d, 24, 22, 16); E(d, 24, 22, 6, 0); E(d, 54, 24, 14); E(d, 54, 24, 5, 0); P(d, [(70, 54), (94, 40), (94, 84), (70, 70)])
def i_claqueta(d):
    R(d, 8, 40, 92, 90, 6); L(d, [(14, 50), (86, 50)], 3, 0); P(d, [(8, 34), (88, 8), (93, 22), (12, 40)])
    for i in range(4): x = 20 + i * 20; P(d, [(x, 31 - i * 6.6), (x + 9, 28 - i * 6.6), (x + 3, 39.5 - i * 5.6), (x - 6, 42 - i * 5.6)], 0)
def i_estrella(d): star(d, 50, 54, 48, 21, 5); L(d, [(50 + 40 * math.cos(math.radians(-90 + i * 72)), 54 + 40 * math.sin(math.radians(-90 + i * 72))) for i in range(5)], 3) if 0 else None
def i_ajustes(d):
    for i in range(8): a = i * math.pi / 4; L(d, [(50 + 24 * math.cos(a), 50 + 24 * math.sin(a)), (50 + 38 * math.cos(a), 50 + 38 * math.sin(a))], 17)
    E(d, 50, 50, 32); E(d, 50, 50, 13, 0)
def i_casa(d): P(d, [(50, 8), (96, 50), (82, 50), (82, 90), (18, 90), (18, 50), (4, 50)]); R(d, 40, 60, 60, 90, 3, 0)
def i_izq(d): L(d, [(64, 14), (30, 50), (64, 86)], 15)
def i_der(d): L(d, [(36, 14), (70, 50), (36, 86)], 15)
def i_candado(d): ARC(d, 50, 38, 20, 180, 360, 11); L(d, [(30, 38), (30, 52)], 11); L(d, [(70, 38), (70, 52)], 11); R(d, 16, 46, 84, 92, 9); E(d, 50, 65, 7, 0); L(d, [(50, 66), (50, 78)], 6, 0)
def i_ok(d): L(d, [(16, 54), (40, 78), (86, 24)], 16)
def i_no(d): L(d, [(20, 20), (80, 80)], 16); L(d, [(80, 20), (20, 80)], 16)
def i_coche(d): P(d, [(4, 66), (6, 48), (24, 44), (36, 24), (70, 24), (84, 46), (96, 50), (96, 68)]); R(d, 4, 48, 96, 72, 8); P(d, [(32, 44), (41, 31), (52, 31), (52, 44)], 0); P(d, [(58, 44), (58, 31), (68, 31), (76, 44)], 0); E(d, 26, 72, 15, 0); E(d, 74, 72, 15, 0); E(d, 26, 72, 11); E(d, 74, 72, 11)
def i_salir(d): R(d, 14, 8, 60, 92, 6); R(d, 24, 18, 50, 82, 3, 0); L(d, [(40, 50), (88, 50)], 10); L(d, [(74, 34), (90, 50), (74, 66)], 10)
def i_canon(d): L(d, [(30, 60), (80, 26)], 28); E(d, 30, 60, 17); E(d, 34, 74, 18, 0); E(d, 34, 74, 15); E(d, 34, 74, 5, 0); E(d, 92, 14, 7)
def i_bomba(d): E(d, 44, 60, 34); R(d, 52, 18, 72, 36, 4); L(d, [(64, 20), (74, 8), (86, 14)], 6); star(d, 90, 16, 11, 5, 6); E(d, 32, 48, 8, 0)
def i_persona(d): E(d, 50, 18, 13); R(d, 32, 34, 68, 66, 12); L(d, [(27, 40), (22, 62)], 9); L(d, [(73, 40), (78, 62)], 9); L(d, [(42, 62), (40, 92)], 12); L(d, [(58, 62), (60, 92)], 12)
def i_caja(d): P(d, [(50, 6), (92, 26), (92, 74), (50, 95), (8, 74), (8, 26)]); L(d, [(8, 27), (50, 47), (92, 27)], 5, 0); L(d, [(50, 47), (50, 94)], 5, 0)
def i_borrar(d): R(d, 22, 30, 78, 94, 7); R(d, 12, 16, 88, 26, 4); R(d, 38, 6, 62, 18, 4); [L(d, [(36 + i * 14, 42), (36 + i * 14, 82)], 5, 0) for i in range(3)]
def i_sonido(d): P(d, [(8, 36), (26, 36), (50, 14), (50, 86), (26, 64), (8, 64)]); ARC(d, 52, 50, 18, -45, 45, 7); ARC(d, 52, 50, 34, -48, 48, 7)
def i_musica(d): L(d, [(36, 78), (36, 20), (82, 10), (82, 68)], 8); L(d, [(36, 26), (82, 16)], 12); E(d, 25, 78, 14, 255, 11); E(d, 71, 68, 14, 255, 11)
def i_boom(d): star(d, 50, 50, 49, 25, 11); star(d, 50, 50, 25, 12, 8, 0, 0)
def i_hueso(d): L(d, [(28, 72), (72, 28)], 15); E(d, 16, 70, 12); E(d, 30, 84, 12); E(d, 70, 16, 12); E(d, 84, 30, 12)
def i_corazon(d): E(d, 30, 34, 23); E(d, 70, 34, 23); P(d, [(9, 44), (91, 44), (50, 92)]); 
def i_mas(d): L(d, [(50, 16), (50, 84)], 16); L(d, [(16, 50), (84, 50)], 16)
def i_menos(d): L(d, [(16, 50), (84, 50)], 16)
def i_giro(d): E(d, 50, 50, 44); E(d, 50, 50, 33, 0); E(d, 50, 50, 11); L(d, [(50, 50), (50, 84)], 10); L(d, [(50, 50), (14, 42)], 10); L(d, [(50, 50), (86, 42)], 10)
def i_gas(d): L(d, [(50, 88), (50, 22)], 16); L(d, [(20, 50), (50, 16), (80, 50)], 16)
def i_freno(d): L(d, [(50, 12), (50, 78)], 16); L(d, [(20, 50), (50, 84), (80, 50)], 16)
def i_ojo(d): E(d, 50, 50, 47, 255, 28); E(d, 50, 50, 19, 0); E(d, 50, 50, 11)
def i_lapiz(d): L(d, [(28, 72), (76, 24)], 17); P(d, [(10, 90), (16, 66), (34, 84)])
def i_mira(d): ARC(d, 50, 50, 32, 0, 360, 7); [L(d, [(50 + a * 22, 50 + b * 22), (50 + a * 44, 50 + b * 44)], 7) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))]; E(d, 50, 50, 6)
def i_rayo(d): P(d, [(60, 2), (18, 56), (46, 56), (36, 98), (84, 38), (54, 38)])
def i_trofeo(d): P(d, [(24, 8), (76, 8), (72, 48), (58, 60), (42, 60), (28, 48)]); ARC(d, 24, 26, 14, 80, 280, 7); ARC(d, 76, 26, 14, -100, 100, 7); R(d, 44, 56, 56, 78); R(d, 26, 76, 74, 92, 4)
def i_mapa(d): P(d, [(6, 20), (34, 8), (66, 20), (94, 8), (94, 80), (66, 92), (34, 80), (6, 92)]); L(d, [(34, 10), (34, 80)], 4, 0); L(d, [(66, 20), (66, 90)], 4, 0)
def i_circulo(d): E(d, 50, 50, 49)
def i_flecha(d): P(d, [(50, 6), (90, 60), (62, 60), (62, 94), (38, 94), (38, 60), (10, 60)])
def i_casco(d): E(d, 50, 48, 42); R(d, 0, 58, 100, 100, 0, 0); R(d, 8, 50, 60, 84, 12); P(d, [(44, 40), (94, 40), (94, 62), (54, 62)], 0); R(d, 50, 46, 98, 58, 5)
def i_ruta(d): ARC(d, 30, 70, 18, 90, 270, 8); L(d, [(30, 52), (66, 52)], 8); ARC(d, 66, 36, 16, -90, 90, 8); L(d, [(30, 88), (80, 88)], 8); E(d, 60, 20, 10)
def i_camiseta(d): P(d, [(32, 10), (68, 10), (97, 30), (84, 52), (73, 45), (73, 92), (27, 92), (27, 45), (16, 52), (3, 30)]); E(d, 50, 9, 14, 0, 11)
def i_tomate(d): E(d, 33, 58, 30, 255, 34); E(d, 67, 58, 30, 255, 34); E(d, 50, 60, 34, 255, 33)
def i_hoja(d): star(d, 50, 26, 34, 9, 6, 90); L(d, [(50, 26), (57, 5)], 8)
def i_plaf(d): star(d, 50, 54, 46, 27, 9, 12); E(d, 50, 54, 31); [E(d, x, y, r) for x, y, r in ((9, 22, 7), (92, 30, 6), (84, 92, 7), (14, 88, 6))]
def i_palomitas(d): [E(d, x, y, 14) for x, y in ((26, 32), (43, 20), (60, 20), (76, 32), (50, 34))]; P(d, [(14, 42), (86, 42), (76, 96), (24, 96)]); P(d, [(33, 46), (43, 46), (45, 92), (38, 92)], 0); P(d, [(57, 46), (67, 46), (62, 92), (55, 92)], 0)
def i_lata(d): E(d, 50, 50, 48); E(d, 50, 50, 40.5, 0); E(d, 50, 50, 36); [E(d, 50 + 20 * math.cos(math.radians(a)), 50 + 20 * math.sin(math.radians(a)), 9.5, 0) for a in range(-90, 270, 72)]; E(d, 50, 50, 5, 0)
def i_dado(d): R(d, 10, 10, 90, 90, 18); [E(d, x, y, 8.5, 0) for x, y in ((31, 31), (69, 31), (50, 50), (31, 69), (69, 69))]
def i_megafono(d): P(d, [(28, 38), (84, 10), (84, 80), (28, 58)]); R(d, 8, 36, 34, 60, 9); L(d, [(28, 58), (36, 88)], 13); ARC(d, 80, 45, 14, -60, 60, 7)
def i_bajar(d): L(d, [(50, 10), (50, 58)], 14); L(d, [(26, 40), (50, 64), (74, 40)], 14); L(d, [(12, 72), (12, 90), (88, 90), (88, 72)], 11)
def i_capa(d): P(d, [(34, 10), (66, 10), (90, 88), (74, 80), (62, 94), (50, 82), (38, 94), (26, 80), (10, 88)]); L(d, [(30, 13), (70, 13)], 13); E(d, 50, 14, 5, 0)
def i_gafas(d): E(d, 25, 54, 22, 255, 19); E(d, 75, 54, 22, 255, 19); L(d, [(40, 46), (50, 41), (60, 46)], 8); L(d, [(6, 44), (2, 34)], 7); L(d, [(94, 44), (98, 34)], 7); L(d, [(17, 58), (29, 46)], 5, 0); L(d, [(67, 58), (79, 46)], 5, 0)
def i_peine(d): R(d, 8, 22, 92, 46, 8); [R(d, 10 + i * 10.4, 40, 16.4 + i * 10.4, 82, 3) for i in range(8)]
def i_paleta(d): E(d, 48, 50, 46, 255, 41); E(d, 66, 74, 13, 0, 10); [E(d, x, y, 7.5, 0) for x, y in ((25, 52), (36, 29), (60, 25), (77, 44))]
def i_sombrero(d): E(d, 50, 68, 49, 255, 15); P(d, [(26, 66), (30, 26), (46, 20), (50, 26), (54, 20), (70, 26), (74, 66)]); L(d, [(27, 57), (73, 57)], 5, 0)
def i_carta(d): R(d, 6, 18, 94, 84, 9); [L(d, [(20, 36 + i * 15), ([80, 72, 56][i], 36 + i * 15)], 6, 0) for i in range(3)]
def i_disquete(d): R(d, 10, 10, 90, 90, 9); R(d, 28, 10, 70, 38, 3, 0); R(d, 54, 14, 64, 34, 2); R(d, 24, 52, 76, 90, 4, 0); [L(d, [(32, 63 + i * 12), (68, 63 + i * 12)], 5) for i in range(2)]
def i_zombi(d): E(d, 50, 40, 36); R(d, 26, 52, 74, 92, 12); E(d, 36, 42, 11, 0); E(d, 65, 44, 8, 0); E(d, 37, 43, 4); L(d, [(32, 72), (68, 72)], 5, 0); [L(d, [(38 + i * 12, 65), (38 + i * 12, 79)], 4.5, 0) for i in range(3)]; L(d, [(56, 6), (62, 16), (57, 23)], 4, 0)
def i_frasco(d): R(d, 36, 4, 64, 15, 4); R(d, 41, 12, 59, 40); P(d, [(41, 36), (59, 36), (88, 82), (80, 95), (20, 95), (12, 82)]); P(d, [(43, 44), (57, 44), (66, 59), (34, 59)], 0); E(d, 42, 76, 6, 0); E(d, 60, 82, 4.5, 0)
def i_sol(d): E(d, 50, 50, 23); [L(d, [(50 + 34 * math.cos(a * math.pi / 4), 50 + 34 * math.sin(a * math.pi / 4)), (50 + 44 * math.cos(a * math.pi / 4), 50 + 44 * math.sin(a * math.pi / 4))], 9) for a in range(8)]
def i_luna(d): E(d, 46, 50, 42); E(d, 66, 38, 34, 0); star(d, 74, 34, 14, 6, 5)
names = [n[2:] for n in list(globals()) if n.startswith('i_') and callable(globals()[n])]
for n in names:
    im = Image.new('L', (W * S, W * S)); globals()['i_' + n](ImageDraw.Draw(im))
    big = Image.new('L', (C * S, C * S)); big.paste(im, (SP * S, SP * S)); x, y, w, h = put(sdf(big, S)); lines.append(f'I {n} {x} {y} {w} {h} {SP}')
Image.fromarray(atlas).save(OUT + '/letras.png', optimize=True); open(OUT + '/letras.txt', 'w', encoding='utf-8').write(f'A {A} {SP}\n' + '\n'.join(lines) + '\n')
print('atlas used', cy + rowh, 'icons', len(names))
