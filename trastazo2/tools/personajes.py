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
TELA, PIEL, CARA, OJO, METAL, BRILLO, CUERO, PELO, CRISTAL = range(9)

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
        s.pal, s.typ, s.prims, s.k, s.res, s.tris, s.cut, s.ck, s.shell, s.clip, s.rough = pal, typ, prims, k, res, tris, cut, ck, shell, clip, rough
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

def mesh(groups, name):
    groups = sorted(groups, key=lambda g: g.typ == CRISTAL); solid = 0
    P, NN, B, WW, M, F = [], [], [], [], [], []; base = 0
    allf = lambda p: np.min([g.f(p) for g in groups], axis=0)
    for gi, g in enumerate(groups):
        lo, hi = g.bounds(); n = np.ceil((hi - lo) / g.res).astype(int) + 1; ax = [lo[i] + np.arange(n[i]) * g.res for i in range(3)]
        pts = np.stack(np.meshgrid(*ax, indexing='ij'), -1).reshape(-1, 3); v = np.concatenate([g.f(c) for c in np.array_split(pts, max(1, len(pts) // 200000))]).reshape(n)
        if v.min() >= 0: print('  empty', gi); continue
        vs, fs, _, _ = marching_cubes(v, 0.0, spacing=(g.res,) * 3); vs = vs + lo
        if len(fs) > g.tris: vs, fs = fast_simplification.simplify(vs.astype(np.float32), fs.astype(np.int32), target_count=g.tris, agg=4)
        e = 0.004; grad = lambda q: np.stack([g.f(q + np.eye(3)[i] * e) - g.f(q - np.eye(3)[i] * e) for i in range(3)], -1)
        vs = vs.astype(float)
        for _ in range(2): nn = grad(vs); nn /= np.maximum(np.linalg.norm(nn, axis=1), 1e-9)[:, None]; vs = vs - nn * np.clip(g.f(vs), -0.01, 0.01)[:, None]
        nn = grad(vs); nn /= np.maximum(np.linalg.norm(nn, axis=1), 1e-9)[:, None]
        a, b, c = vs[fs[:, 0]], vs[fs[:, 1]], vs[fs[:, 2]]; fn = np.cross(b - a, c - a); flip = (fn * nn[fs].sum(1)).sum(1) < 0; fs[flip] = fs[flip][:, ::-1]
        others = [o for o in groups if o is not g and o.typ != CRISTAL]
        if others and g.typ != CRISTAL:
            hid = np.min([o.f(vs) for o in others], axis=0) < -0.012; fs = fs[~hid[fs].all(1)]
        used = np.unique(fs); re = np.full(len(vs), -1); re[used] = np.arange(len(used)); vs, nn, fs = vs[used], nn[used], re[fs]
        occ = np.ones(len(vs))
        for h, k in ((0.03, 0.35), (0.08, 0.3), (0.17, 0.25)): occ -= k * np.clip(1 - allf(vs + nn * h) / h, 0, 1)
        w = g.w(vs); top = np.argsort(-w, 1)[:, :4]; ww = np.take_along_axis(w, top, 1); ww = np.where(ww < ww[:, :1] * 0.03, 0, ww); ww /= ww.sum(1)[:, None]
        P.append(vs); NN.append(nn); B.append(top); WW.append(ww); M.append(np.stack([np.full(len(vs), g.pal), np.full(len(vs), g.typ), np.clip(occ, 0.1, 1) * 255, np.zeros(len(vs))], -1)); F.append(fs + base); base += len(vs)
        if g.typ != CRISTAL: solid += len(fs) * 3
    P, NN, B, WW, M, F = map(np.concatenate, (P, NN, B, WW, M, F)); assert len(P) < 65536
    w8 = np.floor(WW * 255 + 0.5).astype(int); w8[:, 0] += 255 - w8.sum(1)
    with open(f'{OUT}/{name}.wch', 'wb') as f:
        f.write(struct.pack('<4siii', b'WCH1', len(P), len(F) * 3, solid))
        rec = np.zeros(len(P), dtype=[('p', '<i2', 4), ('n', 'i1', 4), ('b', 'u1', 4), ('w', 'u1', 4), ('m', 'u1', 4)])
        rec['p'][:, :3] = np.round(P * 8192); rec['n'][:, :3] = np.round(NN * 127); rec['b'] = B; rec['w'] = w8; rec['m'] = M.astype(np.uint8)
        f.write(rec.tobytes()); f.write(F.astype('<u2').tobytes())
    print(f'{name}: {len(P)} v {len(F)} t')

# ----------------------------------------------------------------------------- body parts ----
def cabeza(pal=0, nariz=1.0, jaw=1.0, orejas=True, w=1.0):
    y = 1.60; p = [ell((0, y + .035, .012), (.128 * w, .125, .135), HEA), ell((0, y - .048, -.018), (.100 * w * jaw, .088, .100), HEA), ell((0, y - .098, -.045), (.050 * jaw, .038, .045), HEA),
                   ell((-.058 * w, y - .042, -.072), (.046, .042, .042), HEA), ell((.058 * w, y - .042, -.072), (.046, .042, .042), HEA),
                   ell((0, y - .012, -.140), (.026 * nariz, .024 * nariz, .030 * nariz), HEA), ell((0, y + .058, -.090), (.085, .026, .040), HEA)]
    if orejas: p += [ell((s * .130 * w, y - .005, .010), (.018, .036, .026), HEA) for s in (-1, 1)]
    return [G(pal, CARA, p, k=.045, res=.0085, tris=1900, cut=[ell((s * .050, y + .012, -.128), (.030, .031, .022), HEA) for s in (-1, 1)], ck=.022),
            G(0, OJO, [ell((s * .050, y + .012, -.098), (.0335, .036, .030), HEA) for s in (-1, 1)], k=.0001, res=.006, tris=520),
            G(pal, PIEL, [cap((0, 1.36, .012), (0, 1.52, .012), .054, .052, CHE, HEA)], res=.012, tris=220)]
def manos(pal=0, typ=PIEL, g=1.0):
    p = []
    for s in (-1, 1):
        a = EL + WR; h = ARM[s][2]; R = rz(-s * np.pi / 4 + np.pi) if s < 0 else rz(-s * np.pi / 4 + np.pi)
        R = np.stack([np.array([-s * Q, -Q, 0]), np.array([s * Q, -Q, 0]), np.array([0, 0, -1.])], 1)          # columns: inwards, along, forwards
        p.append(('box', armp(s, a + .055, .004, 0), np.array([.024 * g, .050, .046 * g]), .021, R, h, None))
        for i, (fz, ln) in enumerate(((.034, .058), (.012, .066), (-.011, .061), (-.033, .046))):
            b0 = armp(s, a + .092, .002, fz); b1 = armp(s, a + .092 + ln * .62, .010, fz * 1.05); b2 = armp(s, a + .092 + ln * .98, .034, fz * 1.02)
            p += [cap(b0, b1, .0155 * g, .0145 * g, h), cap(b1, b2, .0145 * g, .0125 * g, h)]
        p += [cap(armp(s, a + .030, .008, .036), armp(s, a + .070, .026, .066), .018 * g, .016 * g, h), cap(armp(s, a + .070, .026, .066), armp(s, a + .096, .036, .066), .016 * g, .0135 * g, h), cap(armp(s, a - .03, 0, 0), armp(s, a + .02, 0, 0), .031 * g, .031 * g, ARM[s][1], h)]
    return [G(pal, typ, p, k=.012, res=.0075, tris=2300)]
def torso(pal, typ=TELA, w=1.0, belly=0.0, bust=0.0, low=.90, k=.05, tris=1500, z=1.0, flare=0.0, arms=None, arm_r=1.0):
    p = [box((0, 1.285, .004), (.158 * w, .115, .098 * z), .085, CHE), ell((0, 1.375, .012), (.165 * w, .070, .080), CHE), ell((0, 1.10, -.006 - belly * .5), (.142 * w + belly * .4, .13, .100 * z + belly), CHE), ell((0, .985, 0), (.150 * w + flare, .095, .108 * z + flare), PEL)]
    if low < .9: p.append(cap((0, .96, 0), (0, low, 0), .135 * w + flare, .150 * w + flare * 1.6, PEL))
    if bust: p += [ell((s * .062, 1.265, -.085), (.062, .060, .050 * bust), CHE) for s in (-1, 1)]
    if arms:
        for s in (-1, 1):
            u, f, h = ARM[s]; e = {'corta': .15, 'media': EL, 'larga': EL + WR - .02}[arms]
            p.append(cap(armp(s, -.02), armp(s, min(e, EL)), .068 * arm_r, .053 * arm_r, u))
            if e > EL: p.append(cap(armp(s, EL), armp(s, e), .053 * arm_r, .044 * arm_r, f))
    return G(pal, typ, p, k=k, res=.0135, tris=tris)
def brazos(pal, typ=PIEL, r=1.0): return [G(pal, typ, [cap(armp(s, .02), armp(s, EL), .053 * r, .044 * r, ARM[s][0]) for s in (-1, 1)] + [cap(armp(s, EL), armp(s, EL + WR), .045 * r, .033 * r, ARM[s][1]) for s in (-1, 1)], k=.02, res=.013, tris=900)]
def piernas(pal, typ=TELA, r=1.0, to=.10, bell=0.0, tris=1500):
    p = [ell((0, .955, .004), (.148, .085, .108), PEL)]
    for s in (-1, 1):
        t, sh, _ = LEG[s]; p += [cap((s * .092, .90, 0), (s * .098, .49, -.004), .086 * r, .062 * r, t), ell((s * .085, .90, .040), (.078, .075, .070), t), cap((s * .098, .49, -.004), (s * .098, to, .010), .061 * r, .050 * r + bell, sh), ell((s * .098, .38, .022), (.050 * r, .10, .050 * r), sh)]
    return G(pal, typ, p, k=.035, res=.0135, tris=tris)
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
def pelo(pal, st, y=1.60):
    cr = [ell((0, y + .050, .022), (.139, .130, .142), HEA)]; cara = [box((0, y - .055, -.115), (.105, .100, .075), .04, HEA)]
    if st == 'corto': pr = cr + [ell((-.04, y + .135, -.085), (.075, .035, .055), HEA), ell((.05, y + .140, -.075), (.065, .032, .055), HEA)]
    elif st == 'cresta': pr = [ell((0, y + .15 + .035 * np.cos(i * .8 - .6), -.10 + i * .042), (.022, .075, .034), HEA) for i in range(7)]; cara = []
    elif st == 'moño': pr = cr + [ell((0, y + .185, .060), (.060, .055, .060), HEA), ell((0, y + .11, -.095), (.105, .040, .045), HEA)]
    elif st == 'coleta': pr = cr + [ell((.03, y + .115, -.095), (.10, .042, .045), HEA), cap((0, y + .08, .15), (0, y - .02, .215), .042, .048, HEA), cap((0, y - .02, .215), (.01, y - .19, .185), .048, .016, HEA)]
    elif st == 'melena': pr = cr + [ell((s * .105, y - .035, .035), (.050, .125, .085), HEA) for s in (-1, 1)] + [ell((0, y - .04, .095), (.115, .135, .065), HEA), ell((-.03, y + .115, -.095), (.10, .042, .045), HEA)]
    elif st == 'afro': pr = [ell((0, y + .075, .035), (.190, .170, .175), HEA)] + [ell((.15 * np.cos(a), y + .10 + .07 * np.sin(a * 2), .04 + .14 * np.sin(a)), (.06, .06, .06), HEA) for a in np.arange(0, 6.2, .7)]
    elif st == 'calvo': pr = [ell((s * .118, y - .01, .045), (.030, .050, .070), HEA) for s in (-1, 1)] + [ell((0, y - .015, .110), (.105, .050, .045), HEA)]; cara = []
    return G(pal, PELO, pr, k=.03, res=.011, tris=1100, cut=cara, ck=.02)
def bigote(pal, big=1.0): return G(pal, PELO, [cap((s * .008, 1.557, -.138), (s * .058 * big, 1.548, -.118), .017 * big, .010, HEA) for s in (-1, 1)] + [cap((s * .058 * big, 1.548, -.118), (s * .078 * big, 1.566, -.100), .010, .005, HEA) for s in (-1, 1)], k=.012, res=.006, tris=420)
def barba(pal, l=1.0): return G(pal, PELO, [ell((0, 1.475 - .03 * l, -.075), (.075, .060 + .05 * l, .055), HEA)] + [ell((s * .085, 1.545, -.035), (.036, .062, .058), HEA) for s in (-1, 1)] + [cap((-.045, 1.556, -.130), (.045, 1.556, -.130), .015, .015, HEA)], k=.045, res=.0095, tris=900, cut=[box((0, 1.533, -.150), (.026, .008, .030), .006, HEA)], ck=.008)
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
@pers('trasto')
def _():      # the stuntman. palette: 0 skin 1 suit 2 helmet/pads 3 white 4 black 5 metal 6 goggles
    y = 1.60
    casco = G(2, BRILLO, [ell((0, y + .040, .018), (.176, .170, .182), HEA), ell((0, y - .055, .030), (.158, .105, .150), HEA)], k=.05, res=.0115, tris=1500, shell=.013, cut=[box((0, y - .035, -.170), (.108, .078, .125), .045, HEA)], ck=.016, clip=lambda p: 1.475 - p[:, 1])
    return cabeza() + manos(4, CUERO, 1.12) + [torso(1, arms='larga', arm_r=1.06), piernas(1, r=1.04), botas(4, top=.27), suelas(2), casco,
        G(4, CUERO, [tor((0, 1.668, .018), .1795, .0135, .985, HEA)], res=.0095, tris=520),
        G(4, CUERO, [box((s * .055, 1.688, -.176), (.050, .036, .020), .017, HEA, ry(-s * .32)) for s in (-1, 1)], k=.012, res=.008, tris=420), G(6, CRISTAL, [ell((s * .057, 1.688, -.194), (.036, .025, .014), HEA, ry(-s * .32)) for s in (-1, 1)], k=.001, res=.006, tris=260),
        G(2, BRILLO, [ell((s * .099, .492, -.052), (.056, .066, .032), LEG[s][0]) for s in (-1, 1)] + [ell(armp(s, EL + .005, -.026), (.046, .054, .046), ARM[s][1]) for s in (-1, 1)], k=.001, res=.0105, tris=620)] + cinto(4, pal2=5) + [G(4, TELA, [tor((0, 1.418, .004), .072, .022, 1.15, CHE)], res=.010, tris=380)]
def civil(top, hair, legs=None, extra=(), arms='larga', bust=0, belly=0, w=1.0, shoes=None, hands=None, head=None): return (head or cabeza()) + (hands or manos()) + [torso(top, arms=arms, bust=bust, belly=belly, w=w), legs or piernas(2), shoes or botas(3, top=.13), *([hair] if hair else [])] + (brazos(0) if arms != 'larga' else []) + list(extra)
@pers('vaquero')
def _(): return civil(1, pelo(5, 'corto'), piernas(2, bell=.012), sombrero(4, cinta=6) + [bigote(5), panuelo(6), G(4, CUERO, [box((s * .092, 1.235, -.002), (.080, .150, .118), .055, CHE) for s in (-1, 1)], k=.012, res=.0125, tris=900, cut=[box((0, 1.2, -.13), (.045, .3, .1), .02, CHE)])] + cinto(3, pal2=7), shoes=botas(3, top=.30, tac=.012, punta=.02))
@pers('bandido')
def _(): return civil(1, pelo(5, 'corto'), piernas(2), sombrero(4, r=.215, h=.10, cinta=6) + [G(6, TELA, [ell((0, 1.545, -.055), (.112, .072, .100), HEA), ell((0, 1.470, -.075), (.062, .062, .048), HEA)], k=.03, res=.0095, tris=700, clip=lambda p: p[:, 1] - 1.585), G(4, CUERO, [cap((-.12, 1.35, -.09), (.13, 1.02, -.105), .017, .017, CHE), cap((-.12, 1.37, .09), (.13, 1.02, .10), .017, .017, CHE)], k=.01, res=.0105, tris=520)] + cinto(3, pal2=7), shoes=botas(3, top=.30, tac=.012), belly=.02, w=1.06)
@pers('vaquera')
def _(): return civil(1, pelo(5, 'coleta'), piernas(2, r=.97), sombrero(4, r=.225, cinta=6) + [panuelo(6)] + cinto(3, pal2=7), bust=1.0, w=.90, shoes=botas(3, top=.34, tac=.012, punta=.015), head=cabeza(jaw=.88, nariz=.8))
@pers('tabernero')
def _(): return civil(1, pelo(5, 'calvo'), piernas(2, r=1.08), [bigote(5, 1.3), G(3, TELA, [box((0, .99, -.112), (.115, .235, .050), .030, PEL)], res=.0125, tris=520), G(6, TELA, [box((s * .026, 1.418, -.090), (.026, .017, .012), .009, CHE) for s in (-1, 1)], k=.012, res=.007, tris=200)], belly=.055, w=1.12, head=cabeza(jaw=1.18, nariz=1.3, w=1.05))
@pers('urbano')
def _(): return civil(1, pelo(5, 'corto'), piernas(2, r=1.06), gorra(4) + [G(1, TELA, [tor((0, 1.415, .030), .085, .034, 1.15, CHE), ell((0, 1.40, .115), (.095, .075, .055), CHE)], k=.04, res=.0115, tris=640), G(1, TELA, [box((0, 1.055, -.105), (.092, .055, .040), .028, CHE)], res=.011, tris=260)], shoes=botas(3, top=.12, r=1.08))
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
    return [G(0, CARA, [ell((0, y + .085, .010), (.190, .150, .165), HEA), ell((0, y - .040, -.015), (.095, .095, .095), HEA), ell((0, y - .012, -.115), (.014, .012, .016), HEA)], k=.07, res=.0105, tris=1500), G(4, BRILLO, [ell((s * .073, y + .058, -.118), (.058, .040, .034), HEA, rz(s * .45)) for s in (-1, 1)], k=.0001, res=.0075, tris=520), G(0, PIEL, [cap((0, 1.36, .012), (0, 1.52, .012), .046, .046, CHE, HEA)], res=.012, tris=200),
        G(0, PIEL, [cap((s * .07, y + .20, 0), (s * .11, y + .30, -.02), .011, .008, HEA) for s in (-1, 1)], k=.001, res=.007, tris=260), G(6, BRILLO, [ell((s * .113, y + .315, -.022), (.026, .026, .026), HEA) for s in (-1, 1)], k=.001, res=.008, tris=240)] + manos(0, PIEL, 1.05) + [torso(1, BRILLO, arms='larga', w=.92, belly=.035), piernas(1, BRILLO, r=.95), botas(3, BRILLO, top=.26, punta=.02), G(2, BRILLO, [box((0, 1.41, .02), (.150, .016, .110), .014, CHE)], res=.0105, tris=380)] + cinto(2, pal2=6)
@pers('pirata')
def _(): return civil(1, None, piernas(2, r=1.05, to=.30), [barba(5, 1.0), G(4, TELA, [ell((0, 1.655, .015), (.141, .120, .147), HEA), ell((.02, 1.665, .165), (.045, .032, .035), HEA), cap((.02, 1.655, .175), (.05, 1.53, .205), .020, .012, HEA)], k=.02, res=.0105, tris=900, clip=lambda p: np.where(p[:, 2] < .1, 1.662 + .25 * np.clip(-p[:, 2] - .02, 0, 1) - .25 * np.clip(p[:, 2], 0, .1) - p[:, 1], -1)), G(3, CUERO, [ell((-.050, 1.614, -.129), (.036, .034, .011), HEA), cap((-.080, 1.63, -.115), (-.137, 1.665, 0), .006, .006, HEA), cap((-.02, 1.633, -.128), (.10, 1.70, -.085), .006, .006, HEA)], k=.006, res=.0065, tris=420), G(6, METAL, [('tor', np.array([.142, 1.555, .012]), .017, .0045, 1.0, HEA, None)], res=.0035, tris=260)] + cinto(3, y=1.0, w=1.05, pal2=6) + [G(4, TELA, [tor((0, 1.03, 0), .122, .026, 1.34, PEL), cap((.12, 1.0, -.07), (.14, .80, -.08), .026, .034, PEL)], k=.02, res=.0115, tris=640)], shoes=botas(3, top=.33, r=1.06), w=1.05)
@pers('pirata2')
def _(): return civil(1, pelo(5, 'melena'), piernas(2), sombrero(3, r=.215, h=.085, alza=.10, cinta=6) + cinto(3, pal2=6) + [G(4, TELA, [box((s * .096, 1.12, .004), (.080, .285, .128), .050, CHE) for s in (-1, 1)], k=.012, res=.0135, tris=900, cut=[box((0, 1.1, -.14), (.050, .5, .1), .02, CHE)])], bust=.9, w=.92, shoes=botas(3, top=.36), head=cabeza(jaw=.9, nariz=.85))
@pers('directora')
def _(): return civil(1, pelo(5, 'melena'), piernas(2), [G(4, TELA, [ell((-.030, 1.735, .030), (.165, .048, .165), HEA, rz(.22)), cap((-.045, 1.77, .03), (-.05, 1.80, .03), .010, .007, HEA)], k=.02, res=.0105, tris=640), panuelo(6)] + gafas(3), bust=.8, w=.95, head=cabeza(jaw=.92))
@pers('tecnico')
def _(): return civil(1, pelo(5, 'corto'), piernas(2, r=1.08), gorra(4, atras=True) + [barba(5, .1), G(3, CUERO, [ell((s * .140, 1.595, .010), (.026, .046, .042), HEA) for s in (-1, 1)] + [cap((-.140, 1.595, .01), (-.09, 1.525, -.135), .006, .006, HEA), ell((-.075, 1.520, -.145), (.014, .011, .011), HEA)], k=.008, res=.0075, tris=560)] + cinto(3), arms='corta', belly=.035, w=1.08)
if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    todo = sys.argv[1:] or list(C)
    import multiprocessing as mp
    def job(n): mesh(C[n](), n)
    ps = []
    for i in range(4):
        def many(k=i):
            for n in todo[k::4]: job(n)
        p = mp.get_context('fork').Process(target=many); p.start(); ps.append(p)
    for p in ps: p.join()
    sys.exit(max(p.exitcode for p in ps))
