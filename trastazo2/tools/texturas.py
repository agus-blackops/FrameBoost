#!/usr/bin/env python3
"""Bakes the material textures of Trastazo 2 from scratch (no photos): colour, relief, roughness, shade and paint mask.
Output per material: NAME_a.jpg (colour), NAME_n.jpg (normal x, normal y, roughness), NAME_m.jpg (paint mask, shade)."""
import numpy as np, os, sys
from PIL import Image
from scipy.ndimage import gaussian_filter, distance_transform_edt
N = 512
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'assets', 'tex')
Y, X = np.mgrid[0:N, 0:N] / N

def blur(a, s): return gaussian_filter(a, s, mode='wrap')
def norm(a): a = a - a.min(); return a / max(a.max(), 1e-9)
def sm(a, b, x): t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)
def mix(a, b, t): return a + (b - a) * t
def rgb(h): return np.array([(h >> 16) & 255, (h >> 8) & 255, h & 255]) / 255.0
def ramp(t, *cols):
    """Colour ramp from a value 0..1."""
    c = np.array([rgb(x) for x in cols]); p = np.clip(t, 0, 1) * (len(cols) - 1); i = np.minimum(p.astype(int), len(cols) - 2)
    f = (p - i)[..., None]; return c[i] * (1 - f) + c[i + 1] * f

def perlin(fx, fy, seed, x=None, y=None):
    """Tileable gradient noise with fx * fy cells, about -0.7..0.7."""
    r = np.random.RandomState(seed); a = r.rand(fy, fx) * 2 * np.pi; gx, gy = np.cos(a), np.sin(a)
    x = (X if x is None else x) * fx; y = (Y if y is None else y) * fy
    xi = np.floor(x).astype(int); yi = np.floor(y).astype(int); xf, yf = x - xi, y - yi
    def g(ix, iy, dx, dy): ix = ix % fx; iy = iy % fy; return gx[iy, ix] * dx + gy[iy, ix] * dy
    u = xf ** 3 * (xf * (xf * 6 - 15) + 10); v = yf ** 3 * (yf * (yf * 6 - 15) + 10)
    return mix(mix(g(xi, yi, xf, yf), g(xi + 1, yi, xf - 1, yf), u), mix(g(xi, yi + 1, xf, yf - 1), g(xi + 1, yi + 1, xf - 1, yf - 1), u), v)
def fbm(fx, fy, seed, oct=5, gain=0.5, x=None, y=None):
    t = np.zeros((N, N)); a = 1.0; tot = 0
    for o in range(oct):
        if max(fx, fy) << o > N: break
        t = t + a * perlin(fx << o, fy << o, seed + o * 17, x, y); tot += a; a *= gain
    return t / tot * 1.4                       # about -0.6..0.6
def cells(n, seed, jitter=0.9, sx=1, sy=1):
    """Tileable Worley noise: distances to the two nearest points and the cell id."""
    r = np.random.RandomState(seed); nx, ny = n * sx, n * sy
    px = (np.arange(nx)[None, :] + 0.5 + (r.rand(ny, nx) - 0.5) * jitter); py = (np.arange(ny)[:, None] + 0.5 + (r.rand(ny, nx) - 0.5) * jitter)
    x, y = X * nx, Y * ny; ci, cj = np.floor(x).astype(int), np.floor(y).astype(int)
    d1 = np.full((N, N), 9.0); d2 = d1.copy(); idn = np.zeros((N, N), int)
    for dj in range(-2, 3):
        for di in range(-2, 3):
            i, j = ci + di, cj + dj; im, jm = i % nx, j % ny
            dx = px[jm, im] + (i - im) - x; dy = py[jm, im] + (j - jm) - y; d = np.sqrt(dx * dx + dy * dy)
            m = d < d1; d2 = np.where(m, d1, np.minimum(d2, d)); idn = np.where(m, jm * nx + im, idn); d1 = np.where(m, d, d1)
    return d1, d2, idn
def rnd(idn, seed): return np.random.RandomState(seed).rand(idn.max() + 1)[idn]

def save(name, col, height, rough, mask=None, depth=6.0, ao=1.0):
    """height in 0..1, depth: strength of the relief."""
    h = height * depth * N / 512
    dx = (np.roll(h, -1, 1) - np.roll(h, 1, 1)) * 0.5; dy = (np.roll(h, -1, 0) - np.roll(h, 1, 0)) * 0.5
    l = 1 / np.sqrt(dx * dx + dy * dy + 1); nx, ny = -dx * l, dy * l
    occ = np.clip(1 - np.clip(blur(height, 9) - height, 0, 1) * 2.2 * ao - np.clip(blur(height, 3) - height, 0, 1) * 1.6 * ao, 0.15, 1)
    if mask is None: mask = np.ones((N, N))
    col = np.clip(col, 0, 1)
    im = lambda a: Image.fromarray((np.clip(a, 0, 1) * 255 + 0.5).astype(np.uint8))
    im(col).save(f'{OUT}/{name}_a.jpg', quality=90, subsampling=0)
    im(np.dstack([nx * 0.5 + 0.5, ny * 0.5 + 0.5, np.clip(rough, 0.03, 1)])).save(f'{OUT}/{name}_n.jpg', quality=90, subsampling=0)
    im(np.dstack([mask, occ, mask * 0 + 0.5])).save(f'{OUT}/{name}_m.jpg', quality=84, subsampling=0)
    print(name, end=' ', flush=True)
def lay(a, t): return a * t[..., None]

def liso():
    h = 0.5 + 0.5 * fbm(8, 8, 1, 6); g = 0.93 + 0.07 * norm(fbm(3, 3, 4, 4))
    save('liso', np.dstack([g] * 3), h, 0.62 + 0.12 * fbm(6, 6, 9), depth=1.2, ao=0.3)

def grain(seed, fx=2, fy=30, warp=0.02):
    w = fbm(2, 4, seed + 3, 4) * warp
    ring = np.sin((Y + w * 2.5) * 2 * np.pi * fy + 9 * fbm(1, 5, seed, 4))
    fine = fbm(3, 96, seed + 9, 3, y=Y + w)
    return ring, fine
def tabla():
    n = 6; row = np.floor(Y * n).astype(int); fy = Y * n - row
    r = np.random.RandomState(5); off = r.rand(n)[row]; tone = r.rand(n)[row]
    x2 = (X + off) % 1; cut = (np.abs(x2 - 0.5) < 0.0035)
    col = np.zeros((N, N)); fine = np.zeros((N, N)); knots = np.zeros((N, N))
    for k in range(n):
        ring, fi = grain(20 + k * 7, fy=8 + k % 3 * 4); m = row == k
        col[m] = ring[m]; fine[m] = fi[m]
    for k in range(7):
        kx, ky = r.rand(), (r.randint(n) + 0.3 + r.rand() * 0.4) / n; dx = (X - kx + 0.5) % 1 - 0.5; dy = (Y - ky + 0.5) % 1 - 0.5
        d = np.sqrt((dx * 0.6) ** 2 + dy ** 2) * N; knots = np.maximum(knots, sm(11, 3, d)); col = np.where(d < 24, mix(np.sin(d * 0.9), col, sm(10, 24, d)), col)
    gap = np.minimum(fy, 1 - fy); g = sm(0.0, 0.05, gap)
    nails = np.zeros((N, N))
    for sx in (0.475, 0.525):
        for t in (0.25, 0.75): nails = np.maximum(nails, sm(3.6, 2.2, np.hypot((x2 - sx) * N, (fy - t) * N / n)))
    v = 0.52 + 0.15 * col + 0.32 * fine + (tone - 0.5) * 0.26 - knots * 0.4
    c = ramp(v, 0x4a2d18, 0x7b4f2c, 0xa87443, 0xcb9a62, 0xe0b980)
    c = mix(c, np.dstack([norm(blur(fbm(4, 4, 77), 2))] * 3) * 0.5 + 0.25, 0.10)
    h = g * (0.72 + 0.10 * col + 0.22 * fine) - cut * 0.4 - knots * 0.05 + nails * 0.12
    c = lay(c, 0.35 + 0.65 * g) ; c = np.where(cut[..., None], c * 0.4, c); c = mix(c, np.array([0.28, 0.26, 0.25]) * np.ones(3), nails[..., None] * 0.85)
    save('tabla', c, blur(h, 0.6), 0.70 - 0.12 * fine - nails * 0.35, 1 - nails, depth=9)
def madera():
    ring, fine = grain(140, fy=14, warp=0.05); r = np.random.RandomState(8); kn = np.zeros((N, N))
    for k in range(3):
        kx, ky = r.rand(2); d = np.hypot(((X - kx + .5) % 1 - .5) * 0.5, (Y - ky + .5) % 1 - .5) * N; kn = np.maximum(kn, sm(12, 3, d)); ring = np.where(d < 40, mix(np.sin(d * 0.6), ring, sm(12, 40, d)), ring)
    cr = sm(0.10, 0.02, np.abs(fbm(2, 24, 222, 3))) * sm(0.05, 0.3, fbm(3, 6, 91))
    v = 0.5 + 0.18 * ring + 0.38 * fine - kn * 0.35 - cr * 0.4
    save('madera', ramp(v, 0x3d2413, 0x74492a, 0xa06d3f, 0xc7955c, 0xdcb37a), blur(0.6 + 0.15 * ring + 0.35 * fine - cr * 0.5, 0.5), 0.72 - 0.15 * fine, depth=7)
def adobe():
    b = fbm(4, 4, 31, 7); f = fbm(24, 24, 44, 4); d1, d2, i = cells(5, 3); cr = sm(0.035, 0.0, d2 - d1 + 0.04 * f) * sm(0.05, 0.35, fbm(2, 2, 88, 3))
    chip = sm(0.16, 0.24, fbm(3, 3, 61, 6)); v = 0.62 + 0.35 * b + 0.12 * f
    c = ramp(v, 0xb58a63, 0xd2ab80, 0xe6c8a0, 0xf1dcbc); c = mix(c, ramp(0.5 + f, 0x7d5638, 0xa87b54), chip[..., None])
    save('adobe', lay(c, 1 - cr * 0.55), 0.65 + 0.22 * b + 0.16 * f - chip * 0.28 - cr * 0.3, 0.88 + 0.08 * f, 1 - chip * 0.8, depth=8)
def blocks(rows, cols, seed, jit=0.12):
    r = np.random.RandomState(seed); yy = Y * rows; row = np.floor(yy).astype(int); fy = yy - row
    off = (row % 2) * 0.5; xx = X * cols + off; ci = np.floor(xx).astype(int); fx = xx - ci; idn = (row % rows) * cols + ci % cols
    j = (r.rand(rows * cols) - 0.5) * jit
    gx = np.minimum(fx, 1 - fx) * (N / cols); gy = np.minimum(fy, 1 - fy) * (N / rows)
    return np.minimum(gx, gy) , idn, gx, gy
def piedra():
    w = 5 * fbm(12, 12, 3, 4); g, i, gx, gy = blocks(6, 4, 1)
    rr = 13; ed = np.where((gx < rr) & (gy < rr), rr - np.hypot(rr - gx, rr - gy), np.minimum(gx, gy)) + w
    k = sm(2.5, 9, ed); t = rnd(i, 4); b = fbm(8, 8, 15, 6); pit = sm(0.22, 0.36, fbm(28, 28, 19, 3))
    v = 0.45 + (t - 0.5) * 0.4 + 0.45 * b; c = ramp(v, 0x5f5a54, 0x8b847b, 0xaaa294, 0xc9c0ae)
    moss = sm(0.1, 0.4, fbm(5, 5, 71, 5)) * (1 - k * 0.55); c = mix(c, ramp(0.5 + b, 0x4c5a2c, 0x76813f), (moss * 0.45)[..., None])
    c = mix(np.array(rgb(0x6d6457)) * (0.8 + 0.4 * fbm(40, 40, 2, 2)[..., None]), c, k[..., None])
    save('piedra', lay(c, 1 - pit * 0.3), k * (0.7 + 0.12 * (t - 0.5)) + 0.25 * b * k - pit * 0.12 + 0.05, 0.84 + 0.1 * b, depth=15)
def ladrillo():
    w = 1.6 * fbm(24, 24, 3, 3); g, i, gx, gy = blocks(12, 6, 2); k = sm(1.6, 5.0, g + w); t = rnd(i, 9); b = fbm(16, 16, 12, 5)
    c = ramp(0.5 + (t - 0.5) * 0.9 + 0.35 * b, 0x6d2f22, 0x96432f, 0xb35b40, 0xc77a59); soot = sm(0.1, 0.5, fbm(3, 3, 70, 4)); c = lay(c, 1 - soot * 0.3)
    c = mix(ramp(0.5 + fbm(50, 50, 4, 2), 0x9b9184, 0xb9ae9e), c, k[..., None])
    save('ladrillo', c, k * (0.75 + 0.1 * t) + 0.18 * b * k, 0.86 + 0.08 * b, depth=10)
def hormigon():
    b = fbm(3, 3, 41, 7); f = fbm(32, 32, 42, 3); holes = np.zeros((N, N)); r = np.random.RandomState(12)
    d1, _, i = cells(22, 7); holes = sm(0.16 * rnd(i, 3) ** 3 + 0.02, 0.0, d1); st = sm(0.0, 0.4, fbm(7, 2, 55, 5)); seam = sm(2.2, 0.6, np.minimum(np.abs(X - 0.5), np.minimum(Y, 1 - Y)) * N)
    v = 0.55 + 0.35 * b + 0.12 * f - st * 0.14; c = ramp(v, 0x77746e, 0x99968f, 0xb6b3aa, 0xcac7bd)
    save('hormigon', lay(c, 1 - holes * 0.4 - seam * 0.45), 0.7 + 0.08 * b + 0.10 * f - holes * 0.4 - seam * 0.5, 0.80 + 0.12 * f, depth=5)
def asfalto():
    d1, d2, i = cells(56, 3); st = rnd(i, 1); b = fbm(4, 4, 21, 6); k = sm(0.55, 0.15, d1)
    c1, c2, _ = cells(4, 9); cr = sm(0.03, 0.0, c2 - c1 + 0.05 * fbm(20, 20, 8, 3)) * sm(0.0, 0.25, fbm(3, 3, 6, 3))
    v = 0.42 + 0.3 * b + (st - 0.5) * 0.55 * k; c = ramp(v, 0x26272a, 0x3c3d41, 0x54555a, 0x77777a)
    save('asfalto', lay(c, 1 - cr * 0.6), 0.5 + 0.35 * k * (0.4 + st) + 0.1 * b - cr * 0.5, 0.86 - 0.2 * k * st, depth=6)
def arena():
    w = fbm(3, 3, 11, 4) * 0.12; rip = np.sin((Y * 9 + X * 2 + w * 9) * 2 * np.pi); rip = np.sign(rip) * np.abs(rip) ** 0.8; b = fbm(4, 4, 12, 7); f = np.random.RandomState(3).rand(N, N)
    d1, _, i = cells(14, 5); peb = sm(0.2 * rnd(i, 2) ** 4, 0.0, d1)
    v = 0.55 + 0.10 * rip + 0.4 * b + 0.10 * (f - 0.5); c = ramp(v, 0xb98d5a, 0xd3a970, 0xe5c38c, 0xf2dcb0); c = mix(c, rgb(0x8d7455) * np.ones((N, N, 1)), (peb * 0.7)[..., None])
    save('arena', c, 0.5 + 0.13 * rip * (0.6 + b) + 0.2 * b + 0.05 * blur(f - 0.5, 0.7) * 3 + peb * 0.25, 0.92 - 0.06 * f, depth=7, ao=0.7)
def tierra():
    b = fbm(4, 4, 51, 7, 0.6); d1, d2, i = cells(20, 5); s = rnd(i, 6); peb = sm(0.34 * s ** 2, 0.34 * s ** 2 - 0.10, d1) * (s > 0.62); e1, e2, _ = cells(48, 15); g = sm(0.6, 0.1, e1); fi = fbm(40, 40, 52, 4)
    c = ramp(0.42 + 0.45 * b + 0.06 * g + 0.35 * fi, 0x54402c, 0x75593c, 0x8f7250, 0xaa8d68); c = mix(c, ramp(s, 0x6a5a48, 0x85745e, 0x9a8a74), 0.8 * peb[..., None])
    save('tierra', c, 0.45 + 0.3 * b + 0.05 * g + 0.22 * fi + peb * 0.30 * sm(0.45, 0.0, d1), 0.95 - peb * 0.10, depth=7)
def hierba():
    h = np.zeros((N, N)); t = np.zeros((N, N)); r = np.random.RandomState(4); lay_ = 5200
    px = r.rand(lay_) * N; py = r.rand(lay_) * N; an = r.rand(lay_) * 2 * np.pi; ln = 10 + r.rand(lay_) * 15; to = r.rand(lay_)
    for k in range(lay_):
        n = int(ln[k]); s = np.linspace(0, 1, n * 2); xx = px[k] + np.cos(an[k]) * s * n + 2.5 * s * s * np.sin(an[k] * 3); yy = py[k] + np.sin(an[k]) * s * n + 2.5 * s * s * np.cos(an[k] * 3)
        z = 0.35 + 0.65 * k / lay_ * (1 - (s - 0.5) ** 2)
        for o in (0, 1): ix, iy = (xx + o).astype(int) % N, yy.astype(int) % N; h[iy, ix] = z * (1 - 0.15 * o); t[iy, ix] = to[k] * 0.7 + 0.3 * s
    b = fbm(3, 3, 81, 5); c = ramp(0.25 + 0.45 * t + 0.3 * b + 0.15 * h, 0x24391a, 0x3f6326, 0x5f8a34, 0x8aab4a, 0xb3bd68)
    save('hierba', lay(c, 0.45 + 0.55 * blur(h, 0.7)), blur(h, 0.7), 0.85 - 0.1 * h, depth=9, ao=0.8)
def pintado():
    b = fbm(4, 4, 91, 6); e = fbm(9, 9, 92, 6); chip = sm(0.27, 0.31, e * 0.8 + b * 0.5); f = fbm(48, 48, 93, 3); r = np.random.RandomState(6); sc = np.zeros((N, N))
    for k in range(26):
        x0, y0, a, l = r.rand() * N, r.rand() * N, r.rand() * np.pi, 20 + r.rand() * 90; s = np.linspace(0, l, int(l * 2)); sc[(y0 + np.sin(a) * s).astype(int) % N, (x0 + np.cos(a) * s).astype(int) % N] = r.rand()
    sc = blur(sc, 0.6) * 1.6; m = np.clip(1 - chip - sc * 0.5, 0, 1); paint = np.dstack([0.92 + 0.08 * b] * 3); rust = ramp(0.5 + e * 0.6 + f * 0.5, 0x3a2015, 0x6e3a1d, 0x99572a, 0x8d8a86)
    drip = sm(0.1, 0.4, fbm(24, 2, 94, 4)) * 0.12
    save('pintado', mix(rust, lay(paint, 1 - drip), m[..., None]), 0.6 + 0.25 * m + 0.05 * f + 0.05 * b, mix(0.85, 0.34 + 0.10 * b + drip, m), m, depth=3.5)
def metal():
    f = blur(np.random.RandomState(2).rand(N, N), (0.5, 22)); f = norm(f) - 0.5; b = fbm(4, 4, 95, 5); sm_ = sm(0.05, 0.5, fbm(5, 5, 96, 5))
    v = 0.62 + 0.5 * f + 0.12 * b; save('metal', ramp(v, 0x7f8388, 0xa3a7ab, 0xc3c6c9, 0xdfe1e2), 0.5 + 0.5 * f, 0.32 + 0.35 * f + 0.22 * sm_ + 0.08 * b, depth=1.8, ao=0.2)
def chapa():
    wv = 0.5 + 0.5 * np.sin(X * 2 * np.pi * 10); b = fbm(3, 4, 97, 6); rs = sm(0.05, 0.42, b + 0.35 * fbm(18, 3, 98, 4)); f = fbm(40, 40, 99, 3)
    seam = sm(3, 1, np.abs(Y - 0.5) * N); c = mix(np.dstack([0.80 + 0.1 * b] * 3), ramp(0.5 + f + 0.3 * b, 0x4a2412, 0x7e4420, 0xa9632f), (rs * 0.85)[..., None])
    save('chapa', lay(c, 0.75 + 0.25 * wv - seam * 0.35), wv * 0.8 + 0.06 * f * rs - seam * 0.1, 0.42 + 0.42 * rs + 0.1 * f, 1 - rs * 0.75, depth=16, ao=0.6)
def teja():
    n = 8; yy = Y * n; row = np.floor(yy).astype(int); fy = yy - row; xx = X * n + (row % 2) * 0.5; ci = np.floor(xx).astype(int); fx = xx - ci; i = (row % n) * n + ci % n; t = rnd(i, 2)
    ed = np.sqrt(np.clip(1 - (2 * fx - 1) ** 2, 0, 1)); tip = 0.72 + 0.28 * ed; on = sm(tip + 0.03, tip - 0.03, fy); b = fbm(14, 14, 6, 5)
    h = on * (0.35 + 0.55 * fy + 0.15 * ed) + (1 - on) * 0.18; c = ramp(0.45 + (t - 0.5) * 0.8 + 0.4 * b, 0x7c3a24, 0xa5532f, 0xc4713f, 0xd99360)
    save('teja', lay(c, 0.4 + 0.6 * np.maximum(on, 0.25) * (0.7 + 0.3 * ed)), h + 0.06 * b, 0.82 + 0.1 * b, depth=16)
def paja():
    h = np.zeros((N, N)); t = np.zeros((N, N)); r = np.random.RandomState(14)
    for k in range(5200):
        a = (r.rand() - 0.5) * 1.1 + (np.pi if r.rand() < 0.5 else 0); l = 24 + r.rand() * 56; x0, y0 = r.rand(2) * N; s = np.linspace(0, l, int(l * 1.6)); z = 0.25 + 0.75 * k / 5200; to = r.rand()
        for o in range(2): ix, iy = (x0 + np.cos(a) * s).astype(int) % N, (y0 + np.sin(a) * s + o).astype(int) % N; h[iy, ix] = z * (1 - 0.1 * o); t[iy, ix] = to
    c = ramp(0.2 + 0.6 * t + 0.2 * h, 0x7d5a1e, 0xb48a35, 0xd9b354, 0xf0d583); save('paja', lay(c, 0.4 + 0.6 * h), blur(h, 0.6), 0.82 - 0.12 * t, depth=9, ao=1.0)
def tela():
    u = np.sin(X * 2 * np.pi * 96); v = np.sin(Y * 2 * np.pi * 96); w = np.where(np.sin(X * 2 * np.pi * 48) * np.sin(Y * 2 * np.pi * 48) > 0, u, v); b = fbm(3, 3, 101, 5); fo = fbm(2, 3, 102, 3)
    save('tela', np.dstack([0.88 + 0.06 * w + 0.08 * b] * 3), 0.5 + 0.10 * w + 0.35 * fo, 0.9 + 0.05 * w, depth=5, ao=0.4)
def cuero():
    d1, d2, i = cells(40, 4); k = sm(0.0, 0.22, d2 - d1); b = fbm(4, 4, 111, 6); save('cuero', np.dstack([0.78 + 0.14 * k + 0.12 * b] * 3), 0.4 + 0.4 * k + 0.12 * b, 0.52 - 0.12 * k + 0.12 * b, depth=3)
def carton():
    b = fbm(4, 4, 121, 6); l = np.sin(Y * 2 * np.pi * 64); f = np.random.RandomState(9).rand(N, N) - 0.5; tape = sm(0.075, 0.07, np.abs(X - 0.5)); c = ramp(0.55 + 0.25 * b + 0.05 * l + 0.10 * f, 0x8f6a42, 0xb58c5c, 0xcda676)
    c = mix(c, ramp(0.6 + 0.3 * b, 0xb89a63, 0xdcc48c), (tape * 0.75)[..., None]); save('carton', c, 0.5 + 0.05 * l + 0.12 * b + tape * 0.05, 0.86 - tape * 0.42, depth=3, ao=0.3)
def roca():
    wx = X + 0.05 * fbm(4, 4, 7, 4); d1, d2, i = cells(5, 21, sy=2); st = fbm(3, 12, 131, 6, 0.55, y=Y + 0.08 * fbm(3, 3, 5, 3)); b = fbm(5, 5, 132, 7, 0.55); cr = sm(0.10, 0.0, d2 - d1 + 0.12 * b)
    v = 0.48 + 0.45 * st + 0.35 * b; save('roca', lay(ramp(v, 0x5e4a3a, 0x8c6d52, 0xb18c69, 0xcfae88), 1 - cr * 0.35), 0.5 + 0.35 * st + 0.3 * b - cr * 0.3 + 0.1 * rnd(i, 3), 0.9 + 0.06 * b, depth=20)
def lunar():
    b = fbm(4, 4, 141, 7, 0.55); h = 0.5 + 0.25 * b; r = np.random.RandomState(31); sh = np.zeros((N, N))
    for k in range(46):
        x0, y0 = r.rand(2); R = 6 + 42 * r.rand() ** 3; d = np.hypot((X - x0 + .5) % 1 - .5, (Y - y0 + .5) % 1 - .5) * N / R; p = np.where(d < 1, (d * d - 1) * 0.8, 0) + np.exp(-((d - 1.05) / 0.22) ** 2) * 0.45; h = h + p * min(R / 40, 1) * 0.35; sh += np.where(d < 1, 0.10, 0) * R / 40
    f = np.random.RandomState(4).rand(N, N) - 0.5; save('lunar', ramp(0.5 + 0.4 * b - sh + 0.09 * f, 0x55555a, 0x7b7a7e, 0x9d9b9c, 0xbdbab8), h + 0.02 * blur(f, 0.7) * 4, 0.95 + 0.0 * b, depth=13, ao=0.7)
def losa():
    g, i, gx, gy = blocks(4, 4, 3); i2 = (np.floor(Y * 4).astype(int) * 4 + np.floor(X * 4).astype(int)); fx, fy = (X * 4) % 1, (Y * 4) % 1; g = np.minimum(np.minimum(fx, 1 - fx), np.minimum(fy, 1 - fy)) * N / 4; k = sm(1.2, 4.0, g + 0.8 * fbm(30, 30, 5, 2)); t = rnd(i2, 8); b = fbm(10, 10, 151, 6)
    c = ramp(0.5 + (t - 0.5) * 0.45 + 0.35 * b, 0x77736d, 0x9a968e, 0xb8b3a8, 0xcfcabd); c = mix(np.array([0.25, 0.24, 0.22]) * np.ones((N, N, 1)), c, k[..., None]); save('losa', c, k * (0.75 + 0.07 * t) + 0.1 * b * k, 0.72 + 0.14 * b, depth=8)
def panel():
    h = np.full((N, N), 0.6); c = np.zeros((N, N)); r = np.random.RandomState(8); rects = [(0, 0, .5, .5), (.5, 0, 1, .25), (.5, .25, .75, .5), (.75, .25, 1, .5), (0, .5, .25, 1), (.25, .5, .75, .75), (.25, .75, .75, 1), (.75, .5, 1, 1)]
    bolt = np.zeros((N, N)); vent = np.zeros((N, N))
    for q, (x0, y0, x1, y1) in enumerate(rects):
        m = (X >= x0) & (X < x1) & (Y >= y0) & (Y < y1); g = np.minimum(np.minimum(X - x0, x1 - X), np.minimum(Y - y0, y1 - Y)) * N; h = np.where(m, 0.6 * sm(1, 5, g) + 0.08 * r.rand(), h); c = np.where(m, (r.rand() - 0.5) * 0.22 - 0.5 * sm(3, 0.5, g), c)
        for bx in (x0 + 12 / N, x1 - 12 / N):
            for by in (y0 + 12 / N, y1 - 12 / N): bolt = np.maximum(bolt, sm(4.2, 2.6, np.hypot(X - bx, Y - by) * N))
    vx = (X > .55) & (X < .7) & (Y > .3) & (Y < .45); vent = vx * (0.5 + 0.5 * np.sign(np.sin(Y * 2 * np.pi * 40))); b = fbm(5, 5, 161, 6); f = fbm(40, 40, 162, 3)
    v = 0.86 + c + 0.08 * b - vent * 0.45; save('panel', np.dstack([v] * 3), h + bolt * 0.18 - vent * 0.3, 0.38 + 0.16 * b + 0.05 * f, 1 - bolt * 0.6, depth=7)

def nieve():
    b = fbm(3, 3, 171, 7, 0.52); w = fbm(5, 14, 175, 5, x=X + 0.05 * fbm(2, 2, 177, 3)); f = np.random.RandomState(9).rand(N, N) - 0.5; g = blur(f, 0.6); br = sm(0.24, 0.34, blur(f, 0.5) + 0.0)
    c = ramp(0.62 + 0.30 * b + 0.16 * w + 0.25 * g, 0xb9cbe0, 0xdbe6f1, 0xf2f6fa, 0xfdfeff); save('nieve', c, 0.5 + 0.30 * b + 0.14 * w + 0.10 * g, 0.80 - 0.05 * b - 0.55 * br, depth=9, ao=0.45)

if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    todo = [liso, tabla, madera, adobe, piedra, ladrillo, hormigon, asfalto, arena, tierra, hierba, pintado, metal, chapa, teja, paja, tela, cuero, carton, roca, lunar, losa, panel, nieve]
    for f in todo:
        if len(sys.argv) < 2 or f.__name__ in sys.argv[1:]: f()
    print()
