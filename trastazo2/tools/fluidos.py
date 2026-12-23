#!/usr/bin/env python3
"""Simulates smoke, fire, an explosion and a splash in 3D and bakes them as films into assets/ui/fluidos.png.
16 x 16 frames of 128 px: rows 0-3 explosion, 4-7 smoke, 8-11 flame (loops), 12-13 splash, 14-15 a second smoke.
Red, green = which way it takes the light (right, up; 0.5 is neither), blue = heat (or foam), alpha = coverage.
Use: fluidos.py [explosion humo llama agua humo2]   (without names, all of them, each in a process of its own)."""
import numpy as np, os, sys, multiprocessing as mp
from PIL import Image
from scipy.fft import rfftn, irfftn, fftfreq, rfftfreq
from scipy.ndimage import map_coordinates, gaussian_filter, zoom
AQUI = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(AQUI, '..', 'assets', 'ui', 'fluidos.png'); TMP = os.path.join(AQUI, '..', 'build', 'fluidos'); C = 128
F = np.float32
def ruido(n, seed, s):
    r = np.random.RandomState(seed); o = sum(gaussian_filter(r.randn(n, n, n).astype(F), s / 2 ** i, mode='wrap') * (s / 2 ** i) ** 1.5 * (.6 ** i) for i in range(3)); return (o / np.abs(o).max()).astype(F)
class Caja:
    """A cube of n^3 cells; axes: x to the right, y up, z towards the camera. Speeds in cells per step."""
    def __init__(s, n):
        s.n = n; s.u = np.zeros((3, n, n, n), F); s.d = np.zeros((n, n, n), F); s.t = np.zeros((n, n, n), F); s.g = np.stack(np.meshgrid(*[np.arange(n, dtype=F)] * 3, indexing='ij'))
        k = [fftfreq(n), fftfreq(n), rfftfreq(n)]; K = np.meshgrid(*k, indexing='ij'); s.k = np.stack(K).astype(F) * 2 * np.pi; s.k2 = (s.k ** 2).sum(0); s.k2[0, 0, 0] = 1
        e = np.minimum(s.g, n - 1 - s.g).min(0); s.borde = np.clip(e / 5, 0, 1).astype(F)
    def paso(s, flota=0, pesa=0, remolino=0, infla=None, frena=1):
        n = s.n; u = s.u; u[1] += s.t * flota - s.d * pesa
        if remolino:
            gr = lambda a, i: (np.roll(a, -1, i) - np.roll(a, 1, i)) * .5
            w = np.stack([gr(u[2], 1) - gr(u[1], 2), gr(u[0], 2) - gr(u[2], 0), gr(u[1], 0) - gr(u[0], 1)]); m = np.sqrt((w ** 2).sum(0)); N = np.stack([gr(m, i) for i in range(3)]); N /= np.sqrt((N ** 2).sum(0)) + 1e-4
            u += remolino * np.stack([N[1] * w[2] - N[2] * w[1], N[2] * w[0] - N[0] * w[2], N[0] * w[1] - N[1] * w[0]]) * s.borde
        U = np.stack([rfftn(a, workers=1) for a in u]); dv = 1j * (s.k * U).sum(0)
        if infla is not None: dv -= rfftn(infla, workers=1)
        p = -dv / s.k2; p[0, 0, 0] = 0; U -= 1j * s.k * p; u = np.stack([irfftn(a, s=(n, n, n), workers=1) for a in U]).astype(F) * frena
        q = s.g - u; ad = lambda a: map_coordinates(a, q, order=1, mode='constant', prefilter=False)
        def fino(a):          # MacCormack: keeps the small curls
            b = ad(a); c = map_coordinates(b, s.g + u, order=1, mode='constant', prefilter=False); r = b + .5 * (a - c); return np.clip(r, np.minimum(b * .8, b), b * 1.2 + .002)
        s.u = np.stack([ad(a) for a in u]) * s.borde; s.d = np.maximum(fino(s.d), 0) * s.borde; s.t = np.maximum(fino(s.t), 0) * s.borde

def pinta(d, t, k, kl, calor=1.0):
    """One frame: how much it covers, which side takes the light, and its heat."""
    d = gaussian_filter(d, .7); r = np.maximum(d, 0) * k; tau = np.cumsum(r[:, :, ::-1], 2)[:, :, ::-1] - r; ve = np.exp(-tau); w = ve * (1 - np.exp(-r)); a = 1 - np.exp(-r.sum(2)); b = d * kl
    luz = lambda e, inv: (np.exp(-(np.cumsum(b[::-1] if e == 0 else b[:, ::-1], e)[(slice(None, None, -1),) if e == 0 else (slice(None), slice(None, None, -1))] if inv else np.cumsum(b, e))) * w).sum(2)
    dr, iz, ar, ab = luz(0, True), luz(0, False), luz(1, True), luz(1, False); nx = (dr - iz) / (dr + iz + 1e-3); ny = (ar - ab) / (ar + ab + 1e-3)
    h = 1 - np.exp(-(np.maximum(t, 0) ** 2 * calor * np.exp(-tau * .45)).sum(2)); return nx, ny, h, a
def cuadro(nx, ny, h, a, det=None):
    """To 128 px, y down, with the colours spread under the clear edges."""
    n = a.shape[0]; z = lambda m: zoom(m.astype(F), C / n, order=3, mode='nearest', grid_mode=True).T[::-1]; a = np.clip(z(a), 0, 1); h = np.clip(z(h), 0, 1); nx = z(nx); ny = z(ny)
    if det is not None: a = np.clip(a * (1 + det[1]) - det[1] * (.5 + .5 * det[0]), 0, 1)
    p = np.clip(a, .0, 1) + 1e-4; w = gaussian_filter(p, 5) + 1e-5; m = np.clip(a * 8, 0, 1); nx = nx * m + (1 - m) * gaussian_filter(nx * p, 5) / w; ny = ny * m + (1 - m) * gaussian_filter(ny * p, 5) / w
    Y, X = np.mgrid[0:C, 0:C] / (C - 1) * 2 - 1; e = np.maximum(np.abs(X), np.abs(Y)); q = np.clip((.965 - e) / .10, 0, 1); q = q * q * (3 - 2 * q)
    return np.dstack([np.clip(nx * .5 + .5, 0, 1), np.clip(ny * .5 + .5, 0, 1), h * q, a * q])
def detalle(seed, e): r = np.random.RandomState(seed); d = sum(gaussian_filter(r.randn(C, C), s) * s ** 1.5 for s in (2, 4, 8)); return d / np.abs(d).max(), e

def explosion(N=96, M=64):
    s = Caja(N); g = s.g; c = np.array([N / 2, N * .34, N / 2])[:, None, None, None]; R = np.sqrt(((g - c) ** 2).sum(0)); no = ruido(N, 5, 9); no2 = ruido(N, 8, 4); fr = []; m = np.clip((N * .106 * (1 + no * .9) - R) / 2.5, 0, 1)
    s.t = m * (1 + .5 * no2); s.d = m * .5; s.u = (g - c) / (R + 2) * m * (1.35 + 1.6 * no2)
    for i in range(M):
        for j in range(2):
            v = (i * 2 + j) / (2 * M); f = np.exp(-v * 26); ex = np.clip(s.t, 0, 1.4) * (.40 * f + .0075) * (1 + .8 * no); s.paso(flota=.042 * (.3 + min(1, v * 7)), pesa=.0015, remolino=.30 * (1 - v * .5), infla=ex, frena=.968 if v < .2 else .983)
            arde = np.clip(s.t, 0, 2); s.d += arde * .030 * (1 - v) ** 2; s.t *= 1 - .016 - .030 * np.clip(1 - s.t, 0, 1); s.t = np.maximum(s.t - .0030 - .0065 * v, 0); s.d *= .9975 - .020 * v ** 3
        v = i / (M - 1); q = 1 - np.clip((v - .62) / .38, 0, 1) ** 1.6; R2 = np.sqrt(((g - N / 2) ** 2).sum(0)) / (N / 2); bo = np.clip((1.06 - R2) / .22, 0, 1); nx, ny, h, a = pinta((s.d + s.t * .35) * bo, s.t * bo, .60, .22, .34); fr.append(cuadro(nx, ny, h, a * q, detalle(1, .10 + .9 * v ** 2.5)))
    return fr
def humo(N=96, M=64, sem=21):
    s = Caja(N); g = s.g; r = np.random.RandomState(sem); no = ruido(N, sem, 8); no2 = ruido(N, sem + 1, 5); s.d[:] = 0; fr = []
    for i in range(9):
        c = np.array([N / 2, N * .46, N / 2]) + (r.rand(3) - .5) * N * .20; q = N * (.095 + .06 * r.rand()); R = np.sqrt(((g - c[:, None, None, None]) ** 2).sum(0)); m = np.clip((q * (1 + no * .7) - R) / 3, 0, 1); s.d = np.maximum(s.d, m * (.7 + .5 * r.rand())); s.t = np.maximum(s.t, m * .5)
    c = np.array([N / 2, N * .46, N / 2])[:, None, None, None]; R = np.sqrt(((g - c) ** 2).sum(0)); s.u = (g - c) / (R + 3) * np.clip(1.4 - R / (N * .24), 0, 1) * (1.5 + 2.6 * no2)
    for i in range(M):
        for j in range(2):
            v = (i * 2 + j) / (2 * M); s.paso(flota=.022, pesa=.002, remolino=.36 * (1 - v * .5), infla=np.clip(s.d, 0, 1) * (.105 * np.exp(-v * 7) + .016), frena=.982); s.t *= .985; s.d *= .996 - .008 * v
        v = i / (M - 1); q = 1 - np.clip((v - .45) / .55, 0, 1) ** 1.5; nx, ny, h, a = pinta(s.d, s.t * 0, .34 * (1 - .35 * v), .16, 0); fr.append(cuadro(nx, ny, h * 0, a * q, detalle(2 + sem, .05 + 1.0 * v ** 2)))
    return fr
def llama(N=96, M=64):
    s = Caja(N); g = s.g; X = (g[0] - N / 2) / N; Z = (g[2] - N / 2) / N; Y = g[1] / N; rs = np.random.RandomState(4); K = 16; T = []; ce = rs.rand(7, 4)
    for i in range(46 + M + K):
        for j in range(2):
            t = (i + j / 2); f = np.zeros_like(s.t)
            for k in range(7): a = ce[k, 0] * 6.28 + t * .05 * (ce[k, 1] - .5); q = .13 * ce[k, 2] ** .5; R = np.sqrt((X - np.cos(a) * q) ** 2 + (Z - np.sin(a) * q) ** 2 + ((Y - .105) * 1.5) ** 2); f = np.maximum(f, np.clip((.062 * (1 + .45 * np.sin(t * (.21 + .2 * ce[k, 3]) + k * 2)) - R) / .02, 0, 1))
            s.t = np.maximum(s.t, f * 1.15); s.d = np.maximum(s.d, f * .25); s.u[1] += f * .10; s.u[0] += .022 * np.sin(t * .23 + Y * 9) * s.t; s.u[2] += .022 * np.sin(t * .19 + Y * 8 + 2) * s.t
            s.paso(flota=.088, pesa=0, remolino=.34, infla=np.clip(s.t, 0, 1) * .012, frena=.985); s.t = np.maximum(s.t * .984 - .0075 - .010 * np.clip(Y - .3, 0, 1), 0); s.d = s.d * .965 + s.t * .006
        if i >= 46: nx, ny, h, a = pinta(s.t * .30 + s.d * .25, s.t, .34, .2, .22); T.append(cuadro(nx, ny, h, a, None))
    return [T[i + K] if i < M - K else T[i + K] * (1 - (i - (M - K) + 1) / (K + 1)) + T[i - (M - K)] * ((i - (M - K) + 1) / (K + 1)) for i in range(M)]
def agua(M=32):
    r = np.random.RandomState(9); fr = []; S = 384; L = 150; m = 130; k = np.repeat(np.arange(L), m); n = L * m; tipo = np.where(np.arange(L) < 96, 0, np.where(np.arange(L) < 124, 1, 2))[k]      # threads of water: the crown, loose ones, and the jet in the middle
    an = (r.rand(L) * 6.2832)[k] + .05 * r.randn(n); vl = r.rand(L)[k]; u = r.rand(n); v = np.where(tipo == 0, .72 + .55 * vl ** 1.5, np.where(tipo == 1, .55 + .95 * vl, .95 + .50 * vl)) * (.42 + .58 * u); el = np.where(tipo == 0, 1.04 + .10 * (r.randn(L)[k]), np.where(tipo == 1, .75 + .25 * r.randn(L)[k], 1.47 + .05 * r.randn(L)[k])) + .02 * r.randn(n); t0 = np.where(tipo == 2, .17 + .12 * r.rand(L)[k], .04 * r.rand(L)[k]) + .05 * (1 - u); tam = .45 + 1.1 * r.rand(n) ** 3
    vx = v * np.cos(el) * np.cos(an) * .95; vz = v * np.cos(el) * np.sin(an) * .95; vy = v * np.sin(el) * 2.0; rad = np.where(tipo == 2, .05, .20); x0 = np.cos(an) * rad; z0 = np.sin(an) * rad; gr = 2.75
    for i in range(M):
        th = np.zeros((S, S), F); fino = np.zeros((S, S), F)
        for b in range(4):
            t = (i + .6 + b * .22) / M * 1.42 - t0; ok = t > 0; x = x0 + vx * t; y = -.82 + vy * t - gr * t * t * .5; ok &= y > -.85; px = np.clip((x + 1) * .5 * S, 1, S - 2).astype(int)[ok]; py = np.clip((1 - y) * .5 * S + (z0 + vz * t) * S * .07, 1, S - 2).astype(int)[ok]; w = (tam * np.exp(-np.maximum(t, 0) * 1.3))[ok]; g = tam[ok] > .75; np.add.at(th, (py[g], px[g]), w[g]); np.add.at(fino, (py[~g], px[~g]), w[~g])
        v = i / (M - 1); nieb = gaussian_filter(th + fino, 13); den = gaussian_filter(th, 2.1) * 9 + gaussian_filter(fino, 1.15) * 3.2; lam = gaussian_filter(th + fino, 5) * 5.5; a = 1 - np.exp(-(den * .85 + lam * .38 + nieb * 2.2)); esp = 1 - np.exp(-(den * .55 + lam * .3)); gy, gx = np.gradient(gaussian_filter(den, 1.6) * 1.2 + lam * 2.6 + nieb * 16); l = np.sqrt(gx * gx + gy * gy + .30)
        q = (1 - np.clip((v - .66) / .34, 0, 1) ** 1.4) * min(1, (i + 1) / 2); z = lambda m: m.reshape(C, 3, C, 3).mean((1, 3)); A = z(a) * q; W = z(a) + 1e-4; f = np.dstack([z((-gx / l * .42 + .5) * (a + 1e-4)) / W, z((gy / l * .42 + .5) * (a + 1e-4)) / W, z(esp * (a + 1e-4)) / W, A]); yy, xx = np.mgrid[0:C, 0:C] / (C - 1) * 2 - 1; f[..., 3] *= np.clip((.98 - np.maximum(np.abs(xx), np.abs(yy))) / .10, 0, 1); fr.append(np.clip(f, 0, 1))
    return fr
TODO = {'explosion': (explosion, 0), 'humo': (humo, 4), 'llama': (llama, 8), 'agua': (agua, 12), 'humo2': (lambda: humo(M=32, sem=40), 14)}
def hace(n):
    os.makedirs(TMP, exist_ok=True); fr = TODO[n][0](); np.save(f'{TMP}/{n}.npy', (np.stack(fr) * 255 + .5).astype(np.uint8)); print(n, len(fr), 'fotogramas', flush=True)
if __name__ == '__main__':
    q = sys.argv[1:] or list(TODO); ps = [mp.Process(target=hace, args=(n,)) for n in q]; [p.start() for p in ps]; [p.join() for p in ps]; assert all(p.exitcode == 0 for p in ps)
    im = np.zeros((C * 16, C * 16, 4), np.uint8)
    for n, (_, fila) in TODO.items():
        if not os.path.exists(f'{TMP}/{n}.npy'): continue
        for i, f in enumerate(np.load(f'{TMP}/{n}.npy')): y, x = (fila + i // 16) * C, i % 16 * C; im[y:y + C, x:x + C] = f
    im[..., :3][im[..., 3] == 0] //= 8; im[..., :3][im[..., 3] == 0] *= 8; Image.fromarray(im, 'RGBA').save(OUT, optimize=True); print(OUT, os.path.getsize(OUT) // 1024, 'KB')
