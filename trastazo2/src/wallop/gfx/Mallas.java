package wallop.gfx;

import java.util.ArrayList;
import java.util.Random;

/** Unit meshes built by code. Everything fits in -1..1 and is scaled by its instance. */
public final class Mallas {
    private Mallas() { }
    public static Mesh CAJA, ESFERA, CILINDRO, CONO, TRONCO, CUNA, TORO, ANILLO, RUEDA, PENA, PENA2, COPA, PALMA, CAPSULA, BARRIL, BOTELLA, CUPULA, CARTEL, HOJA, VELA, TEJADO, MEDIO, PINCHO, CACTUS, CORONA, CASCO, TUBO, BANCO, DUELA;
    /** End of a broken board (it sticks out towards +X from a flat base), and lumps of wall. */
    public static final Mesh[] ASTILLA = new Mesh[4], LASCA = new Mesh[6];
    /** The top of a ball: a hill one metre around and ALTO high, that has to be scaled the same in every direction. */
    public static Mesh LOMA; public static final float ALTO = .2f;
    /** How many there are; the ones made later are loose. */
    static int FIJAS;

    private static final class B {
        final ArrayList<float[]> v = new ArrayList<>(); final ArrayList<int[]> t = new ArrayList<>();
        int add(float x, float y, float z, float nx, float ny, float nz, float u, float w) { return add(x, y, z, nx, ny, nz, 0, 0, 0, u, w); }
        int add(float x, float y, float z, float nx, float ny, float nz, float bx, float by, float bz, float u, float w) { v.add(new float[]{x, y, z, nx, ny, nz, bx, by, bz, u, w}); return v.size() - 1; }
        void tri(int a, int b, int c) { t.add(new int[]{a, b, c}); }
        void quad(int a, int b, int c, int d) { tri(a, b, c); tri(a, c, d); }
        /** Flat triangle with its own normal. */
        void flat(float[] a, float[] b, float[] c) {
            float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2], wx = c[0] - a[0], wy = c[1] - a[1], wz = c[2] - a[2];
            float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx, l = 1f / (float) Math.sqrt(nx * nx + ny * ny + nz * nz + 1e-20f);
            tri(add(a[0], a[1], a[2], nx * l, ny * l, nz * l, 0, 0), add(b[0], b[1], b[2], nx * l, ny * l, nz * l, 1, 0), add(c[0], c[1], c[2], nx * l, ny * l, nz * l, 1, 1));
        }
        void flat4(float[] a, float[] b, float[] c, float[] d) { flat(a, b, c); flat(a, c, d); }
        Mesh done(String n, boolean box, boolean wrap) {
            float[] f = new float[v.size() * 11]; int[] ix = new int[t.size() * 3];
            for (int i = 0; i < v.size(); i++) System.arraycopy(v.get(i), 0, f, i * 11, 11);
            for (int i = 0; i < t.size(); i++) System.arraycopy(t.get(i), 0, ix, i * 3, 3);
            return new Mesh(n, f, ix, box, wrap);
        }
        /** Joins vertices at the same place and smooths their normals. */
        void smooth() {
            for (float[] a : v) { a[3] = a[4] = a[5] = 0; }
            java.util.HashMap<String, float[]> m = new java.util.HashMap<>();
            for (int[] q : t) {
                float[] a = v.get(q[0]), b = v.get(q[1]), c = v.get(q[2]);
                float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2], wx = c[0] - a[0], wy = c[1] - a[1], wz = c[2] - a[2], nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx;
                for (int k : q) { String s = key(v.get(k)); float[] n = m.get(s); if (n == null) m.put(s, n = new float[3]); n[0] += nx; n[1] += ny; n[2] += nz; }
            }
            for (float[] a : v) { float[] n = m.get(key(a)); if (n == null) continue; float l = 1f / (float) Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2] + 1e-20f); a[3] = n[0] * l; a[4] = n[1] * l; a[5] = n[2] * l; }
        }
        private static String key(float[] a) { return Math.round(a[0] * 2000) + "," + Math.round(a[1] * 2000) + "," + Math.round(a[2] * 2000); }
    }

    private static Mesh box() {
        B b = new B(); int[][] c = new int[8][3];
        for (int i = 0; i < 8; i++) {
            float x = (i & 1) == 0 ? -1 : 1, y = (i & 2) == 0 ? -1 : 1, z = (i & 4) == 0 ? -1 : 1;
            c[i][0] = b.add(x, y, z, x, 0, 0, x, 0, 0, 0, 0); c[i][1] = b.add(x, y, z, 0, y, 0, 0, y, 0, 0, 0); c[i][2] = b.add(x, y, z, 0, 0, z, 0, 0, z, 0, 0);
        }
        face(b, c, 0, 2, 4, 1, 0); face(b, c, 1, 4, 1, 2, 1); face(b, c, 2, 1, 2, 4, 2);
        // edges: pairs of corners that differ in one axis
        for (int ax = 0; ax < 3; ax++) for (int i = 0; i < 8; i++) {
            if ((i >> ax & 1) == 1) continue;
            int j = i | 1 << ax, p = (ax + 1) % 3, q = (ax + 2) % 3;
            boolean flip = ((i >> p & 1) ^ (i >> q & 1)) == 1;
            if (flip) b.quad(c[i][p], c[j][p], c[j][q], c[i][q]); else b.quad(c[i][p], c[i][q], c[j][q], c[j][p]);
        }
        for (int i = 0; i < 8; i++) { boolean s = ((i & 1) ^ (i >> 1 & 1) ^ (i >> 2 & 1)) == 1; if (s) b.tri(c[i][0], c[i][1], c[i][2]); else b.tri(c[i][0], c[i][2], c[i][1]); }
        return b.done("caja", true, false);
    }
    private static void face(B b, int[][] c, int ax, int u, int v, int bit, int k) {
        b.quad(c[bit][k], c[bit | u][k], c[bit | u | v][k], c[bit | v][k]);
        b.quad(c[0][k], c[v][k], c[u | v][k], c[u][k]);
    }

    /** Surface of revolution from a profile of (radius, height) pairs, bottom to top. hard: creases sharper than 35 degrees. */
    private static Mesh lathe(String n, int seg, boolean hard, float... p) {
        B b = new B(); int m = p.length / 2; float len = 0f;
        for (int k = 0; k + 1 < m; k++) {
            float r0 = p[k * 2], y0 = p[k * 2 + 1], r1 = p[k * 2 + 2], y1 = p[k * 2 + 3], dr = r1 - r0, dy = y1 - y0, l = (float) Math.sqrt(dr * dr + dy * dy);
            if (l < 1e-6f) continue;
            float nr = dy / l, ny = -dr / l, ar = nr, ay = ny, br = nr, by = ny;
            float[] q = joint(p, k - 1, nr, ny, hard), s = joint(p, k + 1, nr, ny, hard);
            if (q != null) { ar = q[0]; ay = q[1]; } if (s != null) { br = s[0]; by = s[1]; }
            int base = b.v.size();
            for (int i = 0; i <= seg; i++) {
                double a = i * Math.PI * 2 / seg; float c = (float) Math.cos(a), sn = (float) Math.sin(a), u = i / (float) seg;
                b.add(c * r0, y0, sn * r0, c * ar, ay, sn * ar, u, -len); b.add(c * r1, y1, sn * r1, c * br, by, sn * br, u, -(len + l));
            }
            for (int i = 0; i < seg; i++) { int o = base + i * 2; if (r1 > 1e-5f) b.tri(o, o + 1, o + 3); if (r0 > 1e-5f) b.tri(o, o + 3, o + 2); }
            len += l;
        }
        return b.done(n, false, true);
    }
    private static float[] joint(float[] p, int k, float nr, float ny, boolean hard) {
        if (k < 0 || k + 1 >= p.length / 2) return null;
        float dr = p[k * 2 + 2] - p[k * 2], dy = p[k * 2 + 3] - p[k * 2 + 1], l = (float) Math.sqrt(dr * dr + dy * dy);
        if (l < 1e-6f) return null;
        float mr = dy / l, my = -dr / l;
        if (hard && mr * nr + my * ny < 0.80f) return null;
        mr += nr; my += ny; l = (float) Math.sqrt(mr * mr + my * my);
        return new float[]{mr / l, my / l};
    }
    private static float[] arc(int n, float a0, float a1) { float[] p = new float[(n + 1) * 2]; for (int i = 0; i <= n; i++) { double a = Math.toRadians(a0 + (a1 - a0) * i / n); p[i * 2] = Math.max(0f, (float) Math.cos(a)); p[i * 2 + 1] = (float) Math.sin(a); } return p; }

    private static Mesh ico(String n, int sub, long seed, float rough, float flat) {
        double t = (1 + Math.sqrt(5)) / 2; ArrayList<float[]> v = new ArrayList<>();
        double[][] s = {{-1, t, 0}, {1, t, 0}, {-1, -t, 0}, {1, -t, 0}, {0, -1, t}, {0, 1, t}, {0, -1, -t}, {0, 1, -t}, {t, 0, -1}, {t, 0, 1}, {-t, 0, -1}, {-t, 0, 1}};
        for (double[] d : s) { double l = Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]); v.add(new float[]{(float) (d[0] / l), (float) (d[1] / l), (float) (d[2] / l)}); }
        int[][] f = {{0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11}, {1, 5, 9}, {5, 11, 4}, {11, 10, 2}, {10, 7, 6}, {7, 1, 8}, {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9}, {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1}};
        for (int k = 0; k < sub; k++) {
            int[][] g = new int[f.length * 4][]; int o = 0;
            for (int[] q : f) { int a = mid(v, q[0], q[1]), b = mid(v, q[1], q[2]), c = mid(v, q[2], q[0]); g[o++] = new int[]{q[0], a, c}; g[o++] = new int[]{q[1], b, a}; g[o++] = new int[]{q[2], c, b}; g[o++] = new int[]{a, b, c}; }
            f = g;
        }
        Random r = new Random(seed); float[][] w = new float[9][]; for (int i = 0; i < 9; i++) w[i] = new float[]{(r.nextFloat() - .5f) * 5, (r.nextFloat() - .5f) * 5, (r.nextFloat() - .5f) * 5, r.nextFloat() * 6, 1f / (1 + i * 0.35f)};
        float mx = 0;
        for (float[] a : v) { float d = 0; for (int i = 0; i < 9; i++) d += Math.sin((a[0] * w[i][0] + a[1] * w[i][1] + a[2] * w[i][2]) * (1 + i * .4f) + w[i][3]) * w[i][4]; d = 1 + d * rough * .22f; if (flat > 0) d = Math.round(d / flat) * flat * .5f + d * .5f; a[0] *= d; a[1] *= d; a[2] *= d; mx = Math.max(mx, Math.max(Math.abs(a[0]), Math.max(Math.abs(a[1]), Math.abs(a[2])))); }
        B b = new B();
        for (int[] q : f) { int[] id = new int[3]; for (int i = 0; i < 3; i++) { float[] a = v.get(q[i]); id[i] = b.add(a[0] / mx, a[1] / mx, a[2] / mx, 0, 0, 0, 0, 0); } b.tri(id[0], id[1], id[2]); }
        b.smooth();
        return b.done(n, false, false);
    }
    private static int mid(ArrayList<float[]> v, int a, int b) {
        float[] p = v.get(a), q = v.get(b); float x = p[0] + q[0], y = p[1] + q[1], z = p[2] + q[2], l = 1f / (float) Math.sqrt(x * x + y * y + z * z); x *= l; y *= l; z *= l;
        for (int i = 12; i < v.size(); i++) { float[] o = v.get(i); if (Math.abs(o[0] - x) + Math.abs(o[1] - y) + Math.abs(o[2] - z) < 1e-4f) return i; }
        v.add(new float[]{x, y, z}); return v.size() - 1;
    }

    /** Triangular prism with the shape of Hull.wedge (or, centred, a gable roof). */
    private static Mesh prism(String n, float topZ0, float topZ1) {
        B b = new B(); float[][] p = {{-1, -1, -1}, {1, -1, -1}, {1, -1, 1}, {-1, -1, 1}, {-1, 1, topZ0}, {1, 1, topZ0}, {-1, 1, topZ1}, {1, 1, topZ1}};
        b.flat4(p[0], p[1], p[2], p[3]); b.flat4(p[0], p[4], p[5], p[1]); b.flat4(p[3], p[2], p[7], p[6]);
        if (topZ0 != topZ1) b.flat4(p[4], p[6], p[7], p[5]);
        b.flat(p[0], p[3], p[6]); if (topZ0 != topZ1) b.flat(p[0], p[6], p[4]); b.flat(p[1], p[7], p[2]); if (topZ0 != topZ1) b.flat(p[1], p[5], p[7]);
        return b.done(n, false, false);
    }
    private static Mesh torus(String n, float r, int a, int c) {
        B b = new B(); float R = 1 - r;
        for (int i = 0; i <= a; i++) for (int j = 0; j <= c; j++) { double u = i * 2 * Math.PI / a, w = j * 2 * Math.PI / c; float cu = (float) Math.cos(u), su = (float) Math.sin(u), cw = (float) Math.cos(w), sw = (float) Math.sin(w); b.add(cu * (R + r * cw), r * sw, su * (R + r * cw), cu * cw, sw, su * cw, i / (float) a, j / (float) c); }
        for (int i = 0; i < a; i++) for (int j = 0; j < c; j++) { int o = i * (c + 1) + j; b.quad(o, o + 1, o + c + 2, o + c + 1); }
        return b.done(n, false, true);
    }
    /** Drooping leaves in a crown (palm tree). */
    private static Mesh palm() {
        B b = new B(); Random r = new Random(5);
        for (int k = 0; k < 11; k++) {
            double a = k * 2 * Math.PI / 11 + r.nextFloat() * .3; float up = .30f + r.nextFloat() * .35f, len = .82f + r.nextFloat() * .18f, cx = (float) Math.cos(a), cz = (float) Math.sin(a);
            float px = 0, py = 0;
            for (int i = 0; i < 9; i++) {
                float t0 = i / 9f, t1 = (i + 1) / 9f, x0 = t0 * len, x1 = t1 * len, y0 = up * (float) Math.sin(t0 * 2.6) - t0 * t0 * .75f, y1 = up * (float) Math.sin(t1 * 2.6) - t1 * t1 * .75f, w0 = .15f * (float) Math.sin(Math.min(1, t0 * 1.15 + .08) * 3.1), w1 = .15f * (float) Math.sin(Math.min(1, t1 * 1.15 + .08) * 3.1);
                for (int s = -1; s <= 1; s += 2) {
                    float[] A = {cx * x0, y0, cz * x0}, C = {cx * x1, y1, cz * x1}, D = {cx * (x0 + .06f) - cz * w0 * s, y0 - w0 * .55f, cz * (x0 + .06f) + cx * w0 * s}, E = {cx * (x0 + (x1 - x0) * .62f + .06f) - cz * w1 * s, y0 + (y1 - y0) * .62f - w1 * .55f, cz * (x0 + (x1 - x0) * .62f + .06f) + cx * w1 * s};
                    if (s > 0) b.flat4(A, D, E, C); else b.flat4(A, C, E, D);
                    if (s > 0) b.flat4(A, C, E, D); else b.flat4(A, D, E, C);
                }
            }
        }
        return b.done("palma", false, false);
    }
    /** Leaf / grass tuft: crossed curved blades. */
    private static Mesh tuft() {
        B b = new B(); Random r = new Random(9);
        for (int k = 0; k < 13; k++) {
            double a = r.nextFloat() * 6.28; float cx = (float) Math.cos(a), cz = (float) Math.sin(a), h = .8f + r.nextFloat() * 1.1f, l = .25f + r.nextFloat() * .7f, w = .05f + r.nextFloat() * .03f, ox = (r.nextFloat() - .5f) * .3f, oz = (r.nextFloat() - .5f) * .3f;
            float[] p = {ox - cz * w, -1, oz + cx * w}, q = {ox + cz * w, -1, oz - cx * w}, m = {ox + cx * l * .35f - cz * w * .8f, -1 + h * .65f, oz + cz * l * .35f + cx * w * .8f}, n = {ox + cx * l * .35f + cz * w * .8f, -1 + h * .65f, oz + cz * l * .35f - cx * w * .8f}, t = {ox + cx * l, -1 + h, oz + cz * l};
            b.flat4(p, q, n, m); b.flat4(q, p, m, n); b.flat(m, n, t); b.flat(n, m, t);
        }
        for (float[] v : b.v) { v[3] *= .3f; v[5] *= .3f; v[4] = .95f; }
        return b.done("hoja", false, false);
    }
    /** Sail or flag: a bulging sheet facing Z, double sided. */
    private static Mesh sail(String n, float bulge) {
        B b = new B(); int N = 10;
        for (int s = 0; s < 2; s++) for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) {
            float[][] p = new float[4][]; for (int k = 0; k < 4; k++) { float u = (i + (k == 1 || k == 2 ? 1 : 0)) / (float) N * 2 - 1, v = (j + (k > 1 ? 1 : 0)) / (float) N * 2 - 1; p[k] = new float[]{u, v, bulge * (1 - u * u) * (1 - v * v * .7f) + (s == 0 ? .008f : -.008f)}; }
            int o = b.v.size(); for (int k = 0; k < 4; k++) { float u = p[k][0], v = p[k][1], nx = bulge * 2 * u * (1 - v * v * .7f), ny = bulge * 1.4f * v * (1 - u * u), l = 1f / (float) Math.sqrt(nx * nx + ny * ny + 1); if (s == 1) l = -l; b.add(u, v, p[k][2], nx * l, ny * l, l, u, v); }
            if (s == 0) b.quad(o, o + 1, o + 2, o + 3); else b.quad(o, o + 3, o + 2, o + 1);
        }
        return b.done(n, false, false);
    }
    private static Mesh half() {          // half cylinder: arches, covered wagons, haystack tops
        B b = new B(); int N = 14;
        for (int i = 0; i < N; i++) { double a = i * Math.PI / N, c = (i + 1) * Math.PI / N; float x0 = (float) Math.cos(a), y0 = (float) Math.sin(a) * 2 - 1, x1 = (float) Math.cos(c), y1 = (float) Math.sin(c) * 2 - 1;
            int o = b.add(x0, y0, -1, x0, (y0 + 1) / 2, 0, i, 0); b.add(x0, y0, 1, x0, (y0 + 1) / 2, 0, i, 1); b.add(x1, y1, 1, x1, (y1 + 1) / 2, 0, i, 1); b.add(x1, y1, -1, x1, (y1 + 1) / 2, 0, i, 0); b.quad(o, o + 3, o + 2, o + 1);
            b.flat(new float[]{0, -1, 1}, new float[]{x0, y0, 1}, new float[]{x1, y1, 1}); b.flat(new float[]{0, -1, -1}, new float[]{x1, y1, -1}, new float[]{x0, y0, -1}); }
        b.flat4(new float[]{-1, -1, -1}, new float[]{1, -1, -1}, new float[]{1, -1, 1}, new float[]{-1, -1, 1});
        return b.done("medio", false, false);
    }
    private static Mesh cactus() {        // ribbed stem with a domed top
        int seg = 40, m = 10; B b = new B();
        for (int k = 0; k <= m; k++) for (int i = 0; i <= seg; i++) {
            double a = i * Math.PI * 2 / seg; float y = k < 6 ? -1 + k / 6f * 1.7f : .7f + .3f * (float) Math.sin((k - 6) / 4f * 1.57), r = k < 6 ? 1f : (float) Math.cos((k - 6) / 4f * 1.55); r *= .88f + .12f * (float) Math.cos(a * 10);
            b.add((float) Math.cos(a) * r, y, (float) Math.sin(a) * r, 0, 0, 0, i / (float) seg, -y);
        }
        for (int k = 0; k < m; k++) for (int i = 0; i < seg; i++) { int o = k * (seg + 1) + i; b.quad(o, o + seg + 1, o + seg + 2, o + 1); }
        b.smooth(); return b.done("cactus", false, true);
    }
    private static Mesh hull() {          // boat hull, bow at -Z
        B b = new B(); int L = 16, C = 10; float[][][] p = new float[L + 1][C + 1][];
        for (int i = 0; i <= L; i++) for (int j = 0; j <= C; j++) { float t = i / (float) L, u = j / (float) C * 2 - 1, w = (float) Math.pow(Math.sin(Math.min(1, t * 1.25 + .02) * 1.5707), .7) * (t > .8f ? 1 - (t - .8f) * .7f : 1), dep = (float) Math.pow(Math.sin(Math.min(1, t * 1.7 + .12) * 1.5707), .8); double a = u * 1.5707; p[i][j] = new float[]{(float) Math.sin(a) * w * (float) Math.pow(Math.abs(Math.cos(a)) + .0001, .12), 1 - (float) Math.pow(Math.max(0, Math.cos(a)), .75) * 2 * dep + (t < .25f ? (.25f - t) * .8f : 0) * (float) Math.abs(Math.sin(a)), t * 2 - 1}; }
        for (int i = 0; i < L; i++) for (int j = 0; j < C; j++) { b.flat4(p[i][j], p[i + 1][j], p[i + 1][j + 1], p[i][j + 1]); }
        for (int j = 0; j < C; j++) b.flat(new float[]{0, .4f, 1}, p[L][j + 1], p[L][j]);
        b.smooth(); return b.done("casco", false, false);
    }

    private static Mesh astilla(int k) {
        java.util.Random r = new java.util.Random(40 + k); B b = new B(); int n = 5; float[] y = new float[n + 1]; y[0] = -1; y[n] = 1; for (int i = 1; i < n; i++) y[i] = -1 + 2f * i / n + (r.nextFloat() - .5f) * .22f;
        for (int i = 0; i < n; i++) { float L = i % 2 == k % 2 ? .35f + .65f * r.nextFloat() : -.75f + .8f * r.nextFloat(), m = y[i] + (y[i + 1] - y[i]) * (.25f + .5f * r.nextFloat()), z = (r.nextFloat() - .5f) * 1.2f; float[] e0 = {L, m, z + .22f}, e1 = {L, m, z - .22f}, a = {-1, y[i], 1}, c = {-1, y[i + 1], 1}, d = {-1, y[i + 1], -1}, f = {-1, y[i], -1};
            b.flat(a, e0, c); b.flat4(c, e0, e1, d); b.flat(d, e1, f); b.flat4(f, e1, e0, a); }
        return b.done("astilla" + k, false, false);
    }
    /** Stone, brick or mud broken off a wall: a crooked slab. */
    private static Mesh lasca(int k) {
        java.util.Random r = new java.util.Random(70 + k); B b = new B(); int n = 5 + k % 3; float[][] f = new float[n][], g = new float[n][]; for (int i = 0; i < n; i++) { double a = (i + r.nextDouble() * .7) * 6.2832 / n; float q = .72f + .28f * r.nextFloat(), w = .7f + .3f * r.nextFloat(); f[i] = new float[]{(float) Math.cos(a) * q, (float) Math.sin(a) * q, 1}; g[i] = new float[]{(float) Math.cos(a + .1) * w, (float) Math.sin(a + .1) * w, -1}; }
        for (int i = 0; i < n; i++) { int j = (i + 1) % n; b.flat(new float[]{0, 0, 1}, f[i], f[j]); b.flat(new float[]{0, 0, -1}, g[j], g[i]); b.flat4(f[i], g[i], g[j], f[j]); }
        return b.done("lasca" + k, false, false);
    }
    /** One stave of a barrel: a bent board, long on Y, that bulges towards +Z. */
    private static Mesh duela() {
        B b = new B(); int n = 6; float[][][] q = new float[n + 1][][]; for (int i = 0; i <= n; i++) { float y = -1 + 2f * i / n, z = (1 - y * y) * 1.2f - .6f, w = .82f + .18f * (1 - y * y); q[i] = new float[][]{{-w, y, z + .4f}, {w, y, z + .4f}, {w, y, z - .4f}, {-w, y, z - .4f}}; }
        for (int i = 0; i < n; i++) for (int k = 0; k < 4; k++) { int j = (k + 1) & 3; b.flat4(q[i][k], q[i][j], q[i + 1][j], q[i + 1][k]); } b.flat4(q[0][3], q[0][2], q[0][1], q[0][0]); b.flat4(q[n][0], q[n][1], q[n][2], q[n][3]); return b.done("duela", false, false);
    }

    /** Builds all of them (no GPU needed). */
    public static void make() {
        if (CAJA != null) return;
        CAJA = box();
        float[] sp = arc(14, -90, 90); ESFERA = lathe("esfera", 24, false, sp);
        CILINDRO = lathe("cilindro", 24, true, 0, -1, .97f, -1, 1, -.985f, 1, .985f, .97f, 1, 0, 1);
        TUBO = lathe("tubo", 24, true, 1, -1, 1, 1, .84f, 1, .84f, -1, 1, -1);
        CONO = lathe("cono", 20, true, 0, -1, 1, -1, 0, 1);
        TRONCO = lathe("tronco", 14, true, 0, -1, 1, -1, .72f, 1, 0, 1);
        PINCHO = lathe("pincho", 6, true, 0, -1, 1, -1, 0, 1);
        CUNA = prism("cuna", -1, -1); TEJADO = prism("tejado", 0, 0);
        TORO = torus("toro", .28f, 28, 12); ANILLO = torus("anillo", .07f, 40, 8);
        RUEDA = lathe("rueda", 28, true, 0, -.62f, .30f, -.62f, .34f, -.78f, .56f, -.66f, .60f, -.90f, .86f, -1, .97f, -.80f, 1, -.45f, 1, .45f, .97f, .80f, .86f, 1, .60f, .90f, .56f, .66f, .34f, .78f, .30f, .62f, 0, .62f);
        PENA = ico("roca", 3, 4, 1f, .16f); PENA2 = ico("roca2", 3, 21, 1.3f, .2f); COPA = ico("copa", 3, 8, .9f, 0f);
        PALMA = palm(); HOJA = tuft(); VELA = sail("vela", .35f); CARTEL = sail("cartel", .0001f); MEDIO = half(); CACTUS = cactus(); CASCO = hull();
        float[] cp = new float[16 * 2]; for (int i = 0; i < 8; i++) { double a = Math.toRadians(-90 + i * 90 / 7.0); cp[i * 2] = Math.max(0, (float) Math.cos(a)); cp[i * 2 + 1] = -.5f + (float) Math.sin(a) * .5f; } for (int i = 0; i < 8; i++) { double a = Math.toRadians(i * 90 / 7.0); cp[16 + i * 2] = Math.max(0, (float) Math.cos(a)); cp[16 + i * 2 + 1] = .5f + (float) Math.sin(a) * .5f; }
        CAPSULA = lathe("capsula", 18, false, cp);
        BARRIL = lathe("barril", 24, true, 0, -.93f, .78f, -.93f, .80f, -1, .84f, -1, .90f, -.70f, .925f, -.70f, .925f, -.56f, .945f, -.56f, 1, 0, .945f, .56f, .925f, .56f, .925f, .70f, .90f, .70f, .84f, 1, .80f, 1, .78f, .93f, 0, .93f);
        BOTELLA = lathe("botella", 14, false, 0, -1, .9f, -1, 1, -.93f, 1, .10f, .85f, .32f, .38f, .52f, .34f, .92f, .44f, .93f, .44f, 1, 0, 1);
        CUPULA = lathe("cupula", 28, false, arc(10, 0, 90));
        CORONA = lathe("corona", 24, true, .82f, -1, 1, -1, 1, 1, .82f, 1, .82f, -1);
        BANCO = CAJA; DUELA = duela(); for (int i = 0; i < ASTILLA.length; i++) ASTILLA[i] = astilla(i); for (int i = 0; i < LASCA.length; i++) LASCA[i] = lasca(i);
        { float R = (1 + ALTO * ALTO) / (2 * ALTO), a = (float) Math.asin(1.03f / R); int n = 14; float[] q = new float[n * 2]; for (int i = 0; i < n; i++) { float b = a * (1 - i / (n - 1f)); q[i * 2] = Math.max(0, R * (float) Math.sin(b)); q[i * 2 + 1] = ALTO - R + R * (float) Math.cos(b); } LOMA = lathe("loma", 48, false, q); }
        FIJAS = Mesh.all.size();
    }
}
