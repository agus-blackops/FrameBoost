package wallop.gfx;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * Sheet metal: the panels of a car, and boxes and cylinders of metal, with enough points to bend them. Every blow is kept as eight
 * numbers, so the same dents can be made again from a film can. The points are in the space of the whole thing, not of the panel.
 */
public final class Chapa {
    private Chapa() { }
    /** Kinds of blow: something small, which leaves a bowl, and something flat, which crushes everything it meets. */
    public static final float BOLA = 0, PLANO = 1;
    /** Panels of the car. */
    public static final int ALETA_I = 0, ALETA_D = 1, PUERTA_I = 2, PUERTA_D = 3, CUARTO_I = 4, CUARTO_D = 5, CAPO = 6, MALETERO = 7, FRENTE = 8, TRASERA = 9, TECHO = 10;

    // ------------------------------------------------------------------------------ the car, whole ----

    private static float s(float a, float b, float x) { x = Math.max(0, Math.min(1, (x - a) / (b - a))); return x * x * (3 - 2 * x); }
    /** Height of the bonnet, the doors and the boot along the car (the front is at -Z). */
    static float alto(float z) { return z < -.70f ? .15f + .125f * s(-2.05f, -.70f, z) : z < 1.16f ? .285f : .29f - .05f * s(1.16f, 2.05f, z); }
    private static float bajo(float z) { float a = Math.abs(z), y = -.31f + Math.max(0, a - 1.78f) * .30f, zc = z < 0 ? -1.28f : 1.28f, d = z - zc, R = .435f; if (Math.abs(d) < R) y = Math.max(y, -.33f + (float) Math.sqrt(R * R - d * d)); return y; }
    private static float ancho(float z, float y) { float a = Math.abs(z), w = .90f, k = Math.max(0, (a - 1.50f) / .53f); w -= .15f * k * k; float t = (y + .06f) / .34f; w -= t > 0 ? .055f * t * t : .035f * t * t; float zc = z < 0 ? -1.28f : 1.28f, d = Math.abs((float) Math.hypot(z - zc, y + .33f) - .46f); return w + .016f * Math.max(0, 1 - d / .10f); }
    /** Points of a panel, [along][across]; the outside is where along x across points to. */
    private static float[][][] hoja(int id) {
        int n, m; float[][][] p; boolean lado = id < 6; int e = (id & 1) == 0 ? -1 : 1;
        if (lado) { float a = id < 2 ? -2.0f : id < 4 ? -.735f : .425f, b = id < 2 ? -.75f : id < 4 ? .41f : 2.0f; n = Math.round((b - a) / .075f); m = 7; p = new float[n + 1][m + 1][]; for (int i = 0; i <= n; i++) for (int j = 0; j <= m; j++) { float z = a + (b - a) * i / n, y0 = bajo(z), y1 = alto(z), y = y0 + (y1 - y0) * j / m; p[i][e > 0 ? m - j : j] = new float[]{e * ancho(z, y), y, z}; } return p; }
        if (id == CAPO || id == MALETERO || id == TECHO) { float a = id == CAPO ? -1.99f : id == MALETERO ? 1.235f : -.40f, b = id == CAPO ? -.735f : id == MALETERO ? 1.995f : 1.0f; n = Math.round((b - a) / .10f); m = 12; p = new float[n + 1][m + 1][]; for (int i = 0; i <= n; i++) for (int j = 0; j <= m; j++) { float z = a + (b - a) * i / n, u = 2f * j / m - 1, w = id == TECHO ? .665f - .03f * Math.abs(z - .3f) : ancho(z, alto(z)) - .012f, y = id == TECHO ? .775f + .035f * (1 - u * u * u * u) - .03f * (z - .3f) * (z - .3f) : alto(z) + .045f * (1 - u * u * u * u) - (id == CAPO ? .012f * (float) Math.exp(-Math.pow((Math.abs(u) - .55f) * 9, 2)) : 0); p[i][j] = new float[]{w * u, y, z}; } return p; }
        int q = id == FRENTE ? -1 : 1; n = 14; m = 5; p = new float[n + 1][m + 1][]; for (int i = 0; i <= n; i++) for (int j = 0; j <= m; j++) { float u = 2f * i / n - 1, y0 = -.225f, y1 = alto(q * 2.0f), y = y0 + (y1 - y0) * j / m, x = u * ancho(2.0f, y), z = q * (2.035f - .06f * u * u - .025f * (float) Math.pow(2f * j / m - 1, 2)); p[q < 0 ? n - i : i][j] = new float[]{x, y, z}; } return p;
    }

    // --------------------------------------------------------------------------------- the blows ----

    private static float azar(int a, int b, int c) { int h = a * 374761393 + b * 668265263 + c * 1274126177; h = (h ^ h >>> 13) * 1274126177; return ((h ^ h >>> 16) & 0xFFFFFF) / (float) 0x7FFFFF - 1; }
    private static float ruido(float x, float y, float z) { int i = (int) Math.floor(x), j = (int) Math.floor(y), k = (int) Math.floor(z); x -= i; y -= j; z -= k; x = x * x * (3 - 2 * x); y = y * y * (3 - 2 * y); z = z * z * (3 - 2 * z); float o = 0; for (int c = 0; c < 8; c++) o += azar(i + (c & 1), j + (c >> 1 & 1), k + (c >> 2)) * ((c & 1) == 0 ? 1 - x : x) * ((c >> 1 & 1) == 0 ? 1 - y : y) * ((c >> 2) == 0 ? 1 - z : z); return o; }
    /** Moves a point as the blows did. d: kind, place, push and reach of each one. */
    public static void golpea(float[] p, float[] d) {
        float ox = p[0], oy = p[1], oz = p[2];
        for (int k = 0; k + 7 < d.length; k += 8) {
            float dx = p[0] - d[k + 1], dy = p[1] - d[k + 2], dz = p[2] - d[k + 3], a = d[k + 4], b = d[k + 5], c = d[k + 6], r = d[k + 7], L = (float) Math.sqrt(a * a + b * b + c * c); if (L < 1e-4f) continue;
            if (d[k] == BOLA) { float q = 1 - (dx * dx + dy * dy + dz * dz) / (r * r); if (q <= 0) continue; q *= q; float n = 1 + .45f * ruido(p[0] * 9, p[1] * 9, p[2] * 9); p[0] += a * q * n; p[1] += b * q * n; p[2] += c * q * n; continue; }
            float ux = a / L, uy = b / L, uz = c / L, h = dx * ux + dy * uy + dz * uz, lx = dx - ux * h, ly = dy - uy * h, lz = dz - uz * h, w = 1 - s(r * .55f, r, (float) Math.sqrt(lx * lx + ly * ly + lz * lz)); if (w <= 0 || h > 3 * L) continue;
            float m = h < L ? (L - h) * .84f : L * .30f * (1 - (h - L) / (2 * L)); if (h < L) m += L * .10f; float n = ruido(p[0] * 7, p[1] * 7, p[2] * 7), arr = .5f + .5f * (float) Math.sin(h / L * 7 + n * 2), bk = Math.max(0, 1 - Math.abs(h - L) / (1.6f * L)); p[0] += ux * m * w; p[1] += uy * m * w; p[2] += uz * m * w;
            // the metal that does not fit any more folds upwards and outwards
            if (Math.abs(uy) < .7f) { p[1] += L * .34f * w * bk * arr * s(.05f, .22f, oy); if (Math.abs(uz) > .7f) p[0] += Math.signum(ox) * L * .20f * w * bk * n * s(.55f, .8f, Math.abs(ox)); } else p[0] += L * .2f * w * n;
        }
        float mx = p[0] - ox, my = p[1] - oy, mz = p[2] - oz, l = (float) Math.sqrt(mx * mx + my * my + mz * mz), t = .52f; if (l > t) { p[0] = ox + mx * t / l; p[1] = oy + my * t / l; p[2] = oz + mz * t / l; }
    }

    // --------------------------------------------------------------------------------- the meshes ----

    private static final class M {
        final ArrayList<float[]> v = new ArrayList<>(); final ArrayList<float[]> o = new ArrayList<>(); final ArrayList<int[]> t = new ArrayList<>(); final float tile, gira; M(int mat, boolean gira) { tile = Mat.PAR[mat * 4]; this.gira = gira ? 1 : 0; }
        int pon(float[] base, float[] p, float u, float w, float claro) { v.add(new float[]{p[0], p[1], p[2], 0, 0, 0, gira, claro, 0, u / tile, w / tile}); o.add(base); return v.size() - 1; }
        void quad(int a, int b, int c, int d) { t.add(new int[]{a, b, c}); t.add(new int[]{a, c, d}); }
        /** Normals: points that were at the same place share them, but not across sharp edges (grupo). */
        Mesh haz(int[] grupo, float[] cajas) {
            HashMap<String, float[]> m = new HashMap<>(); String[] k = new String[v.size()]; for (int i = 0; i < k.length; i++) { float[] b = o.get(i); k[i] = Math.round(b[0] * 900) + "," + Math.round(b[1] * 900) + "," + Math.round(b[2] * 900) + "," + grupo[i]; }
            for (int[] q : t) { float[] a = v.get(q[0]), b = v.get(q[1]), c = v.get(q[2]); float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2], wx = c[0] - a[0], wy = c[1] - a[1], wz = c[2] - a[2], nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx; for (int i : q) { float[] n = m.get(k[i]); if (n == null) m.put(k[i], n = new float[3]); n[0] += nx; n[1] += ny; n[2] += nz; } }
            float[] f = new float[v.size() * 11]; for (int i = 0; i < k.length; i++) { float[] a = v.get(i), n = m.get(k[i]); if (n != null) { float l = (float) Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]) + 1e-12f; a[3] = n[0] / l; a[4] = n[1] / l; a[5] = n[2] / l; } System.arraycopy(a, 0, f, i * 11, 11); } int[] x = new int[t.size() * 3]; for (int i = 0; i < t.size(); i++) System.arraycopy(t.get(i), 0, x, i * 3, 3); return new Mesh(f, x, cajas);
        }
    }
    /** Box around a panel of the car: from and to. */
    public static float[] caja(int id) { float[] c = {1e9f, 1e9f, 1e9f, -1e9f, -1e9f, -1e9f}; for (float[][] r : hoja(id)) for (float[] x : r) for (int k = 0; k < 3; k++) { c[k] = Math.min(c[k], x[k]); c[k + 3] = Math.max(c[k + 3], x[k]); } return c; }
    /** A panel of the car with its blows. */
    public static Mesh panel(int id, float[] d, int mat) {
        float[][][] p = hoja(id); int n = p.length, m = p[0].length; M q = new M(mat, false); float[][][] f = new float[n][m][]; for (int i = 0; i < n; i++) for (int j = 0; j < m; j++) { f[i][j] = p[i][j].clone(); golpea(f[i][j], d); }
        ArrayList<Integer> g = new ArrayList<>(); int[][] a = new int[n][m], b = new int[n][m]; float e = .016f, signo = 0; { float[] x = p[n / 2][m / 2], y = p[n / 2 + 1 < n ? n / 2 + 1 : n / 2 - 1][m / 2], z = p[n / 2][m / 2 + 1]; float ux = y[0] - x[0], uy = y[1] - x[1], uz = y[2] - x[2], wx = z[0] - x[0], wy = z[1] - x[1], wz = z[2] - x[2]; float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx; signo = id < 6 ? nx * x[0] : id == FRENTE || id == TRASERA ? nz * x[2] : ny; }
        boolean giro = signo < 0; float cx = 0, cy = 0, cz = 0; for (float[][] r : f) for (float[] x : r) { cx += x[0]; cy += x[1]; cz += x[2]; } cx /= n * m; cy /= n * m; cz /= n * m;
        for (int s = 0; s < 2; s++) for (int i = 0; i < n; i++) for (int j = 0; j < m; j++) {
            float[] x = f[i][j]; if (s == 1) { float[] u0 = f[Math.max(0, i - 1)][j], u1 = f[Math.min(n - 1, i + 1)][j], w0 = f[i][Math.max(0, j - 1)], w1 = f[i][Math.min(m - 1, j + 1)]; float ux = u1[0] - u0[0], uy = u1[1] - u0[1], uz = u1[2] - u0[2], wx = w1[0] - w0[0], wy = w1[1] - w0[1], wz = w1[2] - w0[2], nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx, l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz) + 1e-9f; if (giro) l = -l; x = new float[]{x[0] - nx / l * e, x[1] - ny / l * e, x[2] - nz / l * e}; }
            float[] o = p[i][j]; float u = id < 6 ? o[2] : o[0], w = id < 6 ? -o[1] : id == FRENTE || id == TRASERA ? -o[1] : o[2]; (s == 0 ? a : b)[i][j] = q.pon(o, x, u, w, s == 0 ? 0 : -.55f); g.add(s);
        }
        for (int i = 0; i + 1 < n; i++) for (int j = 0; j + 1 < m; j++) { if (!giro) { q.quad(a[i][j], a[i + 1][j], a[i + 1][j + 1], a[i][j + 1]); q.quad(b[i][j], b[i][j + 1], b[i + 1][j + 1], b[i + 1][j]); } else { q.quad(a[i][j], a[i][j + 1], a[i + 1][j + 1], a[i + 1][j]); q.quad(b[i][j], b[i + 1][j], b[i + 1][j + 1], b[i][j + 1]); } }
        // the edge all round
        ArrayList<int[]> r = new ArrayList<>(); for (int i = 0; i < n; i++) r.add(new int[]{i, 0}); for (int j = 1; j < m; j++) r.add(new int[]{n - 1, j}); for (int i = n - 2; i >= 0; i--) r.add(new int[]{i, m - 1}); for (int j = m - 2; j > 0; j--) r.add(new int[]{0, j});
        for (int i = 0; i < r.size(); i++) { int[] x = r.get(i), y = r.get((i + 1) % r.size()); int k = q.v.size(); for (int[] z : new int[][]{x, y}) for (int s = 0; s < 2; s++) { float[] w = q.v.get((s == 0 ? a : b)[z[0]][z[1]]); q.pon(p[z[0]][z[1]], w, w[9] * q.tile, w[10] * q.tile, -.1f); g.add(10 + i); } if (!giro) q.quad(k, k + 1, k + 3, k + 2); else q.quad(k, k + 2, k + 3, k + 1); }
        int[] gg = new int[g.size()]; for (int i = 0; i < gg.length; i++) gg[i] = g.get(i); float[] c = {1e9f, 1e9f, 1e9f, -1e9f, -1e9f, -1e9f}; for (float[][] z : f) for (float[] x : z) for (int k = 0; k < 3; k++) { c[k] = Math.min(c[k], x[k]); c[k + 3] = Math.max(c[k + 3], x[k]); } return q.haz(gg, new float[]{(c[0] + c[3]) / 2, (c[1] + c[4]) / 2, (c[2] + c[5]) / 2, (c[3] - c[0]) / 2, (c[4] - c[1]) / 2, (c[5] - c[2]) / 2});
    }
    /** A box or a cylinder (along Y) of metal with its blows. t: place, turn (quaternion), half size and round edge in the space of the thing. */
    public static Mesh solido(boolean cil, float[] t, float[] d, int mat) {
        float sx = t[7], sy = t[8], sz = t[9], be = Math.min(t[10], .45f * Math.min(sx, Math.min(sy, sz))), paso = .10f; boolean largo = Mat.PAR[mat * 4 + 3] > .5f; M q = new M(mat, false); ArrayList<Integer> g = new ArrayList<>(); wallop.math.Q r = new wallop.math.Q().set(t[3], t[4], t[5], t[6]); wallop.math.V v = new wallop.math.V(); float[] c = {1e9f, 1e9f, 1e9f, -1e9f, -1e9f, -1e9f};
        if (cil) { int n = 20, m = Math.max(2, Math.min(16, Math.round(2 * sy / paso))); int[][] k = new int[n + 1][m + 1]; for (int i = 0; i <= n; i++) for (int j = 0; j <= m; j++) { double a = i * Math.PI * 2 / n; float x = (float) Math.cos(a) * sx, z = (float) Math.sin(a) * sz, y = -sy + 2 * sy * j / m; k[i][j] = punto(q, g, r, v, t, d, c, x, y, z, i * 2 * 3.1416f * sx / n, -y, 0); } for (int i = 0; i < n; i++) for (int j = 0; j < m; j++) q.quad(k[i][j], k[i][j + 1], k[i + 1][j + 1], k[i + 1][j]);
            for (int s = -1; s <= 1; s += 2) { int o = punto(q, g, r, v, t, d, c, 0, s * sy, 0, 0, 0, 3 + s); int[] e = new int[n + 1]; for (int i = 0; i <= n; i++) { double a = i * Math.PI * 2 / n; float x = (float) Math.cos(a) * sx, z = (float) Math.sin(a) * sz; e[i] = punto(q, g, r, v, t, d, c, x, s * sy, z, x, z, 3 + s); } for (int i = 0; i < n; i++) q.t.add(s > 0 ? new int[]{o, e[i + 1], e[i]} : new int[]{o, e[i], e[i + 1]}); } }
        else for (int f = 0; f < 6; f++) { int ax = f / 2, u = (ax + 1) % 3, w = (ax + 2) % 3; float[] h = {sx, sy, sz}; int sg = (f & 1) == 0 ? -1 : 1, n = Math.max(1, Math.min(14, Math.round(2 * h[u] / paso))), m = Math.max(1, Math.min(14, Math.round(2 * h[w] / paso))); float[] lu = lineas(h[u], be, n), lw = lineas(h[w], be, m); int[][] k = new int[lu.length][lw.length]; float[] p = new float[3]; for (int i = 0; i < lu.length; i++) for (int j = 0; j < lw.length; j++) { p[ax] = sg * h[ax]; p[u] = lu[i]; p[w] = lw[j]; float ex = 0, l = 0; float[] in = new float[3]; for (int z = 0; z < 3; z++) { in[z] = Math.max(-h[z] + be, Math.min(h[z] - be, p[z])); ex = p[z] - in[z]; l += ex * ex; } l = (float) Math.sqrt(l); if (l > 1e-6f) for (int z = 0; z < 3; z++) p[z] = in[z] + (p[z] - in[z]) * be / l;
                float uu = ax == 1 ? p[0] : ax == 0 ? p[2] : p[0], ww = ax == 1 ? p[2] : -p[1]; if (largo && (ax == 1 ? sz > sx : ax == 0 ? sy > sz : sy > sx)) { float z = uu; uu = ww; ww = z; } k[i][j] = punto(q, g, r, v, t, d, c, p[0], p[1], p[2], uu, ww, be < .004f ? f + 1 : 0); }
            for (int i = 0; i + 1 < lu.length; i++) for (int j = 0; j + 1 < lw.length; j++) if (sg > 0) q.quad(k[i][j], k[i + 1][j], k[i + 1][j + 1], k[i][j + 1]); else q.quad(k[i][j], k[i][j + 1], k[i + 1][j + 1], k[i + 1][j]); }
        int[] gg = new int[g.size()]; for (int i = 0; i < gg.length; i++) gg[i] = g.get(i); return q.haz(gg, new float[]{(c[0] + c[3]) / 2, (c[1] + c[4]) / 2, (c[2] + c[5]) / 2, (c[3] - c[0]) / 2, (c[4] - c[1]) / 2, (c[5] - c[2]) / 2});
    }
    private static float[] lineas(float h, float b, int n) { if (b < .004f) { float[] o = new float[n + 1]; for (int i = 0; i <= n; i++) o[i] = -h + 2 * h * i / n; return o; } float[] o = new float[n + 3]; o[0] = -h; o[n + 2] = h; for (int i = 0; i <= n; i++) o[i + 1] = -h + b + 2 * (h - b) * i / n; return o; }
    private static int punto(M q, ArrayList<Integer> g, wallop.math.Q r, wallop.math.V v, float[] t, float[] d, float[] c, float x, float y, float z, float u, float w, int gr) { r.rot(x, y, z, v); float[] b = {v.x + t[0], v.y + t[1], v.z + t[2]}, p = b.clone(); golpea(p, d); for (int k = 0; k < 3; k++) { c[k] = Math.min(c[k], p[k]); c[k + 3] = Math.max(c[k + 3], p[k]); } g.add(gr); return q.pon(b, p, u, w, 0); }
}
