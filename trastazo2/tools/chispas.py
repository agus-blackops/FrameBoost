#!/usr/bin/env python3
"""Bakes the sprite sheets: particles (assets/ui/chispas.png) and floor marks (assets/ui/marcas.png), 4 x 4 cells each.
Red = brightness, alpha = coverage."""
import numpy as np, os
from PIL import Image
from scipy.ndimage import gaussian_filter
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'assets', 'ui')
C = 128; Y, X = np.mgrid[0:C, 0:C] / (C - 1) * 2 - 1; R = np.hypot(X, Y); T = np.arctan2(Y, X); rs = np.random.RandomState(3)
sm = lambda a, b, x: (lambda t: t * t * (3 - 2 * t))(np.clip((x - a) / (b - a), 0, 1))
def noise(s, seed): r = np.random.RandomState(seed); n = sum(gaussian_filter(r.randn(C, C), s / 2 ** i, mode='wrap') * (s / 2 ** i) for i in range(4)); return n / np.abs(n).max()
def smoke(k):
    n = noise(16, k); d = np.zeros((C, C))
    r = np.random.RandomState(k + 50); hh = np.zeros((C, C)) - 9
    for i in range(12):
        a = r.rand() * 6.28; q = r.rand() ** .6 * .48; x0, y0, rr = np.cos(a) * q, np.sin(a) * q, .22 + r.rand() * .24; h = np.sqrt(np.clip(rr * rr - (X - x0) ** 2 - (Y - y0) ** 2, 0, 9)); hh = np.maximum(hh, np.where(h > 0, h + r.rand() * .2, -9))
    h = gaussian_filter(np.maximum(hh, 0), 2.5) + n * .10; gy, gx = np.gradient(h * 18); l = np.clip(.62 - .30 * gy / np.sqrt(gx * gx + gy * gy + 1) - .18 * gx / np.sqrt(gx * gx + gy * gy + 1) + n * .12, 0, 1); return l, sm(1.0, .45, R + n * .22) * sm(.0, .28, h) * .95
def flame(k): n = noise(18, k); d = np.hypot(X * (1.25 + .6 * sm(.4, -1, Y)), (Y - .18) * .92) + n * .32; return sm(.95, .1, d), sm(.92, .45, d)
def dot(p): return np.ones((C, C)), np.clip(1 - R, 0, 1) ** p
def star4(): d = np.minimum(np.abs(X * Y) * 14 + R, 1); return np.ones((C, C)), np.clip(1 - d, 0, 1) ** 1.6
def ring(): return np.ones((C, C)), np.exp(-((R - .82) / .06) ** 2) + .25 * sm(1, .5, R) * sm(.2, .8, R)
def drop(): return .7 + .3 * sm(.3, 0, np.hypot(X + .15, Y + .25)), sm(.62, .54, np.hypot(X * (1 + .5 * (1 - Y)), Y))
def straw(): return .7 + .3 * noise(3, 5), sm(.09, .05, np.abs(Y + .12 * X * X)) * sm(.96, .9, np.abs(X))
def shard(p):
    a = np.full((C, C), 9.); b = a.copy()
    for i in range(len(p)): x0, y0 = p[i]; x1, y1 = p[(i + 1) % len(p)]; l = np.hypot(x1 - x0, y1 - y0); e = ((X - x0) * (y1 - y0) - (Y - y0) * (x1 - x0)) / l; a = np.minimum(a, e); b = np.minimum(b, -e)
    a = np.maximum(a, b); return .75 + .25 * sm(.10, .0, a), sm(-.01, .03, a)
def burst(): n = noise(10, 9); a = .55 + .35 * np.cos(T * 9) * .6 + n * .4; return sm(1, .2, R / (a + .3)), sm(a + .32, a * .7, R)
cells = [smoke(1), smoke(2), smoke(3), smoke(4), flame(11), flame(12), dot(1.0), dot(3.0), star4(), ring(), drop(), straw(), shard([(-.7, .5), (.75, .35), (.1, -.8)]), shard([(-.85, .12), (.85, .2), (.8, -.16), (-.8, -.1)]), shard([(-.7, .6), (.7, .6), (.7, -.6), (-.7, -.6)]), burst()]
def sheet(cells, name):
    im = np.zeros((C * 4, C * 4, 4), np.uint8)
    for i, (l, a) in enumerate(cells):
        a = np.clip(a, 0, 1) * sm(1.0, .97, np.maximum(np.abs(X), np.abs(Y))); y, x = i // 4 * C, i % 4 * C; v = (np.clip(l, 0, 1) * 255).astype(np.uint8); im[y:y + C, x:x + C] = np.dstack([v, v, v, (a * 255).astype(np.uint8)])
    Image.fromarray(im, 'RGBA').save(f'{OUT}/{name}.png', optimize=True)
sheet(cells, 'chispas')
def splat(k):
    r = np.random.RandomState(k); n = noise(12, k); a = sm(.46, .38, R + n * .22 + .10 * np.sin(T * r.randint(5, 9) + k))
    for i in range(26):
        an = r.rand() * 6.28; q = .40 + r.rand() * .5; rr = .02 + .07 * r.rand() ** 2; x0, y0 = np.cos(an) * q, np.sin(an) * q; a = np.maximum(a, sm(rr, rr * .7, np.hypot(X - x0, Y - y0)))
        if i < 9: t = np.clip(X * np.cos(an) + Y * np.sin(an), 0, q); a = np.maximum(a, sm(.035, .015, np.hypot(X - np.cos(an) * t, Y - np.sin(an) * t) + .02 * t))
    return .5 + .5 * n, a
def scorch(k): n = noise(9, k); s = np.random.RandomState(k); ray = sum(np.cos(T * m + s.rand() * 6) for m in (5, 9, 14, 23)) / 4; return n, sm(1.0, .1, R * (1 - .22 * ray) + n * .15) ** 1.3
def crack(k):
    r = np.random.RandomState(k); a = np.zeros((C, C)); m = 9
    for i in range(m):
        an = (i + r.rand() * .6) / m * 6.28; x, y = 0., 0.; L = .55 + r.rand() * .42
        for j in range(18):
            an += (r.rand() - .5) * .7; nx, ny = x + np.cos(an) * L / 18, y + np.sin(an) * L / 18; t = np.clip(((X - x) * (nx - x) + (Y - y) * (ny - y)) / ((nx - x) ** 2 + (ny - y) ** 2), 0, 1); a = np.maximum(a, sm(.010 + .014 * (1 - j / 18), .006, np.hypot(X - x - t * (nx - x), Y - y - t * (ny - y)))); x, y = nx, ny
    for q in (.22, .42): a = np.maximum(a, sm(.02, .006, np.abs(R - q - .03 * np.sin(T * 7 + k))) * (np.sin(T * 5 + k * 2) > -.2) * .8)
    return a * 0, np.maximum(a, sm(.10, .02, R) * .8)
def skid(): n = noise(4, 7); return n, (sm(.34, .26, np.abs(X)) * (.55 + .35 * np.sin(X * 60)) + n * .15) * sm(1, .9, np.abs(Y))
def foot(): return R * 0, np.maximum(sm(.02, -.02, np.hypot(X / .30, (Y + .32) / .50) - 1), sm(.02, -.02, np.hypot(X / .24, (Y - .56) / .28) - 1)) * .8
def dust(): n = noise(14, 15); return n, sm(.95, .1, R + n * .3) * .8
def blob(): return R * 0, np.clip(1 - R, 0, 1) ** 1.4
def pool(k): n = noise(16, k); return .5 + .5 * n, sm(.74, .69, R + n * .16 + .05 * np.sin(T * 5 + k))
def arrow(): a = np.maximum((np.abs(X) < .22) & (Y > -.1) & (Y < .85), (Y > -.85) & (Y < .0) & (np.abs(X) < (Y + .85) * .85)); return R * 0 + 1, gaussian_filter(a.astype(float), 1)
def cross(): a = (np.minimum(np.abs(X - Y), np.abs(X + Y)) < .2) & (np.maximum(np.abs(X), np.abs(Y)) < .8); return R * 0 + 1, gaussian_filter(a.astype(float), 1)
def target(): return R * 0 + 1, np.maximum(sm(.09, .06, np.abs(R - .82)), np.maximum(sm(.08, .05, np.abs(R - .45)), sm(.16, .13, R)))
sheet([splat(1), splat(2), splat(3), splat(4), scorch(5), scorch(6), crack(7), crack(8), skid(), foot(), dust(), blob(), pool(3), arrow(), cross(), target()], 'marcas')
