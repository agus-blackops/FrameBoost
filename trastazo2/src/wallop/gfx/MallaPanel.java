package wallop.gfx;

import wallop.phys.Panel;

/** Draws a broken panel: both faces, the edges of the hole, thinner towards the back, and the splinters of the wood. */
public final class MallaPanel {
    private float[] v = new float[11 * 4096]; private int n; private int[] t = new int[6 * 2048]; private int m;
    private final Panel p; private final float tile; private final boolean grano;

    private MallaPanel(Panel p) { this.p = p; tile = Mat.PAR[p.mat * 4]; grano = Mat.PAR[p.mat * 4 + 3] > .5f; }
    public static Mesh haz(Panel p) { MallaPanel q = new MallaPanel(p); q.todo(); float[] c = p.cajas(), b = new float[c.length / 4 * 6]; for (int i = 0, o = 0; i < c.length; i += 4) { b[o++] = c[i]; b[o++] = c[i + 1]; b[o++] = 0; b[o++] = c[i + 2]; b[o++] = c[i + 3]; b[o++] = p.hz; } return new Mesh(java.util.Arrays.copyOf(q.v, q.n * 11), java.util.Arrays.copyOf(q.t, q.m), b); }

    /** Burnt wood at each corner: how black it is, and how much it glows. */
    private float[] ne, br; private int cual = -1;
    private void quemado() {
        if (p.negro == null) return; int w = p.nx + 1; ne = new float[p.dx.length]; br = new float[ne.length];
        for (int j = 0; j <= p.ny; j++) for (int i = 0; i < w; i++) { int c = 0; float a = 0, b = 0; for (int k = 0; k < 4; k++) { int x = i - (k & 1), y = j - (k >> 1); if (!p.hay(x, y)) continue; int v = p.negro[y * p.nx + x]; c++; a += Math.min(100, v); b += Math.max(0, v - 100); } if (c > 0) { ne[j * w + i] = a / c * .01f; br[j * w + i] = b / c / 27f; } }
    }
    /** Whether the four corners of a cell are equally burnt (then it can be drawn together with others like it). */
    private boolean parejo(int i, int j, int de) { if (ne == null) return true; int w = p.nx + 1, k = j * w + i, q = de < 0 ? k : de; return ne[k] == ne[q] && ne[k + 1] == ne[q] && ne[k + w] == ne[q] && ne[k + w + 1] == ne[q] && br[k] == br[q] && br[k + 1] == br[q] && br[k + w] == br[q] && br[k + w + 1] == br[q]; }
    private int pon(float x, float y, float z, float nx, float ny, float nz, float gira, float claro, float u, float w) {
        float brilla = 0; if (ne != null && cual >= 0) { claro = claro * (1 - ne[cual]) - .95f * ne[cual]; brilla = br[cual]; }
        if ((n + 1) * 11 > v.length) v = java.util.Arrays.copyOf(v, v.length * 2); int o = n * 11; v[o] = x; v[o + 1] = y; v[o + 2] = z; v[o + 3] = nx; v[o + 4] = ny; v[o + 5] = nz; v[o + 6] = gira; v[o + 7] = claro; v[o + 8] = brilla; v[o + 9] = u; v[o + 10] = w; return n++;
    }
    private void tri(int a, int b, int c) { if (m + 3 > t.length) t = java.util.Arrays.copyOf(t, t.length * 2); t[m++] = a; t[m++] = b; t[m++] = c; }
    private float dx(int k) { return p.dx[k] * .0025f; }
    private float dy(int k) { return p.dy[k] * .0025f; }
    /** Corner k: at the front it is where the blow left it, at the back a little further in or out. */
    private float X(int k, boolean de) { int a = k % (p.nx + 1); return p.gx[a] + (de ? dx(k) : dx(k) * .55f + (p.dx[k] == 0 ? 0 : (azar(k, 5) - .5f) * .035f)); }
    private float Y(int k, boolean de) { int b = k / (p.nx + 1); return p.gy[b] + (de ? dy(k) : dy(k) * .55f + (p.dy[k] == 0 ? 0 : (azar(k, 9) - .5f) * .035f)); }
    private static float azar(int a, int b) { int h = a * 374761393 + b * 668265263; h = (h ^ h >>> 13) * 1274126177; return ((h ^ h >>> 16) & 0xFFFFFF) / (float) 0xFFFFFF; }

    /** Texture of a point of the faces, as the boxes of the whole wall have it. */
    private int cara(int k, boolean de, int pieza, boolean gira) { float x = X(k, de), y = Y(k, de), claro = (p.dx[k] | p.dy[k]) == 0 ? 0 : p.veta ? .9f : .3f;
        float u = (x - p.piezas[pieza]) * (p.reves ? -1 : 1), w = -(y - p.piezas[pieza + 1]); if (gira) { float q = u; u = w; w = q; } cual = k; return pon(x, y, de ? p.hz : -p.hz, 0, 0, de ? 1 : -1, gira ? 1 : 0, claro, u / tile, w / tile);
    }
    private void todo() {
        quemado(); int nx = p.nx, ny = p.ny; boolean[] ya = new boolean[p.cel.length];
        for (int j = 0; j < ny; j++) for (int i = 0; i < nx; i++) {
            int c = j * nx + i, q = p.cel[c]; if (q == 0) continue; int z = (q - 1) * 4; boolean gira = grano && p.piezas[z + 3] > p.piezas[z + 2]; boolean mov = movida(i, j) || !parejo(i, j, -1); int k9 = j * (nx + 1) + i;
            if (!ya[c]) {
                int a = i + 1, b = j + 1; if (!mov) { while (a < nx && p.cel[j * nx + a] == q && !ya[j * nx + a] && !movida(a, j) && parejo(a, j, k9)) a++; fuera: while (b < ny) { for (int k = i; k < a; k++) if (p.cel[b * nx + k] != q || ya[b * nx + k] || movida(k, b) || !parejo(k, b, k9)) break fuera; b++; } }
                for (int y = j; y < b; y++) for (int x = i; x < a; x++) ya[y * nx + x] = true; int w = nx + 1, k0 = j * w + i, k1 = j * w + a, k2 = b * w + a, k3 = b * w + i;
                for (int s = 0; s < 2; s++) { boolean de = s == 0; int o = cara(k0, de, z, gira); cara(k1, de, z, gira); cara(k2, de, z, gira); cara(k3, de, z, gira); if (de) { tri(o, o + 1, o + 2); tri(o, o + 2, o + 3); } else { tri(o, o + 2, o + 1); tri(o, o + 3, o + 2); } }
            }
            int w = nx + 1, k0 = j * w + i; if (!p.hay(i, j - 1)) canto(k0, k0 + 1, 0, -1, c); if (!p.hay(i + 1, j)) canto(k0 + 1, k0 + 1 + w, 1, 0, c); if (!p.hay(i, j + 1)) canto(k0 + 1 + w, k0 + w, 0, 1, c); if (!p.hay(i - 1, j)) canto(k0 + w, k0, -1, 0, c);
        }
    }
    private boolean movida(int i, int j) { int w = p.nx + 1, k = j * w + i; return (p.dx[k] | p.dy[k] | p.dx[k + 1] | p.dy[k + 1] | p.dx[k + w] | p.dy[k + w] | p.dx[k + w + 1] | p.dy[k + w + 1]) != 0; }
    /** Side of the sheet between two corners, which has nothing next to it. ox, oy: outwards. */
    private void canto(int a, int b, int ox, int oy, int c) {
        float ax = X(a, true), ay = Y(a, true), bx = X(b, true), by = Y(b, true), dx = X(b, false), dy = Y(b, false), cx = X(a, false), cy = Y(a, false), h = p.hz;      // a, b at the front; c, d behind them
        float ux = bx - ax, uy = by - ay, wx = cx - ax, wy = cy - ay, wz = -2 * h, qx = uy * wz, qy = -ux * wz, qz = ux * wy - uy * wx, l = (float) Math.sqrt(qx * qx + qy * qy + qz * qz) + 1e-9f; if (qx * ox + qy * oy < 0) { l = -l; } qx /= l; qy /= l; qz /= l;
        boolean roto = (p.dx[a] | p.dy[a] | p.dx[b] | p.dy[b]) != 0; float cl = roto ? (p.veta ? .55f : .22f) : 0; boolean lado = Math.abs(qx) > Math.abs(qy); int z = (p.cel[c] - 1) * 4; boolean gira = grano && (lado ? p.piezas[z + 3] > h : h > p.piezas[z + 2]);
        cual = a; int o = lado(ax, ay, h, qx, qy, qz, cl, lado, gira); cual = b; lado(bx, by, h, qx, qy, qz, cl, lado, gira); lado(dx, dy, -h, qx, qy, qz, cl, lado, gira); cual = a; lado(cx, cy, -h, qx, qy, qz, cl, lado, gira);
        // counter-clockwise from outside
        tri(o, o + 3, o + 2); tri(o, o + 2, o + 1);
        if (!roto || !p.veta) return; boolean t = p.tumbada(c); if (t != (ox != 0)) return; int n = azar(a, 31) < .7f ? 2 : 1;
        for (int k = 0; k < n; k++) { float f = .15f + .7f * azar(a, 40 + k), r = .012f + .018f * azar(a, 50 + k), g = h * (.25f + .5f * azar(a, 60 + k)), zc = (h - g) * (azar(a, 70 + k) * 2 - 1), L = .05f + .20f * azar(a, 80 + k) * azar(a, 90 + k), x = ax + (bx - ax) * f, y = ay + (by - ay) * f; punta(x - ox * .02f, y - oy * .02f, zc, ox, oy, r, g, L, (azar(a, 95 + k) - .5f) * .3f); }
    }
    private int lado(float x, float y, float z, float nx, float ny, float nz, float cl, boolean lado, boolean gira) { float u = lado ? z : x, w = lado ? -y : z; if (gira) { float q = u; u = w; w = q; } return pon(x, y, z, nx, ny, nz, gira ? 1 : 0, cl, u / tile, w / tile); }
    /** One splinter: a thin pyramid that points out along the grain. */
    private void punta(float x, float y, float z, int ox, int oy, float r, float g, float L, float ladea) {
        float sx = oy != 0 ? 1 : 0, sy = ox != 0 ? 1 : 0; float[][] b = {{x + sx * r, y + sy * r, z + g}, {x - sx * r, y - sy * r, z + g}, {x - sx * r, y - sy * r, z - g}, {x + sx * r, y + sy * r, z - g}}; float[] e = {x + ox * L + sx * ladea * L, y + oy * L + sy * ladea * L, z + ladea * g};
        for (int k = 0; k < 4; k++) { float[] p0 = b[k], p1 = b[(k + 1) & 3]; float ux = p1[0] - p0[0], uy = p1[1] - p0[1], uz = p1[2] - p0[2], wx = e[0] - p0[0], wy = e[1] - p0[1], wz = e[2] - p0[2], nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx, l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz) + 1e-9f; float mx = (p0[0] + p1[0]) * .5f - x, my = (p0[1] + p1[1]) * .5f - y, mz = (p0[2] + p1[2]) * .5f - z; boolean fuera = nx * mx + ny * my + nz * mz > 0; if (!fuera) l = -l; nx /= l; ny /= l; nz /= l;
            int o = pon(p0[0], p0[1], p0[2], nx, ny, nz, 0, .6f, p0[0] / tile, p0[1] / tile); pon(p1[0], p1[1], p1[2], nx, ny, nz, 0, .6f, p1[0] / tile, p1[1] / tile); pon(e[0], e[1], e[2], nx, ny, nz, 0, .75f, e[0] / tile, e[1] / tile); if (fuera) tri(o, o + 1, o + 2); else tri(o, o + 2, o + 1); }
    }
}
