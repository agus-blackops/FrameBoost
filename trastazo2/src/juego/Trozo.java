package juego;

import wallop.gfx.Lote;
import wallop.gfx.Mesh;
import wallop.math.Q;
import wallop.math.V;

/** One visible piece of a prop or of the scenery: a mesh with its place, size and material. */
public final class Trozo {
    public Mesh m; public float x, y, z, sx, sy, sz, bev; public Q q = new Q();
    public int mat; public float r = 1, g = 1, b = 1, a = 1, tile, seed, glow, gloss; public boolean glass;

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
    public Trozo cristal(float al) { glass = true; a = al; return this; }

    private static final V v = new V(); private static final Q t = new Q();
    void draw(Lote solid, Lote glassy, V p, Q o) {
        o.rot(x, y, z, v); t.mul(o, q);
        (glass ? glassy : solid).add(m, p.x + v.x, p.y + v.y, p.z + v.z, t.x, t.y, t.z, t.w, sx, sy, sz, bev, mat, r, g, b, a, tile, seed, glow, gloss);
    }
    Trozo copy() { Trozo c = new Trozo(m, x, y, z, sx, sy, sz, mat); c.bev = bev; c.q.set(q); c.r = r; c.g = g; c.b = b; c.a = a; c.tile = tile; c.seed = seed; c.glow = glow; c.gloss = gloss; c.glass = glass; return c; }
}
