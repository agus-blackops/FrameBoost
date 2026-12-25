package wallop.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import wallop.math.V;

/**
 * Bounced light. A grid of probes over the set, each one with the light that reaches it from every side: the sky it
 * can see, what the sun and the lamps leave on the walls and the floor around it, with their colour, and what glows.
 * Threads work it out by throwing rays at the scenery; the graphics card only looks it up. The probes near the camera
 * are renewed all the time, so the light changes when a wall falls.
 */
public final class Rebote {
    static final int NX = 60, NY = 12, NZ = 60, N = NX * NY * NZ, S = 22;
    /** Tests: wait for the light to be ready before drawing. */
    public static boolean espera;
    /** Off: the light of the sky reaches everywhere, as in Wallop 1. */
    public boolean activo = true;
    /** Everything stops until it is needed again. */
    volatile long latido;

    /** What the rays can hit, as it was at some moment. */
    private static final class Mundo {
        float[] g; int n; int[] orden; float[] caja; int[] hijo, cuenta; int nodos;            // shapes and the tree over them
        float[] luces; int nl;
        /** Small things that glow, in bunches: place and colour times area. The rays would miss them. */
        float[] focos = new float[7 * 64]; int nf;
        void foco(float x, float y, float z, float r, float g, float b) {
            float p = r + g + b; for (int i = 0; i < nf; i++) { int o = i * 7; float dx = focos[o] - x, dy = focos[o + 1] - y, dz = focos[o + 2] - z; if (dx * dx + dy * dy + dz * dz > .9f) continue; float w = focos[o + 6], k = p / (w + p); focos[o] -= dx * k; focos[o + 1] -= dy * k; focos[o + 2] -= dz * k; focos[o + 3] += r; focos[o + 4] += g; focos[o + 5] += b; focos[o + 6] += p; return; }
            if (nf * 7 + 7 > focos.length) focos = java.util.Arrays.copyOf(focos, focos.length * 2); int o = nf++ * 7; focos[o] = x; focos[o + 1] = y; focos[o + 2] = z; focos[o + 3] = r; focos[o + 4] = g; focos[o + 5] = b; focos[o + 6] = p;
        }
        /** Shape i: 0-2 centre, 3-11 axes in rows, 12-14 half size, 15 kind (0 box, 1 ellipsoid, 2 cylinder), 16-18 colour, 19-21 glow. */
        void arbol() {
            orden = new int[n]; for (int i = 0; i < n; i++) orden[i] = i; caja = new float[Math.max(1, n * 2) * 6]; hijo = new int[Math.max(1, n * 2)]; cuenta = new int[Math.max(1, n * 2)]; nodos = 1;
            float[] b = new float[n * 6]; for (int i = 0; i < n; i++) limites(i, b); parte(0, 0, n, b);
        }
        private void limites(int i, float[] b) { int o = i * S; for (int k = 0; k < 3; k++) { float e = Math.abs(g[o + 3 + k]) * g[o + 12] + Math.abs(g[o + 6 + k]) * g[o + 13] + Math.abs(g[o + 9 + k]) * g[o + 14]; b[i * 6 + k] = g[o + k] - e; b[i * 6 + 3 + k] = g[o + k] + e; } }
        private void parte(int nodo, int a, int b, float[] lim) {
            float[] c = caja; int o = nodo * 6; for (int k = 0; k < 3; k++) { c[o + k] = 1e9f; c[o + 3 + k] = -1e9f; }
            for (int i = a; i < b; i++) for (int k = 0; k < 3; k++) { c[o + k] = Math.min(c[o + k], lim[orden[i] * 6 + k]); c[o + 3 + k] = Math.max(c[o + 3 + k], lim[orden[i] * 6 + 3 + k]); }
            if (b - a <= 3) { hijo[nodo] = a; cuenta[nodo] = b - a; return; }
            // the cut that leaves the least surface, trying a few planes on each axis
            float best = 1e30f; int be = -1; float bp = 0; for (int k = 0; k < 3; k++) for (int q = 1; q < 8; q++) { float lo = 1e9f, hi = -1e9f; for (int i = a; i < b; i++) { float m = lim[orden[i] * 6 + k] + lim[orden[i] * 6 + 3 + k]; lo = Math.min(lo, m); hi = Math.max(hi, m); } if (hi - lo < 1e-4f) break; float p = lo + (hi - lo) * q / 8f; float cs = coste(a, b, k, p, lim); if (cs < best) { best = cs; be = k; bp = p; } }
            int m = a; if (be >= 0) { for (int i = a; i < b; i++) if (lim[orden[i] * 6 + be] + lim[orden[i] * 6 + 3 + be] < bp) { int t = orden[i]; orden[i] = orden[m]; orden[m++] = t; } } if (m == a || m == b) m = (a + b) / 2;
            int h = nodos; nodos += 2; hijo[nodo] = h; cuenta[nodo] = 0; parte(h, a, m, lim); parte(h + 1, m, b, lim);
        }
        private float coste(int a, int b, int k, float p, float[] lim) {
            float[] x = {1e9f, 1e9f, 1e9f, -1e9f, -1e9f, -1e9f, 1e9f, 1e9f, 1e9f, -1e9f, -1e9f, -1e9f}; int na = 0, nb = 0;
            for (int i = a; i < b; i++) { int o = orden[i] * 6, w = lim[o + k] + lim[o + 3 + k] < p ? 0 : 6; if (w == 0) na++; else nb++; for (int j = 0; j < 3; j++) { x[w + j] = Math.min(x[w + j], lim[o + j]); x[w + 3 + j] = Math.max(x[w + 3 + j], lim[o + 3 + j]); } }
            return na == 0 || nb == 0 ? 1e29f : na * area(x, 0) + nb * area(x, 6);
        }
        private static float area(float[] x, int o) { float a = x[o + 3] - x[o], b = x[o + 4] - x[o + 1], c = x[o + 5] - x[o + 2]; return a * b + b * c + c * a; }
    }

    /** One ray at a time; each thread has its own. */
    private static final class Rayo {
        float t, nx, ny, nz; int que; final int[] pila = new int[64]; long lanzados;
        private float ht, hx, hy, hz;
        /** Nearest hit closer than max; any: the first one will do. */
        boolean lanza(Mundo w, float ox, float oy, float oz, float dx, float dy, float dz, float max, boolean any) {
            lanzados++; t = max; que = -1; if (w.n == 0) return false; float ix = 1f / (Math.abs(dx) < 1e-7f ? 1e-7f : dx), iy = 1f / (Math.abs(dy) < 1e-7f ? 1e-7f : dy), iz = 1f / (Math.abs(dz) < 1e-7f ? 1e-7f : dz); int sp = 0; pila[sp++] = 0; float[] c = w.caja;
            while (sp > 0) {
                int k = pila[--sp], o = k * 6; if (entra(c, o, ox, oy, oz, ix, iy, iz) >= t) continue;
                int n = w.cuenta[k], h = w.hijo[k];
                if (n == 0) { float a = entra(c, h * 6, ox, oy, oz, ix, iy, iz), b = entra(c, h * 6 + 6, ox, oy, oz, ix, iy, iz); if (a < b) { if (b < t) pila[sp++] = h + 1; if (a < t) pila[sp++] = h; } else { if (a < t) pila[sp++] = h; if (b < t) pila[sp++] = h + 1; } continue; }
                for (int i = h; i < h + n; i++) { int q = w.orden[i]; if (forma(w.g, q * S, ox, oy, oz, dx, dy, dz) && ht < t) { t = ht; nx = hx; ny = hy; nz = hz; que = q; if (any) return true; } }
            }
            return que >= 0;
        }
        private float entra(float[] c, int o, float ox, float oy, float oz, float ix, float iy, float iz) {
            float a = (c[o] - ox) * ix, b = (c[o + 3] - ox) * ix, lo = Math.min(a, b), hi = Math.max(a, b); a = (c[o + 1] - oy) * iy; b = (c[o + 4] - oy) * iy; lo = Math.max(lo, Math.min(a, b)); hi = Math.min(hi, Math.max(a, b)); a = (c[o + 2] - oz) * iz; b = (c[o + 5] - oz) * iz; lo = Math.max(lo, Math.min(a, b)); hi = Math.min(hi, Math.max(a, b));
            return hi < 0 || lo > hi ? 1e30f : Math.max(lo, 0);
        }
        private boolean forma(float[] g, int o, float ox, float oy, float oz, float dx, float dy, float dz) {
            float x = ox - g[o], y = oy - g[o + 1], z = oz - g[o + 2];
            float lx = g[o + 3] * x + g[o + 4] * y + g[o + 5] * z, ly = g[o + 6] * x + g[o + 7] * y + g[o + 8] * z, lz = g[o + 9] * x + g[o + 10] * y + g[o + 11] * z;
            float ax = g[o + 3] * dx + g[o + 4] * dy + g[o + 5] * dz, ay = g[o + 6] * dx + g[o + 7] * dy + g[o + 8] * dz, az = g[o + 9] * dx + g[o + 10] * dy + g[o + 11] * dz; float sx = g[o + 12], sy = g[o + 13], sz = g[o + 14], a = 0, b = 0, c = 0; int k = (int) g[o + 15];
            if (k == 1) {
                float px = lx / sx, py = ly / sy, pz = lz / sz, vx = ax / sx, vy = ay / sy, vz = az / sz, A = vx * vx + vy * vy + vz * vz, B = px * vx + py * vy + pz * vz, C = px * px + py * py + pz * pz - 1, D = B * B - A * C; if (D <= 0) return false; ht = (-B - (float) Math.sqrt(D)) / A; if (ht < 1e-3f) return false;
                a = (px + vx * ht) / sx; b = (py + vy * ht) / sy; c = (pz + vz * ht) / sz;
            } else {
                float lo = -1e30f, hi = 1e30f; int eje = 1; float s = 1;
                if (k == 2) {
                    float px = lx / sx, pz = lz / sz, vx = ax / sx, vz = az / sz, A = vx * vx + vz * vz, B = px * vx + pz * vz, C = px * px + pz * pz - 1, D = B * B - A * C; if (A > 1e-9f) { if (D <= 0) return false; D = (float) Math.sqrt(D); lo = (-B - D) / A; hi = (-B + D) / A; } else if (C > 0) return false; eje = 0;
                    if (Math.abs(ay) > 1e-7f) { float p = (-sy - ly) / ay, q = (sy - ly) / ay; if (p > q) { float w = p; p = q; q = w; } if (p > lo) { lo = p; eje = 1; } hi = Math.min(hi, q); } else if (Math.abs(ly) > sy) return false;
                    if (lo > hi || lo < 1e-3f) return false; ht = lo; if (eje == 1) b = ay > 0 ? -1 : 1; else { a = (px + vx * lo) / sx; c = (pz + vz * lo) / sz; }
                } else {
                    if (Math.abs(ax) > 1e-7f) { float p = (-sx - lx) / ax, q = (sx - lx) / ax; if (p > q) { float w = p; p = q; q = w; } if (p > lo) { lo = p; eje = 0; } hi = Math.min(hi, q); } else if (Math.abs(lx) > sx) return false;
                    if (Math.abs(ay) > 1e-7f) { float p = (-sy - ly) / ay, q = (sy - ly) / ay; if (p > q) { float w = p; p = q; q = w; } if (p > lo) { lo = p; eje = 1; } hi = Math.min(hi, q); } else if (Math.abs(ly) > sy) return false;
                    if (Math.abs(az) > 1e-7f) { float p = (-sz - lz) / az, q = (sz - lz) / az; if (p > q) { float w = p; p = q; q = w; } if (p > lo) { lo = p; eje = 2; } hi = Math.min(hi, q); } else if (Math.abs(lz) > sz) return false;
                    if (lo > hi || lo < 1e-3f) return false; ht = lo; if (eje == 0) a = ax > 0 ? -1 : 1; else if (eje == 1) b = ay > 0 ? -1 : 1; else c = az > 0 ? -1 : 1;
                }
            }
            hx = g[o + 3] * a + g[o + 6] * b + g[o + 9] * c; hy = g[o + 4] * a + g[o + 7] * b + g[o + 10] * c; hz = g[o + 5] * a + g[o + 8] * b + g[o + 11] * c; float l = 1f / (float) Math.sqrt(hx * hx + hy * hy + hz * hz + 1e-20f); hx *= l; hy *= l; hz *= l; return true;
        }
        /** Whether a point is inside something solid. */
        boolean dentro(Mundo w, float x, float y, float z) {
            if (w.n == 0) return false; int sp = 0; pila[sp++] = 0; float[] c = w.caja, g = w.g;
            while (sp > 0) {
                int k = pila[--sp], o = k * 6; if (x < c[o] || y < c[o + 1] || z < c[o + 2] || x > c[o + 3] || y > c[o + 4] || z > c[o + 5]) continue; int n = w.cuenta[k], h = w.hijo[k]; if (n == 0) { pila[sp++] = h; pila[sp++] = h + 1; continue; }
                for (int i = h; i < h + n; i++) { int q = w.orden[i] * S; float a = x - g[q], b = y - g[q + 1], d = z - g[q + 2], lx = (g[q + 3] * a + g[q + 4] * b + g[q + 5] * d) / g[q + 12], ly = (g[q + 6] * a + g[q + 7] * b + g[q + 8] * d) / g[q + 13], lz = (g[q + 9] * a + g[q + 10] * b + g[q + 11] * d) / g[q + 14]; int f = (int) g[q + 15]; if (f == 0 ? Math.abs(lx) < 1 && Math.abs(ly) < 1 && Math.abs(lz) < 1 : f == 1 ? lx * lx + ly * ly + lz * lz < 1 : lx * lx + lz * lz < 1 && Math.abs(ly) < 1) return true; }
            }
            return false;
        }
    }

    // ------------------------------------------------------------------------------------ the grid ----

    float ox, oy, oz, cx, cy, cz;                                       // first probe and distance between them
    /** Per probe: mean light r g b, and how it leans in x y z for r, g and b. */
    private float[] luz = new float[N * 12]; private byte[] malo = new byte[N]; private float[] peso = new float[N];
    private volatile Mundo mundo; private final V sol = new V(); private Ambiente env = new Ambiente();
    private Lote de; private int obra; private volatile int hecho; private Thread[] hilos = {}; private long tFoto; private float[] antes = {};
    private final boolean[] sucia = new boolean[NZ]; private final Object llave = new Object();
    public volatile float msPrimera, rayos;

    /** The colour each material has on average, worked out while loading the textures: r, g, b and how much it takes the tint. */
    static final float[] MEDIA = new float[Mat.FILE.length * 4];

    /** Copies from the lists of instances what is big enough to matter. */
    private static int copia(Lote l, float[][] g, int n, float min, Mundo mu) {
        for (int k = 0; k < Mesh.all.size() && k < l.d.length; k++) {
            if (l.n[k] == 0) continue; Mesh m = Mesh.all.get(k); if (m == null) continue; float[] d = l.d[k]; int e = l.n[k] * Lote.F; if (m.suelta) { for (int o = 0; o < e; o += Lote.F) n = cajas(m.cajas, d, o, g, n, min); continue; } int tipo = forma(m); if (tipo < 0) continue;
            for (int o = 0; o < e; o += Lote.F) {
                float sx = d[o + 8], sy = d[o + 9], sz = d[o + 10], glow = d[o + 18]; float a = Math.max(sx, Math.max(sy, sz)), c = sx + sy + sz - a - Math.min(sx, Math.min(sy, sz)); boolean chico = glow > 0 && c < .8f; if (chico && Math.abs(d[o]) < 60 && Math.abs(d[o + 2]) < 70) { float ar = 2 * (sx * sy + sy * sz + sz * sx) * glow * BRILLO; int trozos = Math.max(1, Math.min(12, (int) (a / .8f + .5f))); float qx = d[o + 4], qy = d[o + 5], qz = d[o + 6], qw = d[o + 7]; int ej = a == sx ? 0 : (a == sy ? 1 : 2);
                    float ux = ej == 0 ? 1 - 2 * (qy * qy + qz * qz) : ej == 1 ? 2 * (qx * qy - qw * qz) : 2 * (qx * qz + qw * qy), uy = ej == 0 ? 2 * (qx * qy + qw * qz) : ej == 1 ? 1 - 2 * (qx * qx + qz * qz) : 2 * (qy * qz - qw * qx), uz = ej == 0 ? 2 * (qx * qz - qw * qy) : ej == 1 ? 2 * (qy * qz + qw * qx) : 1 - 2 * (qx * qx + qy * qy);
                    for (int j = 0; j < trozos; j++) { float e2 = a * ((2 * j + 1f) / trozos - 1), k2 = ar / trozos; mu.foco(d[o] + ux * e2, d[o + 1] + uy * e2, d[o + 2] + uz * e2, d[o + 12] * k2, d[o + 13] * k2, d[o + 14] * k2); } }
                if (a < min || c < min * .3f && glow <= 0 || glow <= 0 && c < .05f) continue;
                if ((n + 1) * S > g[0].length) g[0] = java.util.Arrays.copyOf(g[0], g[0].length * 2); float[] q = g[0]; int i = n++ * S; float x = d[o + 4], y = d[o + 5], z = d[o + 6], w = d[o + 7], up = 0;
                q[i + 3] = 1 - 2 * (y * y + z * z); q[i + 4] = 2 * (x * y + w * z); q[i + 5] = 2 * (x * z - w * y); q[i + 6] = 2 * (x * y - w * z); q[i + 7] = 1 - 2 * (x * x + z * z); q[i + 8] = 2 * (y * z + w * x); q[i + 9] = 2 * (x * z + w * y); q[i + 10] = 2 * (y * z - w * x); q[i + 11] = 1 - 2 * (x * x + y * y);
                if (m == Mallas.TEJADO || m == Mallas.CUNA) { up = -.45f * sy; sy *= .5f; } if (m == Mallas.CONO || m == Mallas.PINCHO) { up = -.3f * sy; sx *= .6f; sz *= .6f; sy *= .7f; } if (m == Mallas.COPA || m == Mallas.PALMA) { sx *= .8f; sy *= .7f; sz *= .8f; } if (m == Mallas.PENA || m == Mallas.PENA2) { sx *= .9f; sy *= .9f; sz *= .9f; }
                q[i] = d[o] + q[i + 6] * up; q[i + 1] = d[o + 1] + q[i + 7] * up; q[i + 2] = d[o + 2] + q[i + 8] * up; q[i + 12] = Math.max(sx, .01f); q[i + 13] = Math.max(sy, .01f); q[i + 14] = Math.max(sz, .01f); q[i + 15] = tipo;
                int c4 = Math.max(0, Math.min(Mat.FILE.length - 1, (int) (d[o + 3] + .5f))) * 4; float t = MEDIA[c4 + 3]; for (int j = 0; j < 3; j++) { q[i + 16 + j] = Math.min(.9f, (float) Math.pow(MEDIA[c4 + j] * (1 - t + t * d[o + 12 + j]), .82)); q[i + 19 + j] = chico ? 0 : d[o + 12 + j] * glow * BRILLO; }
            }
        }
        return n;
    }
    /** The boxes that stand for a loose mesh. */
    private static int cajas(float[] b, float[] d, int o, float[][] g, int n, float min) {
        float x = d[o + 4], y = d[o + 5], z = d[o + 6], w = d[o + 7]; int c4 = Math.max(0, Math.min(Mat.FILE.length - 1, (int) (d[o + 3] + .5f))) * 4; float t = MEDIA[c4 + 3];
        for (int k = 0; k < b.length; k += 6) {
            if (Math.max(b[k + 3], Math.max(b[k + 4], b[k + 5])) < min) continue; if ((n + 1) * S > g[0].length) g[0] = java.util.Arrays.copyOf(g[0], g[0].length * 2); float[] q = g[0]; int i = n++ * S;
            q[i + 3] = 1 - 2 * (y * y + z * z); q[i + 4] = 2 * (x * y + w * z); q[i + 5] = 2 * (x * z - w * y); q[i + 6] = 2 * (x * y - w * z); q[i + 7] = 1 - 2 * (x * x + z * z); q[i + 8] = 2 * (y * z + w * x); q[i + 9] = 2 * (x * z + w * y); q[i + 10] = 2 * (y * z - w * x); q[i + 11] = 1 - 2 * (x * x + y * y);
            for (int j = 0; j < 3; j++) { q[i + j] = d[o + j] + q[i + 3 + j] * b[k] + q[i + 6 + j] * b[k + 1] + q[i + 9 + j] * b[k + 2]; q[i + 12 + j] = Math.max(b[k + 3 + j], .01f); q[i + 16 + j] = Math.min(.9f, (float) Math.pow(MEDIA[c4 + j] * (1 - t + t * d[o + 12 + j]), .82)); q[i + 19 + j] = 0; } q[i + 15] = 0;
        }
        return n;
    }
    /** What glows gives more light than it seems on the screen, where white cannot be brighter. */
    static final float BRILLO = 2.2f;
    /** 0 box, 1 ellipsoid, 2 cylinder, -1 lets the light through. */
    private static int forma(Mesh m) {
        if (m == Mallas.CAJA || m == Mallas.TEJADO || m == Mallas.CUNA || m == Mallas.MEDIO || m == Mallas.BANCO) return 0; if (m == Mallas.ESFERA || m == Mallas.PENA || m == Mallas.PENA2 || m == Mallas.COPA || m == Mallas.CAPSULA) return 1; if (m == Mallas.CILINDRO || m == Mallas.TRONCO || m == Mallas.BARRIL || m == Mallas.CONO || m == Mallas.PINCHO) return 2; return -1;
    }

    /** Called before drawing: notices a new set, takes note of what has moved and sends the new light to the graphics card. */
    void mira(Renderer r) {
        if (!activo || r.quality < 0) return; latido = System.nanoTime(); GL g = GL.gl;
        if (tex[0] == 0) for (int i = 0; i < 3; i++) { tex[i] = g.texture(); g.bindTexture(GL.TEX3D, tex[i]); g.image3D(GL.TEX3D, 0, GL.RGBA16F, NX, NY, NZ, GL.RGBA, GL.FLOAT, null); g.param(GL.TEX3D, GL.MIN, GL.LINEAR); g.param(GL.TEX3D, GL.MAG, GL.LINEAR); g.param(GL.TEX3D, GL.WRAP_S, GL.CLAMP); g.param(GL.TEX3D, GL.WRAP_T, GL.CLAMP); g.param(GL.TEX3D, GL.WRAP_R, GL.CLAMP); java.util.Arrays.fill(sucia, true); completa = false; }
        boolean nuevo = r.statics != de || nEst != r.statics.size();
        if (nuevo) { de = r.statics; nEst = de.size(); empieza(r); }
        else if (latido - tFoto > 700_000_000L && r.quality > 0 && hecho > 0) { tFoto = latido; if (pendiente == null) pendiente = foto(r, false); }
        if (nuevo || espera) { long t = System.nanoTime(); while (hecho < (espera ? 3 : 1) && System.nanoTime() - t < (espera ? 60_000_000_000L : 260_000_000L)) try { Thread.sleep(2); } catch (InterruptedException e) { break; } }
        if (nuevo) completa = false; boolean toda = nuevo || espera || !completa && hecho > 0;
        if (nuevo) { fuerza = hecho > 0 ? 1 : 0; ojo = -1; } else if (hecho > 0 && fuerza < 1) fuerza = Math.min(1, fuerza + Math.max(0, Math.min(.1f, r.time - tAnt)) * 1.6f); ojo(r, Math.max(0, Math.min(.1f, r.time - tAnt))); tAnt = r.time;
        int c = 0; for (int i = 0; i < NZ && c < (toda ? NZ : 3); i++) { int z = (turno + i) % NZ; if (!sucia[z]) continue; sucia[z] = false; sube(z); c++; if (c == 1) prim = z; } if (c > 0) turno = (prim + c) % NZ; if (hecho > 0) completa = true;
    }
    /** How much of the bounced light is shown: it comes in slowly if it was not ready on time. */
    float fuerza; private float tAnt; private boolean completa;
    /** The eye gets used to dark rooms: what the exposure is multiplied by. */
    public float ojo = 1; private float normal; private final V antP = new V(), antF = new V(0, 0, -1);
    private void ojo(Renderer r, float dt) {
        if (hecho == 0) { ojo = 1; return; } if (ojo < 0 || normal <= 0) { float[] m = new float[NX * NZ]; int n = 0; for (int z = 0; z < NZ; z++) for (int x = 0; x < NX; x++) { int i = (z * NY + 2) * NX + x; if (malo[i] == 0) m[n++] = luz[i * 12] * .3f + luz[i * 12 + 1] * .59f + luz[i * 12 + 2] * .11f; } java.util.Arrays.sort(m, 0, n); normal = n == 0 ? .3f : m[n * 6 / 10]; }
        float c = 0; V q = new V(); for (int i = 0; i < 4; i++) c += (float) Math.log(Math.max(1e-4f, claridad(q.set(r.cam.pos).mad(r.cam.fwd, i * 1.6f)))) * .25f; c = (float) Math.exp(c);
        boolean corte = antP.dist(r.cam.pos) > 3f || antF.dot(r.cam.fwd) < .4f; antP.set(r.cam.pos); antF.set(r.cam.fwd);   // another shot of the film: the eye does not walk there
        float k = V.clamp((float) Math.pow(normal / Math.max(c, 1e-4f), .36), .88f, 2.3f); if (r.env.noche()) k = 1 + (k - 1) * .35f; if (ojo < 0 || espera || corte) ojo = k; else ojo += (k - ojo) * V.damp(k > ojo ? 1.6f : 3f, dt);
    }
    /** For the tests: how things stand. */
    public String estado(Renderer r) { V p = new V(r.cam.pos).mad(r.cam.fwd, 3); float[] z = r.env.horizon, g = r.env.ground, y = r.env.zenith; return String.format(java.util.Locale.ROOT, "calidad %d, activo %s, fuerza %.2f, pasadas %d, ojo %.2f, normal %.4f, claridad a 0/3 m %.4f %.4f, plana %.4f, dentro %.2f %.2f %.2f", r.quality, activo, fuerza, hecho, ojo, normal, claridad(r.cam.pos), claridad(p), (g[1] + (z[1] + y[1]) * .5f) * .5f, (p.x - ox) / (cx * NX), (p.y - oy) / (cy * NY), (p.z - oz) / (cz * NZ)); }
    final int[] tex = new int[3]; private int turno, prim, nEst = -1; private FloatBuffer f; private ByteBuffer fb;
    /** The context was lost. */
    void olvida() { tex[0] = tex[1] = tex[2] = 0; }
    private void sube(int z) {
        if (fb == null) { fb = ByteBuffer.allocateDirect(NX * NY * 16).order(ByteOrder.nativeOrder()); f = fb.asFloatBuffer(); } int o = z * NX * NY * 12;
        for (int t = 0; t < 3; t++) { f.clear(); for (int i = 0; i < NX * NY; i++) { int k = o + i * 12; if (t == 0) f.put(luz[k]).put(luz[k + 1]).put(luz[k + 2]).put(luz[k + 3]); else f.put(luz, k + t * 4, 4); } fb.clear(); GL.gl.bindTexture(GL.TEX3D, tex[t]); GL.gl.sub3D(GL.TEX3D, 0, 0, 0, z, NX, NY, 1, GL.RGBA, GL.FLOAT, fb); }
    }
    void uniformes(Renderer r, int p, int u0) {
        GL g = GL.gl; for (int i = 0; i < 3; i++) { g.active(u0 + i); g.bindTexture(GL.TEX3D, tex[i]); }
    }

    private Mundo foto(Renderer r, boolean todo) {
        Mundo w = new Mundo(); float[][] g = {fijas}; int n = nFijas; if (todo) { g[0] = new float[S * 1500]; Mundo q = new Mundo(); n = nFijas = copia(r.statics, g, 0, .30f, q); fijas = g[0]; focosFijos = q.focos; nFocos = q.nf; } g[0] = java.util.Arrays.copyOf(fijas, Math.max(fijas.length, (n + 300) * S)); w.focos = focosFijos.clone(); w.nf = nFocos; n = copia(r.dyn, g, n, .40f, w); w.g = g[0]; w.n = n; if (r.env.water > -1e8f) { if ((n + 1) * S > w.g.length) w.g = java.util.Arrays.copyOf(w.g, w.g.length + S); float[] a = {0, r.env.water - 1, 0, 1, 0, 0, 0, 1, 0, 0, 0, 1, 700, 1, 700, 0, r.env.waterColor[0] * .5f + .02f, r.env.waterColor[1] * .5f + .03f, r.env.waterColor[2] * .5f + .04f, 0, 0, 0}; System.arraycopy(a, 0, w.g, n * S, S); w.n++; }
        // lamps, but not the flashes: only those that were already there a moment ago
        float[] l = new float[r.luces() * 7]; int c = 0; float[] ahora = new float[l.length]; for (int i = 0; i < r.luces(); i++) { float[] q = r.luz(i); System.arraycopy(q, 0, ahora, i * 7, 7); boolean ya = todo; for (int k = 0; k < antes.length && !ya; k += 7) ya = Math.abs(antes[k] - q[0]) + Math.abs(antes[k + 1] - q[1]) + Math.abs(antes[k + 2] - q[2]) < .05f; if (ya) System.arraycopy(q, 0, l, c++ * 7, 7); } antes = ahora; w.luces = l; w.nl = c;
        if (todo) w.arbol(); return w;
    }
    private float[] fijas, focosFijos; private int nFijas, nFocos; private volatile Mundo pendiente;

    private void empieza(Renderer r) {
        final int mia = ++obra; hecho = 0; tFoto = System.nanoTime(); final Mundo w = foto(r, true); mundo = w; pendiente = null; env = r.env; float cp = (float) Math.cos(env.sunPitch); sol.set((float) Math.sin(env.sunYaw) * cp, (float) Math.sin(env.sunPitch), (float) Math.cos(env.sunYaw) * cp).norm();
        // the grid covers where the pieces are, leaving out the backdrop
        float[] xs = new float[w.n], zs = new float[w.n]; int n = 0; for (int i = 0; i < w.n; i++) { float[] q = w.g; int o = i * S; if (Math.max(q[o + 12], q[o + 14]) > 20 || Math.abs(q[o]) > 60 || Math.abs(q[o + 2]) > 70) continue; xs[n] = q[o]; zs[n++] = q[o + 2]; }
        java.util.Arrays.sort(xs, 0, n); java.util.Arrays.sort(zs, 0, n); float x0 = n < 8 ? -20 : xs[n / 25] - 4, x1 = n < 8 ? 20 : xs[n - 1 - n / 25] + 4, z0 = n < 8 ? -20 : zs[n / 25] - 4, z1 = n < 8 ? 20 : zs[n - 1 - n / 25] + 4;
        cx = V.clamp((x1 - x0) / (NX - 1), 1.0f, 1.7f); cz = V.clamp((z1 - z0) / (NZ - 1), 1.0f, 1.7f); cy = 1.25f; ox = (x0 + x1) * .5f - cx * (NX - 1) * .5f; oz = (z0 + z1) * .5f - cz * (NZ - 1) * .5f; oy = r.env.water > -1e8f ? r.env.water + .15f : -.95f;
        final float[] l = new float[N * 12]; final byte[] m = new byte[N]; final float[] p = new float[N]; luz = l; malo = m; peso = p;
        final AtomicInteger sig = new AtomicInteger(), fase = new AtomicInteger(), listos = new AtomicInteger(); final int nh = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() - 1)); final long t0 = System.nanoTime(); final long[] rs = {0}; hilos = new Thread[nh];
        final java.util.concurrent.CyclicBarrier junta = new java.util.concurrent.CyclicBarrier(nh, new Runnable() { @Override public void run() { int q = fase.incrementAndGet(); sig.set(0); rellena(l, m); java.util.Arrays.fill(sucia, true); hecho = q; if (q == 1) msPrimera = (System.nanoTime() - t0) / 1e6f; } });
        for (int h = 0; h < nh; h++) {
            final int yo = h; Thread t = new Thread("luz" + h) { @Override public void run() { try { trabaja(mia, yo, l, m, p, sig, fase, junta); } catch (InterruptedException | java.util.concurrent.BrokenBarrierException e) { /* another set */ } } };
            t.setDaemon(true); t.setPriority(Thread.NORM_PRIORITY - 1); hilos[h] = t; t.start();
        }
    }
    private void trabaja(int mia, int yo, float[] l, byte[] m, float[] p, AtomicInteger sig, AtomicInteger fase, java.util.concurrent.CyclicBarrier junta) throws InterruptedException, java.util.concurrent.BrokenBarrierException {
        Rayo r = new Rayo(); float[] o = new float[12], e = new float[3];
        // the whole set: a rough pass, then two more with the light that has already bounced
        for (int f = 0; f < 3; f++) {
            Mundo w = mundo; float[] d = direcciones(f == 0 ? 24 : 48, f * .7f);
            for (int z; (z = sig.getAndIncrement()) < NZ; ) { if (mia != obra) { junta.reset(); return; } for (int i = z * NX * NY; i < (z + 1) * NX * NY; i++) sonda(w, r, l, m, p, i, d, o, e, f == 0 ? 1 : .67f, f == 0); }
            junta.await();
        }
        rayos += r.lanzados; if (yo != 0) return;
        // one thread stays, renewing what is near the camera
        java.util.Random az = new java.util.Random(5); while (mia == obra) {
            if (System.nanoTime() - latido > 400_000_000L || parado) { synchronized (llave) { llave.wait(60); } continue; }
            long t0 = System.nanoTime(); Mundo w = pendiente; if (w != null) { w.arbol(); mundo = w; pendiente = null; } else w = mundo; float[] d = direcciones(40, az.nextFloat() * 6.28f); float bx = (camX - ox) / cx, by = (camY - oy) / cy, bz = (camZ - oz) / cz;
            for (int q = 0; q < 60; q++) { int x = Math.round(bx + (float) az.nextGaussian() * 7), y = Math.round(by + (float) az.nextGaussian() * 2.5f), z = Math.round(bz + (float) az.nextGaussian() * 7); if (x < 0 || y < 0 || z < 0 || x >= NX || y >= NY || z >= NZ) continue; int i = (z * NY + y) * NX + x; sonda(w, r, l, m, p, i, d, o, e, .3f, false); if (m[i] != 0) vecina(l, m, i); sucia[z] = true; }
            Thread.sleep(Math.max(10, Math.min(120, (System.nanoTime() - t0) / 250000)));         // a fifth of one core at most
        }
    }
    volatile float camX, camY, camZ; public volatile boolean parado;

    private static float[] direcciones(int n, float giro) { float[] d = new float[n * 3]; for (int i = 0; i < n; i++) { double y = 1 - (2 * i + 1.0) / n, a = i * 2.399963 + giro, s = Math.sqrt(1 - y * y); d[i * 3] = (float) (Math.cos(a) * s); d[i * 3 + 1] = (float) y; d[i * 3 + 2] = (float) (Math.sin(a) * s); } return d; }

    /** Works out one probe and mixes it with what it had. */
    private void sonda(Mundo w, Rayo r, float[] l, byte[] m, float[] p, int i, float[] d, float[] o, float[] e, float k, boolean primera) {
        int x = i % NX, y = i / NX % NY, z = i / (NX * NY); float px = ox + x * cx, py = oy + y * cy, pz = oz + z * cz; if (r.dentro(w, px, py, pz)) {
            // buried: tries a little higher, where the floor ends
            if (r.dentro(w, px, py + cy * .55f, pz)) { m[i] = 1; return; } py += cy * .55f; } m[i] = 0;
        java.util.Arrays.fill(o, 0); int n = d.length / 3; float sx = sol.x, sy = sol.y, sz = sol.z; Ambiente v = env;
        for (int q = 0; q < d.length; q += 3) {
            float dx = d[q], dy = d[q + 1], dz = d[q + 2], cr, cg, cb;
            if (r.lanza(w, px, py, pz, dx, dy, dz, 90, false)) {
                float t = r.t, hx = px + dx * t, hy = py + dy * t, hz = pz + dz * t, nx = r.nx, ny = r.ny, nz = r.nz; int s = r.que * S; float[] g = w.g; float ar = g[s + 16], ag = g[s + 17], ab = g[s + 18]; cr = g[s + 19]; cg = g[s + 20]; cb = g[s + 21];
                float nl = nx * sx + ny * sy + nz * sz, lr = 0, lg = 0, lb = 0; float qx = hx + nx * .03f, qy = hy + ny * .03f, qz = hz + nz * .03f; if (nl > 0 && v.sun[0] + v.sun[1] + v.sun[2] > .02f && !r.lanza(w, qx, qy, qz, sx, sy, sz, 80, true)) { lr = v.sun[0] * nl; lg = v.sun[1] * nl; lb = v.sun[2] * nl; }
                for (int j = 0; j < w.nl; j++) { float[] u = w.luces; int c = j * 7; float ax = u[c] - hx, ay = u[c + 1] - hy, az = u[c + 2] - hz, d2 = ax * ax + ay * ay + az * az, R2 = u[c + 3] * u[c + 3]; if (d2 > R2) continue; float dd = (float) Math.sqrt(d2), c0 = (ax * nx + ay * ny + az * nz) / Math.max(dd, .01f); if (c0 <= 0) continue; float at = 1 - d2 / R2; at = at * at / (.35f + d2) * c0; if (at * (u[c + 4] + u[c + 5] + u[c + 6]) < .01f) continue; if (dd > .5f && r.lanza(w, qx, qy, qz, ax / dd, ay / dd, az / dd, dd - .35f, true)) continue; lr += u[c + 4] * at; lg += u[c + 5] * at; lb += u[c + 6] * at; }
                if (primera) { float a = .30f * (.5f + .5f * ny); lr += a * (v.horizon[0] + v.zenith[0]); lg += a * (v.horizon[1] + v.zenith[1]); lb += a * (v.horizon[2] + v.zenith[2]); } else { mira(l, hx, hy, hz, nx, ny, nz, e); lr += e[0]; lg += e[1]; lb += e[2]; }
                cr += ar * lr; cg += ag * lg; cb += ab * lb;
            } else { float h = dy, a = liso(-.05f, .55f, h), b = liso(-.12f, .10f, h); cr = v.ground[0] + (v.horizon[0] + (v.zenith[0] - v.horizon[0]) * a - v.ground[0]) * b; cg = v.ground[1] + (v.horizon[1] + (v.zenith[1] - v.horizon[1]) * a - v.ground[1]) * b; cb = v.ground[2] + (v.horizon[2] + (v.zenith[2] - v.horizon[2]) * a - v.ground[2]) * b; }
            o[0] += cr; o[1] += cg; o[2] += cb; o[3] += cr * dx; o[4] += cr * dy; o[5] += cr * dz; o[6] += cg * dx; o[7] += cg * dy; o[8] += cg * dz; o[9] += cb * dx; o[10] += cb * dy; o[11] += cb * dz;
        }
        float[] u = w.focos; for (int j = 0; j < w.nf; j++) {
            int c = j * 7; float ax = u[c] - px, ay = u[c + 1] - py, az = u[c + 2] - pz, d2 = ax * ax + ay * ay + az * az; if (u[c + 6] < d2 * .006f) continue; float dd = (float) Math.sqrt(d2 + 1e-4f); ax /= dd; ay /= dd; az /= dd; if (dd > .7f && r.lanza(w, px, py, pz, ax, ay, az, dd - .45f, true)) continue;
            float e2 = n / (12.566f * Math.max(d2, .35f)); for (int h = 0; h < 3; h++) { float a = u[c + 3 + h] * e2; o[h] += a; o[3 + h * 3] += a * ax; o[4 + h * 3] += a * ay; o[5 + h * 3] += a * az; }
        }
        int b = i * 12; for (int j = 0; j < 12; j++) { float a = o[j] * (j < 3 ? 1f : 3f) / n; l[b + j] += (a - l[b + j]) * k; }
    }
    private static float liso(float a, float b, float x) { x = (x - a) / (b - a); x = x < 0 ? 0 : (x > 1 ? 1 : x); return x * x * (3 - 2 * x); }

    /** The probes inside walls copy their neighbours, so that they do not darken what is beside them. */
    private static void rellena(float[] l, byte[] m) { for (int v = 0; v < 2; v++) { byte[] a = m.clone(); for (int i = 0; i < N; i++) if (a[i] == 1 && vecina(l, a, i)) m[i] = 2; } }
    private static boolean vecina(float[] l, byte[] m, int i) {
        int x = i % NX, y = i / NX % NY, z = i / (NX * NY), c = 0; float[] s = new float[12]; for (int dz = -1; dz <= 1; dz++) for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) { int a = x + dx, b = y + dy, d = z + dz; if (a < 0 || b < 0 || d < 0 || a >= NX || b >= NY || d >= NZ) continue; int k = (d * NY + b) * NX + a; if (k == i || m[k] == 1) continue; c++; for (int j = 0; j < 12; j++) s[j] += l[k * 12 + j]; }
        if (c == 0) return false; for (int j = 0; j < 12; j++) l[i * 12 + j] = s[j] / c; return true;
    }
    /** Light that arrives at a point of a surface with normal n. */
    private void mira(float[] l, float x, float y, float z, float nx, float ny, float nz, float[] o) {
        float fx = V.clamp((x + nx * .5f - ox) / cx, 0, NX - 1.001f), fy = V.clamp((y + ny * .5f - oy) / cy, 0, NY - 1.001f), fz = V.clamp((z + nz * .5f - oz) / cz, 0, NZ - 1.001f); int ix = (int) fx, iy = (int) fy, iz = (int) fz; fx -= ix; fy -= iy; fz -= iz; o[0] = o[1] = o[2] = 0;
        for (int c = 0; c < 8; c++) { float w = ((c & 1) == 0 ? 1 - fx : fx) * ((c & 2) == 0 ? 1 - fy : fy) * ((c & 4) == 0 ? 1 - fz : fz); int b = (((iz + (c >> 2)) * NY + iy + (c >> 1 & 1)) * NX + ix + (c & 1)) * 12; for (int j = 0; j < 3; j++) o[j] += w * Math.max(0, l[b + j] + .667f * (l[b + 3 + j * 3] * nx + l[b + 4 + j * 3] * ny + l[b + 5 + j * 3] * nz)); }
    }
    /** How bright it is around a point (for the exposure). */
    public float claridad(V p) { if (hecho == 0) return -1; float[] o = new float[3]; float s = 0; for (int i = 0; i < 3; i++) { mira(luz, p.x, p.y, p.z, 0, i - 1, 0, o); s += o[0] * .3f + o[1] * .59f + o[2] * .11f; } return s / 3; }
}
