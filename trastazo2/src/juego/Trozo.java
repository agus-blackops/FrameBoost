package juego;

import wallop.gfx.Lote;
import wallop.gfx.Mesh;
import wallop.math.Q;
import wallop.math.V;

/** One visible piece of a prop or of the scenery: a mesh with its place, size and material. */
public final class Trozo {
    public Mesh m; public float x, y, z, sx, sy, sz, bev; public Q q = new Q();
    public int mat; public float r = 1, g = 1, b = 1, a = 1, tile, seed, glow, gloss; public boolean glass, adorno;
    /** A shape made while playing, instead of the mesh. */
    Geo geo;
    /** Part of a car it belongs to (0 = the ones that never come off), and which panel it is (-1 = none). */
    int parte, panel = -1;
    /** How it was before the first dent (see Chapa.solido), and whether it was round. */
    float[] base; boolean lado;

    public Trozo(Mesh m, float x, float y, float z, float sx, float sy, float sz, int mat) { this.m = m; this.x = x; this.y = y; this.z = z; this.sx = sx; this.sy = sy; this.sz = sz; this.mat = mat; bev = Math.min(.02f, Math.min(sx, Math.min(sy, sz)) * .3f); }
    public Trozo col(float cr, float cg, float cb) { r = cr; g = cg; b = cb; return this; }
    public Trozo col(int rgb) { return col(lin(rgb >> 16), lin(rgb >> 8), lin(rgb)); }
    static float lin(int c) { float v = (c & 255) / 255f; return v * v; }
    public Trozo rot(float p, float yw, float rl) { q.euler(p, yw, rl); return this; }
    public Trozo bis(float b) { bev = b; return this; }
    public Trozo lus(float g) { gloss = g; return this; }
    public Trozo luz(float g) { glow = g; return this; }
    public Trozo tam(float t) { tile = t; return this; }
    public Trozo sem(float s) { seed = s; return this; }
    Trozo de(int p) { parte = p; return this; }
    public Trozo cristal(float al) { glass = true; a = al; return this; }

    private static final V v = new V(); private static final Q t = new Q();
    void draw(Lote solid, Lote glassy, V p, Q o) {
        o.rot(x, y, z, v); t.mul(o, q);
        (glass ? glassy : solid).add(geo != null ? geo.malla() : m, p.x + v.x, p.y + v.y, p.z + v.z, t.x, t.y, t.z, t.w, sx, sy, sz, bev, mat, r, g, b, a, tile, seed, glow, gloss);
    }
    /** Box around it: from and to. */
    float[] caja() { float[] o = new float[6]; V a = new V(); float ex = 0, ey = 0, ez = 0; for (int k = 0; k < 3; k++) { q.rot(k == 0 ? sx : 0, k == 1 ? sy : 0, k == 2 ? sz : 0, a); ex += Math.abs(a.x); ey += Math.abs(a.y); ez += Math.abs(a.z); } o[0] = x - ex; o[1] = y - ey; o[2] = z - ez; o[3] = x + ex; o[4] = y + ey; o[5] = z + ez; return o; }
    /** Half size of it along the axes of a body. */
    float[] ejes(wallop.phys.Body b) { float[] e = new float[3]; V a = new V(), l = new V(); for (int k = 0; k < 3; k++) { q.rot(k == 0 ? sx : 0, k == 1 ? sy : 0, k == 2 ? sz : 0, a); b.toLocal(a.x + b.px, a.y + b.py, a.z + b.pz, l); e[0] += Math.abs(l.x); e[1] += Math.abs(l.y); e[2] += Math.abs(l.z); } return e; }
    Trozo copy() { Trozo c = new Trozo(m, x, y, z, sx, sy, sz, mat); c.geo = geo; c.parte = parte; c.panel = panel; c.base = base; c.lado = lado; c.bev = bev; c.q.set(q); c.r = r; c.g = g; c.b = b; c.a = a; c.tile = tile; c.seed = seed; c.glow = glow; c.gloss = gloss; c.glass = glass; c.adorno = adorno; return c; }
}
