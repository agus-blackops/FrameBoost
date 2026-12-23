#!/usr/bin/env python3
"""Sculpts the characters of Trastazo 2 with distance functions and turns them into skinned meshes (assets/char/*.wch).
Everybody shares the skeleton of BONES; each piece of clothing is its own closed surface, so the borders are crisp."""
import numpy as np, os, struct, sys
from skimage.measure import marching_cubes
import fast_simplification
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'assets', 'char')
Q = 0.70710678
SH, EL, WR = 0.185, 0.27, 0.25                       # shoulder half width, upper arm, forearm
def armp(s, a, inn=0.0, fw=0.0):
    """Point of the arm in the rest pose (arms 45 degrees down): a along it, inn towards the palm, fw forwards."""
    return np.array([s * SH + s * Q * a - s * Q * inn, 1.385 - Q * a - Q * inn, -fw])
PIV = [(0, .95, 0), (0, 1.08, 0), (0, 1.455, .005)] + [tuple(armp(-1, a)) for a in (0, EL, EL + WR)] + [tuple(armp(1, a)) for a in (0, EL, EL + WR)] + \
      [(-.098, .90, 0), (-.098, .49, 0), (-.098, .09, .01), (.098, .90, 0), (.098, .49, 0), (.098, .09, .01)]
PEL, CHE, HEA, UL, FL, HL, UR, FR, HR, TL, SL, OL, TR, SR, OR = range(15)
ARM = {-1: (UL, FL, HL), 1: (UR, FR, HR)}; LEG = {-1: (TL, SL, OL), 1: (TR, SR, OR)}
TELA, PIEL, CARA, OJO, METAL, BRILLO, CUERO, PELO, CRISTAL, CAPA, ALA, SANDIA, BOCA, CEJA, PARPADO, UNA = range(16)      # the cape and the wings move in the shader
# The face, the lids and the fingers move in the shader too (Glsl.GESTO): the fourth byte of each vertex says how much of the jaw or which finger it is.
YB = 1.530; ABRE = .0070                              # the mouth, and half of how open it is sculpted
def quijada(p):
    d = np.maximum(np.abs(p[:, 0]) - .031, 0) + np.maximum(p[:, 2] + .112, 0) * .8; b = .0025 + .75 * d; m = np.clip(.5 + (YB - p[:, 1]) / (2 * b), 0, 1); return m * m * (3 - 2 * m)
DEDOS = ((.093, .035, .070), (.097, .0118, .078), (.094, -.0115, .073), (.086, -.0335, .057))          # knuckle (from the wrist), sideways, length
def dedo(p):
    s = np.where(p[:, 0] < 0, -1., 1.); q = np.stack([s * (p[:, 0] - s * SH), 1.385 - p[:, 1]], -1) * Q; u = q.sum(1) - EL - WR; v = q[:, 1] - q[:, 0]; f = -p[:, 2]
    i = np.argmin([np.abs(f - d[1]) for d in DEDOS], 0) + 1; i[u < .055] = 0
    a, b = np.array([.026, .008, .030]), np.array([.092, .030, .080]); q = np.stack([u, v, f], -1); t = np.clip(((q - a) @ (b - a)) / ((b - a) @ (b - a)), 0, 1); d = np.linalg.norm(q - a - t[:, None] * (b - a), axis=1); i[(d < .021) & (f > .030) & (u < .110) & (f > .030 + .10 * np.maximum(u - .06, 0) + .25 * np.maximum(u - .085, 0))] = 5
    return i

# ---------------------------------------------------------------------------------- shapes ----
def cap(a, b, ra, rb, bone, bone2=None): return ('cap', np.array(a, float), np.array(b, float), ra, rb, bone, bone2)
def ell(c, r, bone, rot=None): return ('ell', np.array(c, float), np.array(r, float), rot, None, bone, None)
def box(c, h, rd, bone, rot=None): return ('box', np.array(c, float), np.array(h, float), rd, rot, bone, None)
def tor(c, R, r, sq, bone): return ('tor', np.array(c, float), R, r, sq, bone, None)
def rz(a): c, s = np.cos(a), np.sin(a); return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1.]])
def rx(a): c, s = np.cos(a), np.sin(a); return np.array([[1, 0, 0], [0, c, -s], [0, s, c.item() if hasattr(c, 'item') else c]])
def ry(a): c, s = np.cos(a), np.sin(a); return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
def dist(pr, p):
    k = pr[0]
    if k == 'cap':
        a, b = pr[1], pr[2]; ab = b - a; t = np.clip(((p - a) @ ab) / max(ab @ ab, 1e-9), 0, 1); return np.linalg.norm(p - a - t[:, None] * ab, axis=1) - (pr[3] + (pr[4] - pr[3]) * t)
    if k == 'ell':
        q = p - pr[1]; q = q @ pr[3] if pr[3] is not None else q; r = pr[2]; k0 = np.linalg.norm(q / r, axis=1); k1 = np.linalg.norm(q / (r * r), axis=1); return np.where(k0 < 1e-6, -r.min(), k0 * (k0 - 1) / np.maximum(k1, 1e-9))
    if k == 'box':
        q = p - pr[1]; q = q @ pr[4] if pr[4] is not None else q; d = np.abs(q) - pr[2] + pr[3]; return np.linalg.norm(np.maximum(d, 0), axis=1) + np.minimum(d.max(1), 0) - pr[3]
    if k == 'tor':
        q = p - pr[1]; l = np.sqrt((q[:, 0] / pr[4]) ** 2 + q[:, 2] ** 2) - pr[2]; return np.sqrt(l * l + q[:, 1] ** 2) - pr[3]
def smin(a, b, k): h = np.maximum(k - np.abs(a - b), 0) / k; return np.minimum(a, b) - h * h * k * 0.25

class G:
    """One surface: smooth union of shapes, minus others, optionally cut and hollowed."""
    def __init__(s, pal, typ, prims, k=0.03, res=0.014, tris=900, cut=(), ck=0.01, shell=0, clip=None, rough=None):
        s.pal, s.typ, s.prims, s.k, s.res, s.tris, s.cut, s.ck, s.shell, s.clip, s.rough = pal, typ, prims, k, res, tris, cut, ck, shell, clip, rough; s.pesos = None; s.extra = None
    def f(s, p):
        d = None
        for pr in s.prims: e = dist(pr, p); d = e if d is None else smin(d, e, s.k)
        if s.shell: d = np.abs(d + s.shell) - s.shell
        for pr in s.cut: d = -smin(-d, dist(pr, p), s.ck)
        if s.clip is not None: d = np.maximum(d, s.clip(p))
        if s.rough is not None: d = d + s.rough(p)
        return d
    def w(s, p):
        W = np.zeros((len(p), 15))
        if s.pesos: s.pesos(p, W); return W
        for pr in s.prims:
            e = np.exp(-np.maximum(dist(pr, p), -0.03) / 0.022)
            if pr[6] is None: W[:, pr[5]] += e
            else:
                a, b = pr[1], pr[2]; ab = b - a; t = np.clip(((p - a) @ ab) / (ab @ ab), 0, 1); W[:, pr[5]] += e * (1 - t); W[:, pr[6]] += e * t
        return W
    def bounds(s):
        lo, hi = np.full(3, 9.), np.full(3, -9.)
        for pr in s.prims:
            if pr[0] == 'cap': r = max(pr[3], pr[4]); lo = np.minimum(lo, np.minimum(pr[1], pr[2]) - r); hi = np.maximum(hi, np.maximum(pr[1], pr[2]) + r)
            else: r = {'ell': lambda: pr[2].max(), 'box': lambda: np.linalg.norm(pr[2]), 'tor': lambda: pr[2] * max(pr[4], 1) + pr[3]}[pr[0]](); lo = np.minimum(lo, pr[1] - r); hi = np.maximum(hi, pr[1] + r)
        return lo - 0.04, hi + 0.04

class Hecha:
    """A surface already made of points: eyes, lids, nails."""
    def __init__(s, pal, typ, bone, piezas, extra=0, f=None): s.pal, s.typ, s.bone, s.ex, s.F = pal, typ, bone, extra, f; s.vs, s.nn, s.fs, s.bs, s.es = [], [], [], [], []; n = 0; [s.pon(*x) for x in piezas]
    def pon(s, P, N, bone=None, ex=None):          # P, N: grids of points, h x w x 3
        h, w, _ = P.shape; n = sum(map(len, s.vs)); i = np.arange(h * w).reshape(h, w); a, b, c, d = i[:-1, :-1].ravel(), i[:-1, 1:].ravel(), i[1:, 1:].ravel(), i[1:, :-1].ravel(); f = np.concatenate([np.stack([a, b, c], -1), np.stack([a, c, d], -1)])
        V, M = P.reshape(-1, 3), N.reshape(-1, 3); k = np.cross(V[f[:, 1]] - V[f[:, 0]], V[f[:, 2]] - V[f[:, 0]]); f = f[np.linalg.norm(k, axis=1) > 1e-10]; k = np.cross(V[f[:, 1]] - V[f[:, 0]], V[f[:, 2]] - V[f[:, 0]]); m = (k * M[f].sum(1)).sum(1) < 0; f[m] = f[m][:, ::-1]
        s.vs.append(V); s.nn.append(M); s.fs.append(f + n); s.bs.append(np.full(len(V), s.bone if bone is None else bone)); s.es.append(np.full(len(V), s.ex if ex is None else ex))
    def f(s, p): return s.F(p) if s.F else np.full(len(p), 9.)
def globo(c, r, a0, a1, b0, b1, n, m, g=None):
    """Piece of an ellipsoid. a: around the axis x (0 to the front, up positive), b: from one side to the other."""
    a, b = np.meshgrid(np.linspace(a0, a1, n), np.linspace(b0, b1, m), indexing='ij'); q = np.stack([np.sin(b), np.cos(b) * np.sin(a), -np.cos(b) * np.cos(a)], -1); r = np.array(r); N = q / r; N /= np.linalg.norm(N, axis=-1)[..., None]; P = q * r
    if g is not None: P = P @ g.T; N = N @ g.T
    return P + np.array(c), N

def bloque(g):
    """The surface of a piece in all its detail. Only looks closely where the surface goes by."""
    lo, hi = g.bounds(); K = 5; m = np.ceil((hi - lo) / (g.res * K)).astype(int); n = m * K + 1; ax = [lo[i] + np.arange(n[i]) * g.res for i in range(3)]
    ev = lambda q: np.concatenate([g.f(c) for c in np.array_split(q, max(1, len(q) // 100000))])
    c = ev(np.stack(np.meshgrid(*[a[::K] for a in ax], indexing='ij'), -1).reshape(-1, 3)).reshape(m + 1); a = np.abs(c); e = [a[i:m[0] + i, j:m[1] + j, k:m[2] + k] for i in (0, 1) for j in (0, 1) for k in (0, 1)]; act = np.min(e, 0) < 1.9 * K * g.res
    v = np.repeat(np.repeat(np.repeat(np.where(c > 0, 1., -1.), K, 0), K, 1), K, 2)[:n[0], :n[1], :n[2]]; b = np.repeat(np.repeat(np.repeat(act, K, 0), K, 1), K, 2); f = np.zeros(n, bool)
    for i in (0, 1):
        for j in (0, 1):
            for k in (0, 1): f[i:n[0] - 1 + i, j:n[1] - 1 + j, k:n[2] - 1 + k] |= b
    q = np.argwhere(f); v[f] = ev(lo + q * g.res)
    if v.min() >= 0: return None
    vs, fs, _, _ = marching_cubes(v, 0.0, spacing=(g.res,) * 3); return vs + lo, fs
LEJOS = .22          # what is left of each piece in the simple version, for people far away
def mesh(groups, name, junto=()):
    """junto: what it will be worn with, so that it is shaded as if it were there."""
    todo = [None if isinstance(g, Hecha) else bloque(g) for g in groups]; a = malla(groups, junto, todo, False); b = malla(groups, junto, todo, True); n = len(a[0])
    with open(f'{OUT}/{name}.wch', 'wb') as f:
        assert n + len(b[0]) < 65536; f.write(struct.pack('<4siiiii', b'WCH2', n + len(b[0]), len(a[1]) * 3, a[2], len(b[1]) * 3, b[2])); f.write(a[0].tobytes()); f.write(b[0].tobytes()); f.write(a[1].astype('<u2').tobytes()); f.write((b[1] + n).astype('<u2').tobytes())
    print(f'{name}: {n} v {len(a[1])} t, lejos {len(b[1])} t', flush=True)

def malla(groups, junto, todo, lejos):
    o = sorted(range(len(groups)), key=lambda i: groups[i].typ == CRISTAL); groups = [groups[i] for i in o]; todo = [todo[i] for i in o]; solid = 0
    P, NN, B, WW, M, F = [], [], [], [], [], []; base = 0
    todos = groups + [g for g in junto if g.typ != CRISTAL]; allf = lambda p: np.min([g.f(p) for g in todos], axis=0)
    for gi, g in enumerate(groups):
        if isinstance(g, Hecha):
            vs, nn, fs, bb, ee = map(np.concatenate, (g.vs, g.nn, g.fs, g.bs, g.es))
            if lejos and g.typ in (UNA, BOCA): continue
            occ = np.ones(len(vs))
            for h, k in ((0.03, 0.35), (0.08, 0.3), (0.17, 0.25)): occ -= k * np.clip(1 - allf(vs + nn * h) / h, 0, 1)
            P.append(vs); NN.append(nn); B.append(np.stack([bb] * 4, -1)); WW.append(np.tile([1., 0, 0, 0], (len(vs), 1))); M.append(np.stack([np.full(len(vs), g.pal), np.full(len(vs), g.typ), np.clip(occ, .1, 1) * 255, ee], -1)); F.append(fs + base); base += len(vs); solid += len(fs) * 3; continue
        if lejos and g.typ == BOCA: continue
        tris = int(max(g.tris * LEJOS, 60)) if lejos else g.tris
        if todo[gi] is None: print('  empty', gi); continue
        vs, fs = todo[gi]
        if len(fs) > tris: vs, fs = fast_simplification.simplify(vs.astype(np.float32), fs.astype(np.int32), target_count=tris, agg=4)
        e = 0.010 if g.typ == PELO and g.rough is not None else 0.004; grad = lambda q: np.stack([g.f(q + np.eye(3)[i] * e) - g.f(q - np.eye(3)[i] * e) for i in range(3)], -1)
        vs = vs.astype(float)
        for _ in range(2): nn = grad(vs); nn /= np.maximum(np.linalg.norm(nn, axis=1), 1e-9)[:, None]; vs = vs - nn * np.clip(g.f(vs), -0.01, 0.01)[:, None]
        nn = grad(vs); nn /= np.maximum(np.linalg.norm(nn, axis=1), 1e-9)[:, None]
        a, b, c = vs[fs[:, 0]], vs[fs[:, 1]], vs[fs[:, 2]]; fn = np.cross(b - a, c - a); flip = (fn * nn[fs].sum(1)).sum(1) < 0; fs[flip] = fs[flip][:, ::-1]
        others = [o for o in groups if o is not g and o.typ not in (CRISTAL, OJO, PARPADO, UNA, BOCA)]
        if others and g.typ != CRISTAL:
            ho = lambda q: np.min([o.f(q) for o in others], axis=0) < -0.012; hid = ho(vs); t = hid[fs].all(1); A = [vs[fs[t][:, i]] for i in range(3)]; t[t] = ho((A[0] + A[1] + A[2]) / 3) & ho((A[0] + A[1]) / 2) & ho((A[1] + A[2]) / 2) & ho((A[2] + A[0]) / 2); fs = fs[~t]
        used = np.unique(fs); re = np.full(len(vs), -1); re[used] = np.arange(len(used)); vs, nn, fs = vs[used], nn[used], re[fs]
        occ = np.ones(len(vs))
        for h, k in ((0.03, 0.35), (0.08, 0.3), (0.17, 0.25)): occ -= k * np.clip(1 - allf(vs + nn * h) / h, 0, 1)
        w = g.w(vs); top = np.argsort(-w, 1)[:, :4]; ww = np.take_along_axis(w, top, 1); ww = np.where(ww < ww[:, :1] * 0.03, 0, ww); ww /= ww.sum(1)[:, None]
        P.append(vs); NN.append(nn); B.append(top); WW.append(ww); M.append(np.stack([np.full(len(vs), g.pal), np.full(len(vs), g.typ), np.clip(occ, 0.1, 1) * 255, np.zeros(len(vs)) if g.extra is None else g.extra(vs)], -1)); F.append(fs + base); base += len(vs)
        if g.typ != CRISTAL: solid += len(fs) * 3
    P, NN, B, WW, M, F = map(np.concatenate, (P, NN, B, WW, M, F)); assert len(P) < 65536
    w8 = np.floor(WW * 255 + 0.5).astype(int); w8[:, 0] += 255 - w8.sum(1)
    rec = np.zeros(len(P), dtype=[('p', '<i2', 4), ('n', 'i1', 4), ('b', 'u1', 4), ('w', 'u1', 4), ('m', 'u1', 4)])
    rec['p'][:, :3] = np.round(P * 8192); rec['n'][:, :3] = np.round(NN * 127); rec['b'] = B; rec['w'] = w8; rec['m'] = np.round(M).astype(np.uint8)
    return rec, F, solid

# ----------------------------------------------------------------------------- body parts ----
def cabeza(pal=0, nariz=1.0, jaw=1.0, orejas=True, w=1.0, ceja=1.0, labio=1.0):
    y = 1.60; n = nariz; S = (-1, 1); j = .5 + .5 * jaw; EO = [np.array([s * .050, 1.612, -.098]) for s in S]; RO = np.array([.0335, .036, .030])
    p = [ell((0, y + .043, .018), (.124 * w, .120, .132), HEA), ell((0, y + .050, -.052), (.096 * w, .072, .066), HEA),                       # skull, forehead
         ell((0, y - .040, -.030), (.092 * w * j, .086, .090), HEA), ell((0, y - .104, -.076), (.036 * jaw, .025, .030), HEA)]                       # face, chin
    p += [cap((s * .076 * w * j, y - .055, .002), (s * .034 * jaw, y - .100, -.064), .026, .022, HEA) for s in S]                                     # jaw
    p += [ell((s * .064 * w, y - .026, -.074), (.032, .024, .032), HEA) for s in S] + [ell((s * .042 * w, y - .060, -.078), (.036, .036, .034), HEA) for s in S]          # cheekbones, cheeks
    p += [cap((s * .016, y + .052, -.110), (s * .074, y + .050, -.088), .017, .013, HEA) for s in S]                                                  # brow ridge
    p += [cap((0, y + .036, -.110), (0, y - .010, -.137), .0125, .0130 * n, HEA), ell((0, y - .018, -.1435 - .006 * n), (.0165 * n, .0150 * n, .0165 * n), HEA)] + [ell((s * .0165 * n, y - .0235, -.133), (.0105 * n, .0095 * n, .0140 * n), HEA) for s in S]      # nose
    p += [ell((0, YB, -.103), (.036, .024, .020), HEA)]                                                                                              # what is behind the lips
    p += [cap((s * .008, YB + ABRE + .0065, -.1275), (s * .032, YB + ABRE - .0010, -.1100), .0072 * labio, .0040, HEA) for s in S] + [cap((-.012, YB - ABRE - .0070, -.1260), (.012, YB - ABRE - .0070, -.1260), .0088 * labio, .0088 * labio, HEA)] + [cap((s * .012, YB - ABRE - .0070, -.1260), (s * .032, YB - ABRE + .0010, -.1100), .0085 * labio, .0040, HEA) for s in S]
    if orejas:
        for s in S: p += [ell((s * .126 * w, y + .002, .016), (.013, .036, .024), HEA, ry(s * .35)), ell((s * .122 * w, y - .030, .008), (.011, .013, .012), HEA)]
    c = [ell((s * .050, y + .0155, -.126), (.0335, .0295, .0270), HEA) for s in S]      # sockets
    c += [ell((0, YB, -.092), (.031, .0165, .034), HEA), ell((0, YB, -.125), (.0335, ABRE * 1.12, .040), HEA)] + ([ell((s * .1405 * w, y + .006, .012), (.010, .022, .013), HEA, ry(s * .35)) for s in S] if orejas else [])
    q = G(pal, CARA, p, k=.030, res=.0052, tris=5200, cut=c, ck=.007); q.extra = lambda v: quijada(v) * 255; bo = []
    for ar, yy, k, m in ((1, YB + .0085, .0062, 0), (0, YB - .0105, .0055, 1)):          # teeth and tongue
        g = G(1, BOCA, [cap((np.sin(a) * .024, yy, -.082 - np.cos(a) * .026), (np.sin(a + .36) * .024, yy, -.082 - np.cos(a + .36) * .026), k, k, HEA) for a in np.arange(-1.26, 1.0, .36)], k=.0015, res=.0036, tris=260); g.extra = lambda v, m=m: np.full(len(v), 255. * m); bo.append(g)
    g = G(2, BOCA, [ell((0, YB - .0115, -.086), (.0185, .0070, .025), HEA)], res=.004, tris=120); g.extra = lambda v: np.full(len(v), 255.); bo.append(g)
    ojo = Hecha(0, OJO, HEA, [globo(e, RO, -1.35, 1.35, -1.45, 1.45, 11, 15) for e in EO], f=lambda p: np.min([dist(ell(e, RO, HEA), p) for e in EO], 0))
    pa = Hecha(pal, PARPADO, HEA, [])
    for e in EO:
        for a0, a1, m, sg in ((np.radians(35), np.radians(170), 0, 1), (np.radians(-38), np.radians(-160), 255, -1)):
            R = RO + .0016; P, N = globo(e, R, a0, a1, -1.50, 1.50, 9, 13); P2, N2 = globo(e, R + .0014, a0 + sg * .05, a1, -1.50, 1.50, 9, 13); P2[-1] = P[-1]; bP, _ = globo(e, RO + .0004, a0 + sg * .015, a0 + sg * .1, -1.50, 1.50, 2, 13); t = np.zeros_like(N[0]); t[:, 1] = -sg; t[:, 2] = -.35; t /= np.linalg.norm(t[0])
            pa.pon(np.concatenate([bP[:1], P[:1], P2]), np.concatenate([t[None], (t + N[0])[None] / np.linalg.norm(t + N[0], axis=1)[None, :, None], N2]), ex=m)
    ce = G(5, CEJA, [cap((s * .018, y + .0600, -.1290), (s * .050, y + .0685, -.1200), .0068 * ceja, .0066 * ceja, HEA) for s in S] + [cap((s * .050, y + .0685, -.1200), (s * .083, y + .0590, -.0965), .0066 * ceja, .0032, HEA) for s in S], k=.004, res=.0038, tris=360)
    return [q, ojo, pa, ce] + bo + [G(pal, PIEL, [cap((0, 1.36, .016), (0, 1.52, .004), .057, .050, CHE, HEA)] + [cap((s * .046, 1.50, .012), (s * .012, 1.385, -.040), .014, .011, HEA, CHE) for s in S], k=.02, res=.010, tris=420)]
def manos(pal=0, typ=PIEL, g=1.0):
    p = []; un = Hecha(pal, UNA, HL, [])
    for s in (-1, 1):
        a = EL + WR; h = ARM[s][2]; R = np.stack([np.array([-s * Q, -Q, 0]), np.array([s * Q, -Q, 0]), np.array([0, 0, -1.])], 1)          # columns: inwards, along, forwards
        A = lambda u, v, f: armp(s, a + u, v, f)
        p += [('box', A(.050, .003, 0), np.array([.0165 * g, .046, .042 * g]), .016, R, h, None), cap(A(.018, .008, .020), A(.066, .013, .032), .019 * g, .014 * g, h), cap(A(.020, .010, -.022), A(.070, .010, -.030), .016 * g, .011 * g, h)]
        for i, (u, f, l) in enumerate(DEDOS):
            r0 = (.0118, .0122, .0117, .0102)[i] * g; f *= (1 + g) / 2; j = [u - .004, u + l * .46, u + l * .75, u + l]; e = [f, f * 1.04, f * 1.05, f * 1.05]
            p += [cap(A(j[0], .003, e[0]), A(j[1], .003, e[1]), r0 * 1.04, r0 * .96, h), cap(A(j[1], .003, e[1]), A(j[2], .004, e[2]), r0 * .97, r0 * .90, h), cap(A(j[2], .004, e[2]), A(j[3] - r0 * .7, .005, e[3]), r0 * .92, r0 * .80, h),
                  ell(A(j[0], -.0035 * g, e[0]), (r0 * 1.12,) * 3, h), ell(A(j[1], -.0010, e[1]), (r0 * 1.06,) * 3, h)]
            if typ == PIEL: un.pon(*globo(A(j[3] - r0 * .95, .004 - r0 * .60, e[3]), (r0 * .66, r0 * .95, r0 * .34), -1.5, 1.5, -1.5, 1.5, 6, 7, np.stack([np.array([0, 0, -1.]), np.array([s * Q, -Q, 0]), np.array([-s * Q, -Q, 0])], 1)), bone=h, ex=i + 1)
        p += [cap(A(.026, .008, .030), A(.060, .019, .056), .0165 * g, .0135 * g, h), cap(A(.060, .019, .056), A(.090, .029, .078), .0133 * g, .0112 * g, h), cap(A(-.03, 0, 0), A(.022, .002, 0), .029 * g, .030 * g, ARM[s][1], h)]
        if typ == PIEL:
            d = np.array(A(.090, .029, .078)) - A(.060, .019, .056); d /= np.linalg.norm(d); o = np.array([s * Q, Q, 0]) * .75 + np.array([0, 0, -.66]); o -= d * (o @ d); o /= np.linalg.norm(o); c = np.cross(d, o); un.pon(*globo(np.array(A(.091, .029, .0785)) + o * .0075, (.0078, .0100, .0040), -1.5, 1.5, -1.5, 1.5, 6, 7, np.stack([c, d, -o], 1)), bone=h, ex=5)
    q = G(pal, typ, p, k=.0065, res=.0050, tris=5200); q.extra = dedo
    return [q] + ([un] if typ == PIEL else [])
def torso(pal, typ=TELA, w=1.0, belly=0.0, bust=0.0, low=.90, k=.045, tris=1500, z=1.0, flare=0.0, arms=None, arm_r=1.0):
    p = [box((0, 1.265, .004), (.146 * w, .115, .096 * z), .085, CHE)] + [cap((s * .034, 1.424, .020), (s * .150, 1.390, .006), .036, .042, CHE) for s in (-1, 1)] + [ell((s * .070 * w, 1.282, -.060 * z), (.070 * w, .055, .046), CHE) for s in (-1, 1)] + [ell((s * .070, .945, .050), (.078, .075, .066), PEL) for s in (-1, 1)] + [ell((0, 1.10, -.006 - belly * .5), (.142 * w + belly * .4, .13, .100 * z + belly), CHE), ell((0, .985, 0), (.150 * w + flare, .095, .108 * z + flare), PEL)]
    if low < .9: p.append(cap((0, .96, 0), (0, low, 0), .135 * w + flare, .150 * w + flare * 1.6, PEL))
    if bust: p += [ell((s * .062, 1.265, -.085), (.062, .060, .050 * bust), CHE) for s in (-1, 1)]
    if arms:
        for s in (-1, 1):
            u, f, h = ARM[s]; e = {'corta': .15, 'media': EL, 'larga': EL + WR - .02}[arms]
            ho = .010 if arms in ('corta', 'media') else 0; p += [cap(armp(s, .016), armp(s, min(e + ho * 4, EL + ho * 4)), .057 * arm_r, .049 * arm_r + ho, u), ell(armp(s, .060, -.006), (.058 * arm_r, .070, .056 * arm_r), u, rz(s * np.pi / 4))]
            if e > EL: p += [cap(armp(s, EL), armp(s, e), .052 * arm_r, .041 * arm_r, f), ell(armp(s, EL + .065, .002, -.004), (.050 * arm_r, .062, .050 * arm_r), f, rz(s * np.pi / 4))]
    g = G(pal, typ, p, k=k, res=.0115, tris=int(tris * 1.5))
    if arms in ('corta', 'media'): g.clip = lambda p, e=e: np.where(np.abs(p[:, 0]) > .22, ((np.abs(p[:, 0]) - SH) + (1.385 - p[:, 1])) * Q - e, -1.)      # the hem
    return g
def brazos(pal, typ=PIEL, r=1.0): return [G(pal, typ, [cap(armp(s, .02), armp(s, EL), .053 * r, .044 * r, ARM[s][0]) for s in (-1, 1)] + [cap(armp(s, EL), armp(s, EL + WR), .045 * r, .033 * r, ARM[s][1]) for s in (-1, 1)] + [ell(armp(s, EL + .065, .002, -.004), (.043 * r, .062, .044 * r), ARM[s][1], rz(s * np.pi / 4)) for s in (-1, 1)], k=.02, res=.0105, tris=1500)]
def piernas(pal, typ=TELA, r=1.0, to=.10, bell=0.0, tris=1500):
    p = [ell((0, .955, .004), (.148, .085, .108), PEL)]
    for s in (-1, 1):
        t, sh, _ = LEG[s]; p += [cap((s * .092, .90, 0), (s * .098, .49, -.004), .086 * r, .062 * r, t), ell((s * .085, .90, .040), (.078, .075, .070), t), cap((s * .098, .49, -.004), (s * .098, to, .010), .061 * r, .050 * r + bell, sh), ell((s * .098, .38, .022), (.050 * r, .10, .050 * r), sh)]
    return G(pal, typ, p, k=.035, res=.0120, tris=int(tris * 1.4))
def botas(pal, typ=CUERO, top=.24, r=1.0, tac=0.0, punta=0.0, tris=1300):
    p = []
    for s in (-1, 1):
        x = s * .100; f = LEG[s][2]
        p += [box((x, .052, -.045), (.050 * r, .046, .118), .040, f), ell((x, .062, -.115), (.055 * r, .050, .066 + punta), f), cap((x, .10, .012), (x, top, .012), .060 * r, .067 * r, f, LEG[s][1]), box((x, .018, .055), (.044 * r, .018 + tac, .036), .010, f)]
    return G(pal, typ, p, k=.030, res=.012, tris=tris)
def suelas(pal): return G(pal, CUERO, [box((s * .100, .010, -.040), (.057, .013, .140), .010, LEG[s][2]) for s in (-1, 1)], res=.010, tris=360)
def cinto(pal, y=.995, w=1.0, z=1.0, pal2=None):
    r = [G(pal, CUERO, [tor((0, y, .002), .1065 * z, .0165, 1.36 * w, PEL)], res=.010, tris=620)]
    if pal2 is not None: r.append(G(pal2, METAL, [box((0, y, -.120 * z), (.030, .024, .011), .007, PEL)], res=.0065, tris=160))
    return r
def mechones(n=9, a=.0050, cy=1.72, fr=11):
    """Locks: grooves that go down from the crown."""
    def f(p):
        g = np.arctan2(p[:, 0], -(p[:, 2] - .03)); l = np.hypot(p[:, 0], p[:, 2] - .03); h = np.abs(np.sin(g * n * .5 + .9 * np.sin(p[:, 1] * fr + g * 2) + .5 * np.sin(p[:, 1] * fr * 2.3))); return a * (1 - h) ** 2 * np.clip(l / .07, 0, 1) - a * .3
    return f
def curva(q, ra, bone=HEA): return [cap(q[i], q[i + 1], ra[i], ra[i + 1], bone) for i in range(len(q) - 1)]
def pelo(pal, st, y=1.60):
    cr = [ell((0, y + .050, .022), (.137, .129, .141), HEA)]; cara = [box((0, y - .030, -.115), (.105, .112, .075), .04, HEA)]; tr = 3000; n = 11
    fleco = lambda dx, h, m=8: sum([curva([(x, y + .086 + .10 * (.09 - abs(x)), -.104 + 2.6 * x * x), (x * .97 + dx * .4 * (1 - (x / .098) ** 2), y + .128 + h + .010 * np.sin(i * 2.1), -.092 + 2.0 * x * x), (x * .85 + dx * (1 - (x / .098) ** 2), y + .150 + h * .8 - 2.2 * x * x, -.030 + .006 * np.sin(i * 1.7))], (.013, .023, .016)) for i, x in enumerate(np.linspace(-.088, .088, m))], [])
    if st == 'corto': pr = cr + fleco(.040, .012)
    elif st == 'cresta': pr = sum([curva([(0, y + .105 + .035 * np.cos(i * .75 - .6), -.085 + i * .034), (0, y + .185 + .040 * np.cos(i * .75 - .6), -.100 + i * .040), (.004 * (-1) ** i, y + .235 + .045 * np.cos(i * .75 - .6), -.108 + i * .047)], (.024, .021, .006)) for i in range(8)], []); cara = []; n = 0
    elif st == 'moño': pr = cr + [ell((0, y + .185, .060), (.056, .050, .056), HEA)] + [cap((.046 * np.cos(a), y + .178 + .012 * np.sin(2 * a), .060 + .046 * np.sin(a)), (.046 * np.cos(a + 1.0), y + .196, .060 + .046 * np.sin(a + 1.0)), .017, .015, HEA) for a in np.arange(0, 6.2, 1.05)] + [ell((0, y + .11, -.080), (.105, .034, .050), HEA)]; n = 15
    elif st == 'coleta': pr = cr + fleco(-.050, .002, 7) + curva([(0, y + .08, .15), (0, y + .035, .205), (0, y - .045, .218), (.008, y - .13, .196), (.016, y - .20, .176)], (.034, .043, .040, .029, .008))
    elif st == 'melena': pr = cr + sum([curva([(s * .112, y + .07, zz), (s * (.134 - .1 * abs(zz)), y - .03, zz + .004), (s * (.126 - .1 * abs(zz)), y - .115 - .015 * np.sin(zz * 60), zz + .010)], (.030, .031, .013)) for s in (-1, 1) for zz in (-.030, .012, .054)], []) + sum([curva([(x, y + .03, .125 - x * x * 2), (x * 1.05, y - .06, .130 - x * x * 2), (x, y - .145 + .01 * np.sin(x * 90), .112 - x * x * 2)], (.034, .034, .012)) for x in (-.085, -.045, 0, .045, .085)], []) + fleco(-.055, -.004, 7); tr = 3600
    elif st == 'afro': pr = [ell((0, y + .075, .035), (.186, .166, .171), HEA)]; tr = 3400; n = 0
    elif st == 'calvo': pr = [ell((s * .116, y - .004, .045), (.024, .046, .070), HEA) for s in (-1, 1)] + [ell((0, y - .015, .110), (.105, .046, .042), HEA)]; cara = []
    g = G(pal, PELO, pr, k=.016 if n else .02, res=.0072, tris=tr, cut=cara, ck=.018, rough=mechones(n) if n else None)
    if st == 'afro': g.rough = lambda p: .0075 * np.sin(p[:, 0] * 95 + 2 * np.sin(p[:, 1] * 40)) * np.sin(p[:, 1] * 88 + 2 * np.sin(p[:, 2] * 43)) * np.sin(p[:, 2] * 92 + 2 * np.sin(p[:, 0] * 37))
    return g
def bajo(e, y=1.700):      # the same hair flattened, to wear a hat over it
    g = pelo(5, e); g.clip = lambda p: p[:, 1] - y; return g
def bigote(pal, big=1.0):
    g = G(pal, PELO, sum([curva([(s * .005, 1.5595, -.1360), (s * .030 * big, 1.5585, -.1300), (s * .056 * big, 1.5480, -.1130), (s * .074 * big, 1.5600, -.0980)], (.0105 * big, .0115 * big, .0085, .003)) for s in (-1, 1)], []), k=.006, res=.0045, tris=700, rough=lambda p: .0016 * np.sin(p[:, 0] * 520 + p[:, 1] * 300)); return g
def barba(pal, l=1.0):
    g = G(pal, PELO, [ell((0, 1.478 - .028 * l, -.072), (.074, .056 + .05 * l, .054), HEA), ell((0, 1.500, -.092), (.046, .030, .040), HEA)] + [cap((s * .110, 1.600, -.004), (s * .088, 1.525, -.036), .016, .032, HEA) for s in (-1, 1)] + [cap((s * .040, 1.552, -.118), (s * .066, 1.505, -.090), .010, .022, HEA) for s in (-1, 1)], k=.035, res=.0068, tris=2000, cut=[ell((0, 1.531, -.128), (.040, .0200, .040), HEA)], ck=.010, rough=lambda p: .0030 * np.abs(np.sin(np.arctan2(p[:, 0], -p[:, 2] - .01) * 17 + 1.3 * np.sin(p[:, 1] * 70))))
    g.extra = lambda v: quijada(v) * 255; return g
def sombrero(pal, r=.235, h=.115, copa=.115, alza=.05, cinta=None, y=1.695):
    al = lambda p: p[:, 1] - y - alza * np.clip(np.abs(p[:, 0]) / r, 0, 1) ** 2.2 + .012 * np.clip(-p[:, 2] / r, 0, 1)
    ala = G(pal, CUERO, [('ell', np.array([0, y, .01]), np.array([r, 9., r * 1.12]), None, None, HEA, None)], res=.012, tris=1000, clip=lambda p: np.abs(al(p)) - .008)
    ala.bounds = lambda: (np.array([-r - .03, y - .05, -r * 1.2 - .03]), np.array([r + .03, y + alza + .04, r * 1.2 + .05]))
    c = G(pal, CUERO, [cap((0, y, .012), (0, y + h * .75, .012), copa + .012, copa - .008, HEA)], res=.012, tris=700, cut=[ell((0, y + h + copa * .85, .012), (.032, .050, .12), HEA)], ck=.05, clip=lambda p: np.maximum(p[:, 1] - y - h, y - .01 - p[:, 1]))
    return [ala, c] + ([G(cinta, TELA, [tor((0, y + .018, .012), copa + .009, .011, 1.0, HEA)], res=.009, tris=420)] if cinta is not None else [])
def gorra(pal, atras=False):
    s = 1 if atras else -1
    return [G(pal, TELA, [ell((0, 1.665, .012), (.142, .118, .148), HEA)], res=.0105, tris=700, clip=lambda p: 1.672 - p[:, 1]), G(pal, TELA, [box((0, 1.678, s * .170 + .01), (.088, .008, .075), .007, HEA)], res=.0085, tris=300)]
def gafas(pal, sol=True):
    r = [G(pal, BRILLO, [box((s * .051, 1.614, -.138), (.040, .027, .009), .009, HEA) for s in (-1, 1)] + [cap((-.02, 1.620, -.142), (.02, 1.620, -.142), .005, .005, HEA)] + [cap((s * .090, 1.620, -.132), (s * .128, 1.618, .0), .0055, .0055, HEA) for s in (-1, 1)], k=.004, res=.0055, tris=560)]
    return r
def panuelo(pal): return G(pal, TELA, [tor((0, 1.425, -.004), .072, .024, 1.12, CHE), ell((0, 1.375, -.095), (.062, .052, .022), CHE)], k=.03, res=.010, tris=520)

C = {}
def pers(n):
    def d(f): C[n] = f; return f
    return d
def cuerpo(w=1.0, belly=0.0, bust=0.0, arm=1.06, leg=1.04, jaw=1.0, nariz=1.0, hw=1.0, z=1.0, mano=1.12):
    # the stuntman without anything on the head. palette: 0 skin 1 suit 2 pads 3 white 4 black 5 hair 6 glass 7 eyes, and for everybody 8 gold 9 steel 10 orange 11 green
    return cabeza(jaw=jaw, nariz=nariz, w=hw) + manos(4, CUERO, mano) + [torso(1, arms='larga', arm_r=arm, w=w, belly=belly, bust=bust, z=z), piernas(1, r=leg), botas(4, top=.27, r=leg / 1.04), suelas(2),
        G(2, BRILLO, [ell((s * .099, .492, -.052), (.056 * leg / 1.04, .066, .034 + .055 * (leg - 1.0)), LEG[s][0]) for s in (-1, 1)] + [ell(armp(s, EL + .005, -.026), (.050 * arm / 1.06, .056, .048 + .03 * (arm - 1.06)), ARM[s][1]) for s in (-1, 1)], k=.001, res=.0105, tris=620)] + cinto(4, w=w, z=z + belly * 3, pal2=8) + [G(4, TELA, [cap((0, 1.375, .014), (0, 1.440, .008), .088, .062, CHE)], res=.0085, tris=700, clip=lambda p: p[:, 1] - 1.440 - .12 * p[:, 2])]
@pers('cuerpo1')
def _(): return cuerpo()
@pers('cuerpo2')
def _(): return cuerpo(w=1.20, belly=.030, arm=1.28, leg=1.15, jaw=1.20, nariz=1.2, hw=1.03, z=1.10, mano=1.22)
@pers('cuerpo3')
def _(): return cuerpo(w=.88, bust=.60, arm=.92, leg=.96, jaw=.88, nariz=.8, mano=1.0)

# ------------------------------------------------------------------------------ the wardrobe ----
def suelto(n):      # something to wear, shaded together with the standard body
    def d(f): C[n] = f; SUELTO.add(n); return f
    return d
SUELTO = set(); Y = 1.60
for _n, _e in (('corto', 'corto'), ('cresta', 'cresta'), ('mono', 'moño'), ('coleta', 'coleta'), ('melena', 'melena'), ('afro', 'afro'), ('calvo', 'calvo')):
    suelto('p_' + _n)(lambda e=_e: [pelo(5, e)])
for _n in ('corto', 'coleta', 'melena'):
    def _b(e=_n): return [bajo(e)]
    suelto('b_' + _n)(_b)
def cascara(pal, typ=BRILLO, cara=(.108, .078, .125), yc=-.035, g=.013, corte=1.475): return G(pal, typ, [ell((0, Y + .040, .018), (.176, .170, .182), HEA), ell((0, Y - .055, .030), (.158, .105, .150), HEA)], k=.05, res=.0115, tris=1500, shell=g, cut=[box((0, Y + yc, -.170), cara, .045, HEA)], ck=.016, clip=lambda p: corte - p[:, 1])
@suelto('s_casco')
def _(): return [cascara(2), G(4, CUERO, [tor((0, 1.668, .018), .1795, .0135, .985, HEA)], res=.0095, tris=520),
        G(4, CUERO, [box((s * .055, 1.688, -.176), (.050, .036, .020), .017, HEA, ry(-s * .32)) for s in (-1, 1)], k=.012, res=.008, tris=420), G(6, CRISTAL, [ell((s * .057, 1.688, -.194), (.036, .025, .014), HEA, ry(-s * .32)) for s in (-1, 1)], k=.001, res=.006, tris=260)]
@suelto('s_integral')
def _():
    m = G(2, BRILLO, [box((0, Y - .085, -.128), (.080, .036, .058), .032, HEA), ell((0, Y - .075, -.02), (.135, .062, .150), HEA)], k=.03, res=.0105, tris=700, cut=[ell((0, Y - .03, -.02), (.118, .075, .128), HEA)], ck=.01)
    return [cascara(2, corte=1.47), m, G(3, BRILLO, [box((0, Y + .150, -.165), (.105, .009, .085), .008, HEA, rx(-.22))], res=.0085, tris=320), G(4, CUERO, [box((s * .030, Y - .085, -.188), (.009, .020, .008), .004, HEA) for s in (-1, 1)], k=.001, res=.005, tris=200),
            G(3, BRILLO, [tor((0, Y + .055, .018), .1775, .0085, .985, HEA)], res=.0085, tris=420, clip=lambda p: -.02 - p[:, 2]), G(6, CRISTAL, [ell((0, Y + .012, -.062), (.122, .060, .128), HEA)], k=.001, res=.009, tris=420, clip=lambda p: p[:, 2] + .125)]
@suelto('s_vaquero')
def _(): return sombrero(4, cinta=2)
@suelto('s_pirata')
def _(): return sombrero(4, r=.225, h=.085, alza=.11, cinta=8) + [G(3, BRILLO, [ell((0, 1.765, -.118), (.026, .024, .012), HEA), box((0, 1.742, -.121), (.014, .010, .008), .005, HEA)], k=.006, res=.005, tris=260, cut=[ell((s * .010, 1.766, -.131), (.007, .007, .007), HEA) for s in (-1, 1)], ck=.002)]
@suelto('s_gorra')
def _(): return gorra(2) + [G(3, BRILLO, [ell((0, 1.788, .012), (.014, .009, .014), HEA)], res=.005, tris=100)]
@suelto('s_chistera')
def _():
    y = 1.700; ala = G(4, TELA, [box((0, y, .012), (.195, .010, .205), .009, HEA)], res=.0105, tris=700, clip=lambda p: np.sqrt(p[:, 0] ** 2 + ((p[:, 2] - .012) / 1.06) ** 2) - .192)
    return [ala, G(4, TELA, [cap((0, y, .012), (0, y + .20, .012), .122, .134, HEA)], res=.012, tris=800, clip=lambda p: np.maximum(p[:, 1] - y - .215, y - p[:, 1])), G(2, TELA, [tor((0, y + .030, .012), .124, .012, 1.0, HEA), tor((0, y + .046, .012), .125, .012, 1.0, HEA)], k=.02, res=.009, tris=460)]
@suelto('s_vikingo')
def _():
    y = 1.655; r = [G(9, METAL, [ell((0, y, .012), (.158, .150, .164), HEA)], res=.0115, tris=800, clip=lambda p: y + .005 - p[:, 1]), G(8, METAL, [tor((0, y + .010, .012), .156, .014, .975, HEA), cap((0, y + .02, -.145), (0, y + .135, -.04), .014, .012, HEA), cap((0, y + .135, -.04), (0, y + .08, .13), .012, .012, HEA), box((0, y - .030, -.156), (.012, .035, .009), .006, HEA)], k=.012, res=.0085, tris=620)]
    cu = []
    for s in (-1, 1):
        q = [(s * .145, y + .055, .01), (s * .225, y + .085, 0), (s * .265, y + .155, -.005), (s * .258, y + .245, -.02)]; ra = (.040, .034, .024, .006); cu += [cap(q[i], q[i + 1], ra[i], ra[i + 1], HEA) for i in range(3)]
    return r + [G(3, BRILLO, cu, k=.02, res=.0085, tris=760)]
@suelto('s_corona')
def _():
    y = 1.725; pr = []
    for i in range(8): a = i * np.pi / 4; c, n = np.sin(a), np.cos(a); pr += [cap((c * .122, y + .020, .012 + n * .122), (c * .138, y + .085, .012 + n * .138), .022, .006, HEA), ell((c * .139, y + .092, .012 + n * .139), (.012, .012, .012), HEA)]
    aro = G(8, METAL, [tor((0, y, .012), .124, .012, 1.0, HEA), tor((0, y + .022, .012), .124, .012, 1.0, HEA)] + pr, k=.012, res=.0080, tris=1500)
    return [aro, G(2, BRILLO, [ell((np.sin(a) * .137, y + .012, .012 + np.cos(a) * .137), (.013, .013, .013), HEA) for a in np.arange(0, 6.2, np.pi / 2) + np.pi / 4] + [ell((0, y + .012, -.126), (.016, .016, .012), HEA)], k=.0005, res=.0055, tris=420), G(2, TELA, [ell((0, y + .030, .012), (.112, .060, .112), HEA)], res=.0105, tris=420)]
@suelto('s_fiesta')
def _():
    y = 1.720; R = rz(-.18); q = lambda h: np.array([.02, y, .0]) + R @ np.array([0, h, 0])
    return [G(2, CUERO, [cap(q(-.01), q(.21), .092, .012, HEA)], res=.0095, tris=700, clip=lambda p: -((p - q(0)) @ (R @ np.array([0, 1., 0])))), G(3, TELA, [ell(q(.225) + np.array([.014 * np.cos(a) , .014 * np.sin(a * 1.7), .014 * np.sin(a)]), (.020, .020, .020), HEA) for a in np.arange(0, 6.2, .9)], k=.008, res=.0065, tris=420),
            G(8, BRILLO, [ell(q(.05 + .05 * (i % 3)) + (R @ np.array([np.sin(i * 1.9), 0, np.cos(i * 1.9)])) * (.080 - .021 * (i % 3)), (.012, .012, .012), HEA) for i in range(10)], k=.0005, res=.0055, tris=520)]
@suelto('s_sandia')
def _(): return [G(11, SANDIA, [ell((0, Y + .030, .020), (.186, .178, .192), HEA)], res=.0115, tris=1500, shell=.018, cut=[box((0, Y - .035, -.170), (.100, .072, .125), .050, HEA)], ck=.012, clip=lambda p: 1.470 - p[:, 1]), G(5, CUERO, [cap((0, Y + .20, .02), (.02, Y + .245, .03), .012, .009, HEA)], res=.006, tris=120)]
@suelto('s_pollo')
def _(): return [G(3, TELA, [ell((0, Y + .060, .015), (.180, .185, .182), HEA), ell((0, Y - .09, .030), (.165, .10, .155), HEA)], k=.06, res=.0115, tris=1500, shell=.016, cut=[box((0, Y - .045, -.170), (.095, .062, .125), .045, HEA)], ck=.014, clip=lambda p: 1.455 - p[:, 1]),
            G(2, TELA, [ell((0, Y + .250 - .02 * i * i + .02 * i, -.075 + .065 * i), (.020, .052, .040), HEA) for i in range(3)], k=.015, res=.0085, tris=420), G(10, BRILLO, [cap((0, Y + .070, -.155), (0, Y + .058, -.245), .042, .010, HEA)], res=.0075, tris=300),
            G(3, BRILLO, [ell((s * .072, Y + .120, -.138), (.036, .038, .022), HEA) for s in (-1, 1)], k=.0005, res=.0065, tris=320), G(4, BRILLO, [ell((s * .070, Y + .118, -.157), (.015, .016, .010), HEA) for s in (-1, 1)], k=.0005, res=.0045, tris=220)]
@suelto('f_sol')
def _(): return gafas(4)
@suelto('f_redondas')
def _():
    a = []
    for s in (-1, 1): n = 16; q = [(s * .051 + .031 * np.cos(i * 2 * np.pi / n), 1.612 + .031 * np.sin(i * 2 * np.pi / n), -.139 + abs(s * .051 + .031 * np.cos(i * 2 * np.pi / n)) * .16) for i in range(n + 1)]; a += [cap(q[i], q[i + 1], .0045, .0045, HEA) for i in range(n)]
    return [G(8, METAL, a + [cap((-.021, 1.618, -.140), (.021, 1.618, -.140), .004, .004, HEA)] + [cap((s * .082, 1.618, -.126), (s * .130, 1.616, .0), .0045, .0045, HEA) for s in (-1, 1)], k=.003, res=.0042, tris=1300)]
@suelto('f_bigote')
def _(): return [bigote(5, 1.25)]
@suelto('f_barba')
def _(): return [barba(5, 1.1), bigote(5, .9)]
@suelto('f_antifaz')
def _(): return [G(4, CUERO, [ell((0, 1.612, -.030), (.136, .043, .118), HEA)] + [cap((s * .09, 1.622, -.085), (s * .150, 1.655, -.045), .024, .006, HEA) for s in (-1, 1)], k=.03, res=.0068, tris=1100, cut=[ell((s * .050, 1.612, -.140), (.031, .025, .060), HEA) for s in (-1, 1)] + [ell((0, 1.580, -.150), (.020, .026, .05), HEA)], ck=.006)]
@suelto('f_parche')
def _(): return [G(4, CUERO, [ell((-.050, 1.612, -.128), (.036, .034, .014), HEA, rx(.05)), tor((0, 1.640, .012), .143, .005, .945, HEA)], k=.008, res=.0062, tris=620)]
@suelto('f_payaso')
def _(): return [G(2, BRILLO, [ell((0, 1.588, -.165), (.036, .036, .036), HEA)], res=.0065, tris=320)]
@suelto('f_panuelo')
def _(): return [G(2, TELA, [ell((0, 1.545, -.055), (.110, .072, .108), HEA), ell((0, 1.470, -.075), (.062, .062, .048), HEA)], k=.03, res=.0095, tris=700, clip=lambda p: p[:, 1] - 1.585)]
@suelto('e_capa')
def _():      # hangs from the shoulders; the shader makes it fly
    z = lambda y, x: .118 + .150 * np.clip((1.36 - y) / .95, 0, 1) ** 1.3 - .35 * x * x * np.clip((y - .9) / .5, 0, 1) + .014 * np.sin(x * 34) * np.clip((1.30 - y) / .7, 0, 1); an = lambda y: .150 + .165 * np.clip((1.42 - y) / .95, 0, 1)
    g = G(2, CAPA, [box((0, .92, .18), (.34, .52, .20), .01, CHE)], res=.0125, tris=1500, clip=lambda p: np.max([np.abs(p[:, 2] - z(p[:, 1], p[:, 0])) - .009, np.abs(p[:, 0]) - an(p[:, 1]), p[:, 1] - 1.415 + np.abs(p[:, 0]) * .12, .44 + .03 * np.cos(p[:, 0] * 30) - p[:, 1]], axis=0))
    def pesos(p, W): k = np.clip((p[:, 1] - .95) / .35, 0, 1); W[:, CHE] = k; W[:, PEL] = 1 - k
    g.pesos = pesos
    return [g, G(2, TELA, [tor((0, 1.405, .004), .098, .026, 1.18, CHE)], res=.0105, tris=420), G(8, METAL, [ell((0, 1.392, -.112), (.024, .024, .010), CHE)], res=.0055, tris=160)]
def correas(pal): return G(pal, CUERO, [cap((s * .095, 1.405, .06), (s * .105, 1.395, -.075), .016, .016, CHE) for s in (-1, 1)] + [cap((s * .105, 1.395, -.075), (s * .112, 1.21, -.112), .016, .015, CHE) for s in (-1, 1)] + [cap((s * .112, 1.21, -.112), (s * .155, 1.09, .02), .015, .015, CHE) for s in (-1, 1)], k=.01, res=.0095, tris=620)
@suelto('e_cohete')
def _(): return [correas(4), G(2, BRILLO, [cap((s * .082, 1.08, .180), (s * .082, 1.34, .180), .066, .066, CHE) for s in (-1, 1)] + [cap((s * .082, 1.36, .180), (s * .082, 1.465, .180), .060, .008, CHE) for s in (-1, 1)], k=.012, res=.0115, tris=1100), G(9, METAL, [cap((s * .082, 1.02, .180), (s * .082, .945, .180), .030, .056, CHE) for s in (-1, 1)] + [box((0, 1.22, .165), (.060, .060, .030), .010, CHE)], k=.004, res=.0095, tris=620, cut=[cap((s * .082, .90, .180), (s * .082, .985, .180), .050, .024, CHE) for s in (-1, 1)], ck=.004),
        G(3, BRILLO, [tor((s * .082, 1.30, .180), .0655, .009, 1.0, CHE) for s in (-1, 1)] + [tor((s * .082, 1.10, .180), .0655, .009, 1.0, CHE) for s in (-1, 1)], k=.001, res=.0075, tris=620)]
@suelto('e_alas')
def _():
    p = []
    for s in (-1, 1):
        h = [(s * .05, 1.27, .125), (s * .22, 1.44, .19), (s * .43, 1.50, .24)]; p += [cap(h[0], h[1], .028, .030, CHE), cap(h[1], h[2], .030, .018, CHE)]
        for i in range(7): t = i / 6.; b = np.array(h[1]) * (1 - t) + np.array(h[2]) * t if i > 1 else np.array(h[0]) * (1 - i * .6) + np.array(h[1]) * i * .6; l = .16 + .20 * np.sin(1.0 + t * 1.6); d = np.array([s * (.10 + .62 * t), -1 + .45 * t, .10]); d /= np.linalg.norm(d); p.append(cap(b, b + d * l, .030, .014, CHE))
    return [G(3, ALA, p, k=.016, res=.0105, tris=2200)]
@suelto('e_mochila')
def _(): return [correas(4), G(2, TELA, [box((0, 1.20, .185), (.125, .165, .078), .050, CHE), box((0, 1.13, .265), (.092, .070, .035), .025, CHE)], k=.012, res=.0125, tris=800), G(4, TELA, [cap((-.15, 1.415, .185), (.15, 1.415, .185), .046, .046, CHE)], res=.0105, tris=360), G(3, CUERO, [tor((s * .085, 1.415, .185), .001, .050, 1.0, CHE) for s in (-1, 1)] + [box((s * .055, 1.265, .262), (.010, .050, .008), .004, CHE) for s in (-1, 1)], k=.001, res=.0085, tris=320)]
@suelto('e_extintor')
def _(): return [correas(4), G(2, BRILLO, [cap((0, 1.03, .190), (0, 1.33, .190), .076, .076, CHE)], res=.0115, tris=700), G(3, BRILLO, [box((0, 1.19, .262), (.040, .052, .010), .006, CHE)], res=.0075, tris=160), G(4, METAL, [cap((0, 1.40, .190), (0, 1.445, .190), .026, .022, CHE), box((0, 1.463, .175), (.012, .009, .055), .006, CHE), box((0, 1.440, .165), (.010, .007, .045), .005, CHE), cap((.01, 1.42, .20), (.085, 1.36, .215), .012, .012, CHE), cap((.085, 1.36, .215), (.098, 1.13, .205), .012, .012, CHE), cap((.098, 1.13, .205), (.10, 1.06, .20), .014, .028, CHE)], k=.006, res=.0075, tris=620)]
def civil(top, hair, legs=None, extra=(), arms='larga', bust=0, belly=0, w=1.0, shoes=None, hands=None, head=None): return (head or cabeza()) + (hands or manos()) + [torso(top, arms=arms, bust=bust, belly=belly, w=w), legs or piernas(2), shoes or botas(3, top=.13), *([hair] if hair else [])] + (brazos(0) if arms != 'larga' else []) + list(extra)
@pers('vaquero')
def _(): return civil(1, bajo('corto'), piernas(2, bell=.012), sombrero(4, cinta=6) + [bigote(5), panuelo(6), G(4, CUERO, [box((s * .092, 1.235, -.002), (.080, .150, .118), .055, CHE) for s in (-1, 1)], k=.012, res=.0125, tris=900, cut=[box((0, 1.2, -.13), (.045, .3, .1), .02, CHE)])] + cinto(3, pal2=7), shoes=botas(3, top=.30, tac=.012, punta=.02))
@pers('bandido')
def _(): return civil(1, bajo('corto'), piernas(2), sombrero(4, r=.215, h=.10, cinta=6) + [G(6, TELA, [ell((0, 1.545, -.055), (.110, .072, .108), HEA), ell((0, 1.470, -.075), (.062, .062, .048), HEA)], k=.03, res=.0095, tris=700, clip=lambda p: p[:, 1] - 1.585), G(4, CUERO, [cap((-.12, 1.35, -.09), (.13, 1.02, -.105), .017, .017, CHE), cap((-.12, 1.37, .09), (.13, 1.02, .10), .017, .017, CHE)], k=.01, res=.0105, tris=520)] + cinto(3, pal2=7), shoes=botas(3, top=.30, tac=.012), belly=.02, w=1.06)
@pers('vaquera')
def _(): return civil(1, bajo('coleta'), piernas(2, r=.97), sombrero(4, r=.225, cinta=6) + [panuelo(6)] + cinto(3, pal2=7), bust=1.0, w=.90, shoes=botas(3, top=.34, tac=.012, punta=.015), head=cabeza(jaw=.88, nariz=.8))
@pers('tabernero')
def _(): return civil(1, pelo(5, 'calvo'), piernas(2, r=1.08), [bigote(5, 1.3), G(3, TELA, [box((0, .99, -.112), (.115, .235, .050), .030, PEL)], res=.0125, tris=520), G(6, TELA, [box((s * .026, 1.418, -.090), (.026, .017, .012), .009, CHE) for s in (-1, 1)], k=.012, res=.007, tris=200)], belly=.055, w=1.12, head=cabeza(jaw=1.18, nariz=1.3, w=1.05))
@pers('urbano')
def _(): return civil(1, bajo('corto', 1.690), piernas(2, r=1.06), gorra(4) + [G(1, TELA, [tor((0, 1.415, .030), .085, .034, 1.15, CHE), ell((0, 1.40, .115), (.095, .075, .055), CHE)], k=.04, res=.0115, tris=640), G(1, TELA, [box((0, 1.055, -.105), (.092, .055, .040), .028, CHE)], res=.011, tris=260)], shoes=botas(3, top=.12, r=1.08))
@pers('oficinista')
def _(): return civil(1, pelo(5, 'moño'), piernas(2), gafas(4) + [G(3, TELA, [ell((0, 1.355, -.070), (.052, .085, .045), CHE)], res=.0095, tris=260), G(6, TELA, [cap((0, 1.395, -.112), (0, 1.20, -.128), .013, .021, CHE)], res=.0075, tris=220)], bust=.6, w=.94, head=cabeza(jaw=.9, nariz=.85))
@pers('punk')
def _(): return civil(1, pelo(5, 'cresta'), piernas(2, r=.94), gafas(6) + [G(4, METAL, [ell((s * (SH + .01 + .012 * abs(j)), 1.425 - .012 * abs(j), j * .036), (.012, .026, .012), CHE) for s in (-1, 1) for j in (-1, 0, 1)], k=.001, res=.0075, tris=420), G(1, CUERO, [box((s * .075, 1.36, -.085), (.045, .060, .022), .014, CHE, rz(s * .5)) for s in (-1, 1)], k=.006, res=.0095, tris=300)] + cinto(3, pal2=4), shoes=botas(3, top=.30, r=1.06))
@pers('afro')
def _(): return civil(1, pelo(5, 'afro'), piernas(2, bell=.05), gafas(6), bust=.8, w=.92, arms='corta', shoes=botas(3, top=.12, tac=.02), head=cabeza(jaw=.92, nariz=1.05))
@pers('caballero')
def _():      # 0 skin 1 mail 2 steel 3 tabard 4 leather 5 plume 6 gold
    y = 1.60
    yelmo = G(2, METAL, [ell((0, y + .030, .010), (.168, .182, .180), HEA), cap((0, y - .06, .005), (0, y - .115, .005), .140, .132, HEA)], k=.05, res=.0115, tris=1300, shell=.011, cut=[box((0, y + .012, -.17), (.100, .017, .10), .008, HEA)] + [box((s * .035, y - .060, -.17), (.007, .030, .06), .005, HEA) for s in (-1, 1)] + [box((s * .062, y - .060, -.17), (.007, .024, .06), .005, HEA) for s in (-1, 1)], ck=.006, clip=lambda p: 1.462 - p[:, 1])
    return cabeza() + manos(2, METAL, 1.15) + [torso(1, METAL, arms='larga', arm_r=1.05, w=1.05), piernas(1, METAL), botas(2, METAL, top=.32), yelmo, G(6, METAL, [tor((0, y + .045, .010), .172, .010, .97, HEA)], res=.0085, tris=460),
        G(5, PELO, [cap((0, 1.775, .06), (0, 1.86, .10), .016, .030, HEA), cap((0, 1.86, .10), (0, 1.80, .23), .034, .024, HEA), cap((0, 1.80, .23), (0, 1.66, .27), .024, .010, HEA)], k=.03, res=.0105, tris=500),
        G(3, TELA, [box((0, 1.10, 0), (.150, .270, .118), .05, CHE), cap((0, .92, 0), (0, .72, 0), .135, .155, PEL)], k=.06, res=.0145, tris=900, cut=[box((0, .72, 0), (.022, .16, .4), .01, PEL)]),
        G(2, METAL, [ell((s * (SH + .012), 1.402, 0), (.092, .072, .094), ARM[s][0]) for s in (-1, 1)] + [ell((s * .099, .492, -.045), (.062, .072, .042), LEG[s][0]) for s in (-1, 1)], k=.001, res=.0115, tris=760)] + cinto(4, y=1.0, w=1.05, z=1.08, pal2=6)
@pers('aldeana')
def _(): return cabeza(jaw=.88, nariz=.8) + manos() + [torso(1, arms='media', bust=1.0, w=.90), pelo(5, 'melena'), G(2, TELA, [cap((0, .99, 0), (0, .60, 0), .118, .215, PEL)], res=.0145, tris=900, clip=lambda p: .42 - p[:, 1]), piernas(0, PIEL, r=.86), botas(3, top=.16), G(6, TELA, [box((0, .84, -.165), (.085, .16, .022), .016, PEL, rx(.24))], res=.011, tris=280)] + brazos(0) + cinto(4)
@pers('aldeano')
def _(): return cabeza(nariz=1.25, jaw=1.05) + manos() + [torso(1, arms='larga', low=.72, flare=.012), piernas(2), botas(3, top=.22), barba(5, .4), G(6, TELA, [ell((0, 1.630, .030), (.165, .165, .172), HEA), cap((0, 1.44, .02), (0, 1.40, .01), .125, .165, CHE)], k=.06, res=.0125, tris=1100, shell=.012, cut=[ell((0, 1.605, -.150), (.105, .118, .105), HEA)], ck=.02)] + cinto(4)
@pers('astronauta')
def _():      # 0 skin 1 suit 2 trim 3 grey 4 dark 5 metal 6 glass
    y = 1.60
    return cabeza() + manos(1, TELA, 1.25) + [torso(1, arms='larga', arm_r=1.28, w=1.10, z=1.12), piernas(1, r=1.22), botas(3, top=.30, r=1.18), suelas(4), pelo(4, 'corto'),
        G(6, CRISTAL, [ell((0, y + .025, .010), (.215, .215, .215), HEA)], res=.014, tris=700, clip=lambda p: 1.475 - p[:, 1]), G(2, BRILLO, [tor((0, 1.468, .006), .168, .025, 1.06, CHE)], res=.0125, tris=560),
        G(1, BRILLO, [box((0, 1.20, .185), (.130, .175, .075), .035, CHE)], res=.0135, tris=420), G(3, METAL, [cap((s * .075, 1.05, .265), (s * .075, 1.33, .265), .036, .036, CHE) for s in (-1, 1)], k=.001, res=.0115, tris=420),
        G(3, BRILLO, [box((0, 1.215, -.128), (.075, .050, .025), .010, CHE)], res=.009, tris=220), G(2, BRILLO, [ell((x, 1.215 + yy, -.156), (.010, .010, .007), CHE) for x in (-.045, -.015, .015) for yy in (-.02, .018)], k=.0005, res=.005, tris=420),
        G(2, TELA, [cap(armp(s, .145), armp(s, .165), .078, .078, ARM[s][0]) for s in (-1, 1)] + [cap((s * .098, .69, 0), (s * .098, .67, 0), .098, .098, LEG[s][0]) for s in (-1, 1)], k=.001, res=.0125, tris=700)]
@pers('marciano')
def _():      # an extra in a rubber costume
    y = 1.60
    q = [G(0, CARA, [ell((0, y + .085, .010), (.190, .150, .165), HEA), ell((0, y - .040, -.015), (.095, .095, .095), HEA), ell((0, y - .012, -.115), (.014, .012, .016), HEA)], k=.07, res=.0075, tris=3000, cut=[ell((0, YB, -.080), (.031, .0165, .034), HEA), box((0, YB, -.110), (.031, ABRE, .030), .005, HEA)], ck=.007), G(4, BRILLO, [ell((s * .073, y + .058, -.118), (.058, .040, .034), HEA, rz(s * .45)) for s in (-1, 1)], k=.0001, res=.0075, tris=520), G(0, PIEL, [cap((0, 1.36, .012), (0, 1.52, .012), .046, .046, CHE, HEA)], res=.012, tris=200),
        G(0, PIEL, [cap((s * .07, y + .20, 0), (s * .11, y + .30, -.02), .011, .008, HEA) for s in (-1, 1)], k=.001, res=.007, tris=260), G(6, BRILLO, [ell((s * .113, y + .315, -.022), (.026, .026, .026), HEA) for s in (-1, 1)], k=.001, res=.008, tris=240)] + manos(0, PIEL, 1.05) + [torso(1, BRILLO, arms='larga', w=.92, belly=.035), piernas(1, BRILLO, r=.95), botas(3, BRILLO, top=.26, punta=.02), G(2, BRILLO, [box((0, 1.41, .02), (.150, .016, .110), .014, CHE)], res=.0105, tris=380)] + cinto(2, pal2=6)
    q[0].extra = lambda v: quijada(v) * 255; return q
@pers('pirata')
def _(): return civil(1, None, piernas(2, r=1.05, to=.30), [barba(5, 1.0), G(4, TELA, [ell((0, 1.655, .015), (.141, .120, .147), HEA), ell((.02, 1.665, .165), (.045, .032, .035), HEA), cap((.02, 1.655, .175), (.05, 1.53, .205), .020, .012, HEA)], k=.02, res=.0105, tris=900, clip=lambda p: np.where(p[:, 2] < .1, 1.662 + .25 * np.clip(-p[:, 2] - .02, 0, 1) - .25 * np.clip(p[:, 2], 0, .1) - p[:, 1], -1)), G(3, CUERO, [ell((-.050, 1.614, -.129), (.036, .034, .011), HEA), cap((-.080, 1.63, -.115), (-.137, 1.665, 0), .006, .006, HEA), cap((-.02, 1.633, -.128), (.10, 1.70, -.085), .006, .006, HEA)], k=.006, res=.0065, tris=420), G(6, METAL, [('tor', np.array([.142, 1.555, .012]), .017, .0045, 1.0, HEA, None)], res=.0035, tris=260)] + cinto(3, y=1.0, w=1.05, pal2=6) + [G(4, TELA, [tor((0, 1.03, 0), .122, .026, 1.34, PEL), cap((.12, 1.0, -.07), (.14, .80, -.08), .026, .034, PEL)], k=.02, res=.0115, tris=640)], shoes=botas(3, top=.33, r=1.06), w=1.05)
@pers('pirata2')
def _(): return civil(1, bajo('melena'), piernas(2), sombrero(3, r=.215, h=.085, alza=.10, cinta=6) + cinto(3, pal2=6) + [G(4, TELA, [box((s * .096, 1.12, .004), (.080, .285, .128), .050, CHE) for s in (-1, 1)], k=.012, res=.0135, tris=900, cut=[box((0, 1.1, -.14), (.050, .5, .1), .02, CHE)])], bust=.9, w=.92, shoes=botas(3, top=.36), head=cabeza(jaw=.9, nariz=.85))
@pers('directora')
def _(): return civil(1, bajo('melena', 1.712), piernas(2), [G(4, TELA, [ell((-.030, 1.735, .030), (.165, .048, .165), HEA, rz(.22)), cap((-.045, 1.77, .03), (-.05, 1.80, .03), .010, .007, HEA)], k=.02, res=.0105, tris=640), panuelo(6)] + gafas(3), bust=.8, w=.95, head=cabeza(jaw=.92))
@pers('tecnico')
def _(): return civil(1, bajo('corto', 1.690), piernas(2, r=1.08), gorra(4, atras=True) + [barba(5, .1), G(3, CUERO, [ell((s * .140, 1.595, .010), (.026, .046, .042), HEA) for s in (-1, 1)] + [cap((-.140, 1.595, .01), (-.09, 1.525, -.135), .006, .006, HEA), ell((-.075, 1.520, -.145), (.014, .011, .011), HEA)], k=.008, res=.0075, tris=560)] + cinto(3), arms='corta', belly=.035, w=1.08)
# the directors: palette as everybody (0 skin 1 top 2 legs 3 shoes 4 accessory 5 hair 6 detail)
@pers('d_bombazo')
def _(): return civil(1, pelo(5, 'calvo'), piernas(2, r=1.14), gorra(4) + gafas(3) + [barba(5, .8), bigote(5, 1.1), G(4, CUERO, [box((s * .108, 1.20, -.004), (.088, .185, .150), .055, CHE) for s in (-1, 1)], k=.012, res=.0125, tris=900, cut=[box((0, 1.2, -.17), (.055, .3, .1), .02, CHE)]), G(8, METAL, [tor((0, 1.355, -.040), .105, .008, 1.0, CHE, )], res=.007, tris=520, clip=lambda p: p[:, 2] + .02), G(8, METAL, [ell((0, 1.300, -.158), (.030, .030, .010), CHE)], res=.006, tris=160)] + cinto(3, w=1.16, z=1.36, pal2=8), belly=.075, w=1.20, head=cabeza(jaw=1.25, nariz=1.2, w=1.05), shoes=botas(3, top=.24, r=1.12))
@pers('d_greta')
def _(): return civil(1, pelo(5, 'melena'), piernas(2, r=.92), [G(1, TELA, [tor((0, 1.435, .004), .066, .026, 1.10, CHE), tor((0, 1.460, .004), .062, .022, 1.08, CHE)], k=.02, res=.010, tris=420), G(4, TELA, [box((s * .100, 1.05, .006), (.070, .36, .130), .050, CHE) for s in (-1, 1)] + [box((0, 1.05, .105), (.13, .36, .030), .03, CHE), cap((0, .85, .05), (0, .62, .06), .14, .17, PEL)], k=.03, res=.0145, tris=1100, cut=[box((0, .95, -.16), (.062, .55, .14), .02, CHE)])] + [G(4, METAL, g.prims, k=g.k, res=g.res, tris=g.tris) for g in C['f_redondas']()], bust=.45, w=.86, head=cabeza(jaw=.80, nariz=1.05, w=.96), shoes=botas(3, top=.30, tac=.014, punta=.015))
@pers('d_simon')
def _(): return civil(1, G(5, PELO, [ell((0, Y + .052, .022), (.138, .128, .140), HEA), ell((.055, Y + .135, -.060), (.085, .034, .075), HEA), ell((-.075, Y + .125, -.055), (.050, .030, .070), HEA)], k=.02, res=.0072, tris=2600, cut=[box((0, Y - .030, -.115), (.105, .112, .075), .04, HEA), cap((-.028, Y + .175, -.16), (-.028, Y + .19, .05), .007, .007, HEA)], ck=.012, rough=mechones(11)), piernas(2, r=.98), [bigote(5, .75), G(3, TELA, [ell((0, 1.335, -.070), (.050, .095, .047), CHE)], res=.0095, tris=260), G(6, TELA, [cap((s * .008, 1.402, -.108), (s * .046, 1.402, -.104), .010, .024, CHE) for s in (-1, 1)] + [box((0, 1.402, -.112), (.010, .011, .010), .005, CHE)], k=.004, res=.0062, tris=300), G(6, TELA, [box((-.095, 1.285, -.104), (.022, .014, .008), .004, CHE)], res=.006, tris=90)], w=.96, head=cabeza(jaw=.95, nariz=1.15, w=.98))
@pers('d_rita')
def _(): return civil(1, pelo(5, 'coleta'), piernas(2, r=1.02), [G(4, TELA, [tor((0, 1.668, .018), .1405, .017, .99, HEA), cap((.03, 1.665, .165), (.08, 1.54, .215), .016, .010, HEA), cap((.02, 1.665, .165), (.01, 1.50, .225), .016, .010, HEA)], k=.012, res=.0088, tris=700), G(3, TELA, [cap(armp(s, .37), armp(s, .50), .047, .042, ARM[s][1]) for s in (-1, 1)], k=.001, res=.010, tris=420)] + cinto(4) + [G(4, TELA, [cap((.05, .985, -.125), (.075, .84, -.150), .015, .012, PEL), cap((.04, .985, -.125), (.02, .85, -.150), .015, .012, PEL)], k=.01, res=.0085, tris=240)], arms='corta', bust=.75, w=.96, head=cabeza(jaw=.95, nariz=.9), shoes=botas(3, top=.14))
@pers('d_paco')
def _(): return civil(1, pelo(5, 'calvo'), piernas(2, r=1.02), gafas(4) + [bigote(5, 1.5), G(4, TELA, [tor((0, 1.672, .010), .143, .013, .98, HEA), box((0, 1.676, -.175), (.090, .007, .070), .006, HEA)], k=.012, res=.0088, tris=700), G(3, CUERO, [box((.075, 1.150, -.185), (.052, .040, .032), .010, CHE), cap((.075, 1.150, -.21), (.075, 1.150, -.245), .024, .026, CHE), cap((.03, 1.17, -.185), (-.09, 1.40, -.05), .006, .006, CHE), cap((.12, 1.17, -.17), (.10, 1.40, -.05), .006, .006, CHE)], k=.004, res=.0072, tris=620)], arms='corta', belly=.085, w=1.06, head=cabeza(jaw=1.10, nariz=1.4, w=1.02))
if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    todo = sys.argv[1:] or list(C)
    import multiprocessing as mp
    base = C['cuerpo1'](); junto = [g for g in base if g.pal != 7 and not (g.typ == TELA and g.pal == 4)]
    def job(n): mesh(C[n](), n, junto if n in SUELTO else ())
    ps = []
    for i in range(4):
        def many(k=i):
            for n in todo[k::4]: job(n)
        p = mp.get_context('fork').Process(target=many); p.start(); ps.append(p)
    for p in ps: p.join()
    sys.exit(max(p.exitcode for p in ps))
