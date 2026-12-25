package wallop.phys;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;

/**
 * A flat thing that breaks where it is hit: a wall, a floor, a roof. It is a sheet of small cells in its own XY plane, centred at the
 * origin and hz thick to each side. A blow takes away the cells inside a shape of any kind (a round hole, a car, the outline of a person)
 * and moves the corners that are left at the edge, so that the hole follows the shape and does not look like a staircase.
 */
public final class Panel {
    /** Signed distance to what is being taken away: negative inside. */
    public interface Forma { float d(float x, float y); }

    public final float hx, hy, hz;
    public final int nx, ny;
    /** Lines between cells, in metres. */
    public final float[] gx, gy;
    /** What fills each cell: 0 nothing, n the piece n - 1. */
    public final byte[] cel;
    /** How far each corner has moved, in steps of 2.5 mm. */
    public final byte[] dx, dy; static final float PASO = .0025f;
    /** How burnt each cell is: up to 100 it is black and cold, from there to 127 it glows. Null if it has never been near a fire. */
    public byte[] negro;
    /** The boards it was built with: centre and half size of each one. They say how the texture lies. */
    public final float[] piezas;
    public final int mat;
    /** Wood splinters along the grain; the rest crumbles. The texture of some faces runs backwards. */
    public final boolean veta, reves;

    // what holds it: cells that touch something firm, and cells of other panels
    public boolean[] firme; public final ArrayList<int[]> lazos = new ArrayList<>(); public final ArrayList<Panel> vecinos = new ArrayList<>();
    /** Its own posts or its own foot have gone: what is next to it does not hold it any more. How much foot it had. */
    public boolean suelto; public float pie;
    /** Whoever owns it. */
    public Object user;

    public Panel(float hx, float hy, float hz, float[] piezas, int mat, boolean veta, boolean reves, float paso) {
        this.hx = hx; this.hy = hy; this.hz = hz; this.piezas = piezas; this.mat = mat; this.veta = veta; this.reves = reves;
        gx = lineas(piezas, 0, hx, paso); gy = lineas(piezas, 1, hy, paso); nx = gx.length - 1; ny = gy.length - 1; cel = new byte[nx * ny]; dx = new byte[(nx + 1) * (ny + 1)]; dy = new byte[dx.length];
        for (int j = 0; j < ny; j++) for (int i = 0; i < nx; i++) { float x = (gx[i] + gx[i + 1]) * .5f, y = (gy[j] + gy[j + 1]) * .5f; for (int k = 0; k < piezas.length; k += 4) if (Math.abs(x - piezas[k]) < piezas[k + 2] && Math.abs(y - piezas[k + 1]) < piezas[k + 3]) { cel[j * nx + i] = (byte) (k / 4 + 1); break; } }
    }
    private Panel(float hx, float hy, float hz, float[] gx, float[] gy, byte[] cel, byte[] dx, byte[] dy, float[] piezas, int mat, boolean veta, boolean reves) {
        this.hx = hx; this.hy = hy; this.hz = hz; this.gx = gx; this.gy = gy; nx = gx.length - 1; ny = gy.length - 1; this.cel = cel; this.dx = dx; this.dy = dy; this.piezas = piezas; this.mat = mat; this.veta = veta; this.reves = reves;
    }
    /** The same sheet with only some of its cells. */
    public Panel solo(int[] lab, int cual) { byte[] c = new byte[cel.length]; for (int i = 0; i < c.length; i++) if (cel[i] != 0 && lab[i] == cual) c[i] = cel[i]; Panel q = new Panel(hx, hy, hz, gx, gy, c, dx.clone(), dy.clone(), piezas, mat, veta, reves); if (negro != null) q.negro = negro.clone(); return q; }
    /** Lines at every edge of a board, and between them as many as needed. */
    private static float[] lineas(float[] p, int e, float h, float paso) {
        float[] c = new float[p.length / 2 + 2]; int n = 0; c[n++] = -h; c[n++] = h; for (int k = 0; k < p.length; k += 4) { c[n++] = Math.max(-h, p[k + e] - p[k + 2 + e]); c[n++] = Math.min(h, p[k + e] + p[k + 2 + e]); } Arrays.sort(c, 0, n);
        ArrayList<Float> o = new ArrayList<>(); o.add(c[0]); for (int i = 1; i < n; i++) { float a = o.get(o.size() - 1), b = c[i]; if (b - a < .012f) continue; int k = Math.max(1, Math.round((b - a) / paso)); for (int j = 1; j <= k; j++) o.add(a + (b - a) * j / k); }
        float[] r = new float[o.size()]; for (int i = 0; i < r.length; i++) r[i] = o.get(i); r[r.length - 1] = h; return r;
    }

    public float px(int v) { return gx[v % (nx + 1)] + dx[v] * PASO; }
    public float py(int v) { return gy[v / (nx + 1)] + dy[v] * PASO; }
    public float cx(int c) { int i = c % nx; return (gx[i] + gx[i + 1]) * .5f; }
    public float cy(int c) { int j = c / nx; return (gy[j] + gy[j + 1]) * .5f; }
    public float area(int c) { int i = c % nx, j = c / nx; return (gx[i + 1] - gx[i]) * (gy[j + 1] - gy[j]); }
    public float area() { float a = 0; for (int c = 0; c < cel.length; c++) if (cel[c] != 0) a += area(c); return a; }
    /** The cell at a point, or -1. */
    public int en(float x, float y) { if (x < -hx || x > hx || y < -hy || y > hy) return -1; return busca(gy, y) * nx + busca(gx, x); }
    private static int busca(float[] g, float x) { int a = 0, b = g.length - 2; while (a < b) { int m = (a + b + 1) / 2; if (g[m] <= x) a = m; else b = m - 1; } return a; }
    public boolean hay(int i, int j) { return i >= 0 && j >= 0 && i < nx && j < ny && cel[j * nx + i] != 0; }
    /** Whether the boards run along X in that cell. */
    public boolean tumbada(int c) { int p = (cel[c] - 1) * 4; return piezas[p + 2] >= piezas[p + 3]; }

    static float azar(int a, int b, int c) { int h = a * 374761393 + b * 668265263 + c * 1274126177; h = (h ^ h >>> 13) * 1274126177; return ((h ^ h >>> 16) & 0xFFFFFF) / (float) 0xFFFFFF; }
    /** Smooth noise between -1 and 1. */
    private static float ruido(float x, float y, int s) { int i = (int) Math.floor(x), j = (int) Math.floor(y); float u = x - i, v = y - j; u = u * u * (3 - 2 * u); v = v * v * (3 - 2 * v); float a = azar(i, j, s), b = azar(i + 1, j, s), c = azar(i, j + 1, s), d = azar(i + 1, j + 1, s); return (a + (b - a) * u + (c + (d - c) * u - a - (b - a) * u) * v) * 2 - 1; }

    /** Takes away what is inside the shape. roto: how ragged the edge is (0 = clean). Returns the cells that have gone. */
    public int[] rompe(final Forma f, final float roto, final int sem) {
        Forma g = roto <= 0 ? f : new Forma() { @Override public float d(float x, float y) {
            float lejos = f.d(x, y); if (lejos > .7f || lejos < -.7f) return lejos; if (!veta) return lejos + roto * (ruido(x * 3.1f, y * 3.1f, sem) * .16f + ruido(x * 8f, y * 8f, sem + 7) * .06f);
            int c = en(Math.max(-hx, Math.min(hx, x)), Math.max(-hy, Math.min(hy, y))); boolean t = c < 0 || cel[c] == 0 || tumbada(c); float a = t ? x : y, b = t ? y : x;    // each board gives way at its own length
            int tabla = (int) Math.floor(b / .17f); float k = (azar(tabla, a > 0 ? 1 : 2, sem) - .35f) * .34f * roto; float d = lejos, m = f.d(x + (t ? .05f : 0), y + (t ? 0 : .05f)) - f.d(x - (t ? .05f : 0), y - (t ? 0 : .05f)); return d - k * Math.min(1, Math.abs(m) * 10) + roto * ruido(a * 9, b * 14, sem) * .03f;
        } };
        ArrayList<Integer> l = new ArrayList<>(); for (int c = 0; c < cel.length; c++) if (cel[c] != 0 && g.d(cx(c), cy(c)) < 0) l.add(c); if (l.isEmpty()) return new int[0];
        // what is left hanging by a corner goes too
        boolean[] fuera = new boolean[cel.length]; for (int c : l) fuera[c] = true;
        for (int v = 0; v < 2; v++) for (int c = 0; c < cel.length; c++) { if (cel[c] == 0 || fuera[c]) continue; int i = c % nx, j = c / nx, n = 0; boolean toca = false; for (int k = 0; k < 4; k++) { int a = i + (k == 0 ? 1 : k == 1 ? -1 : 0), b = j + (k == 2 ? 1 : k == 3 ? -1 : 0); if (hay(a, b) && !fuera[b * nx + a]) n++; else if (a >= 0 && b >= 0 && a < nx && b < ny && fuera[b * nx + a]) toca = true; } if (toca && n < 2) { fuera[c] = true; l.add(c); } }
        int[] r = new int[l.size()]; for (int i = 0; i < r.length; i++) r[i] = l.get(i);
        // the corners at the edge go to where the shape really passes
        boolean[] ya = new boolean[dx.length]; for (int c : r) { int i = c % nx, j = c / nx; for (int k = 0; k < 4; k++) { int a = i + (k & 1), b = j + (k >> 1), v = b * (nx + 1) + a; if (ya[v]) continue; ya[v] = true;
            boolean queda = false; for (int q = 0; q < 4; q++) { int e = a - (q & 1), h = b - (q >> 1); if (hay(e, h) && !fuera[h * nx + e]) queda = true; } if (!queda) continue;
            float x = gx[a], y = gy[b], d = g.d(x, y), ux = (g.d(x + .03f, y) - g.d(x - .03f, y)) / .06f, uy = (g.d(x, y + .03f) - g.d(x, y - .03f)) / .06f, m = ux * ux + uy * uy; if (m < .04f) m = 1; float mx = -d * ux / m, my = -d * uy / m;
            float lx = .46f * Math.min(a > 0 ? gx[a] - gx[a - 1] : 9, a < nx ? gx[a + 1] - gx[a] : 9), ly = .46f * Math.min(b > 0 ? gy[b] - gy[b - 1] : 9, b < ny ? gy[b + 1] - gy[b] : 9); if (a == 0 || a == nx) lx = 0; if (b == 0 || b == ny) ly = 0;
            mx = Math.max(-lx, Math.min(lx, mx + (azar(a, b, sem) - .5f) * .05f * roto)); my = Math.max(-ly, Math.min(ly, my + (azar(b, a, sem + 3) - .5f) * .05f * roto)); dx[v] = (byte) Math.max(-127, Math.min(127, Math.round(mx / PASO))); dy[v] = (byte) Math.max(-127, Math.min(127, Math.round(my / PASO))); } }
        for (int c : r) cel[c] = 0; return r;
    }

    /** Numbers the separate parts from 1 on; returns how many there are. */
    public int partes(int[] lab) {
        Arrays.fill(lab, 0); int n = 0; int[] pila = new int[cel.length]; for (int s = 0; s < cel.length; s++) { if (cel[s] == 0 || lab[s] != 0) continue; int k = 0; pila[k++] = s; lab[s] = ++n; while (k > 0) { int c = pila[--k], i = c % nx, j = c / nx; if (i > 0 && cel[c - 1] != 0 && lab[c - 1] == 0) { lab[c - 1] = n; pila[k++] = c - 1; } if (i < nx - 1 && cel[c + 1] != 0 && lab[c + 1] == 0) { lab[c + 1] = n; pila[k++] = c + 1; } if (j > 0 && cel[c - nx] != 0 && lab[c - nx] == 0) { lab[c - nx] = n; pila[k++] = c - nx; } if (j < ny - 1 && cel[c + nx] != 0 && lab[c + nx] == 0) { lab[c + nx] = n; pila[k++] = c + nx; } } } return n;
    }
    /** Few boxes that cover it: centre and half size of each one. */
    public float[] cajas() {
        boolean[] v = new boolean[cel.length]; float[] o = new float[64]; int n = 0;
        for (int j = 0; j < ny; j++) for (int i = 0; i < nx; i++) {
            if (cel[j * nx + i] == 0 || v[j * nx + i]) continue; int a = i; while (a < nx && cel[j * nx + a] != 0 && !v[j * nx + a]) a++; int b = j + 1; fuera: while (b < ny) { for (int k = i; k < a; k++) if (cel[b * nx + k] == 0 || v[b * nx + k]) break fuera; b++; }
            for (int y = j; y < b; y++) for (int x = i; x < a; x++) v[y * nx + x] = true; if (n + 4 > o.length) o = Arrays.copyOf(o, o.length * 2); o[n++] = (gx[i] + gx[a]) * .5f; o[n++] = (gy[j] + gy[b]) * .5f; o[n++] = (gx[a] - gx[i]) * .5f; o[n++] = (gy[b] - gy[j]) * .5f;
        }
        return Arrays.copyOf(o, n);
    }

    // ------------------------------------------------------------------------- to keep it in a film ----

    public byte[] guarda() {
        try { ByteArrayOutputStream b = new ByteArrayOutputStream(); DataOutputStream o = new DataOutputStream(b); o.writeByte(negro == null ? 'P' : 'N'); o.writeFloat(hx); o.writeFloat(hy); o.writeFloat(hz); o.writeByte(mat); o.writeBoolean(veta); o.writeBoolean(reves); o.writeShort(gx.length); for (float f : gx) o.writeFloat(f); o.writeShort(gy.length); for (float f : gy) o.writeFloat(f); o.writeShort(piezas.length); for (float f : piezas) o.writeFloat(f); o.write(cel); o.write(dx); o.write(dy); if (negro != null) o.write(negro); return b.toByteArray(); } catch (IOException e) { throw new IllegalStateException(e); }
    }
    public static Panel lee(byte[] b) {
        try { DataInputStream in = new DataInputStream(new ByteArrayInputStream(b)); boolean ne = in.readByte() == 'N'; float hx = in.readFloat(), hy = in.readFloat(), hz = in.readFloat(); int mat = in.readByte(); boolean ve = in.readBoolean(), re = in.readBoolean(); float[] gx = floats(in), gy = floats(in), p = floats(in); byte[] c = new byte[(gx.length - 1) * (gy.length - 1)], dx = new byte[gx.length * gy.length], dy = new byte[dx.length]; in.readFully(c); in.readFully(dx); in.readFully(dy); Panel q = new Panel(hx, hy, hz, gx, gy, c, dx, dy, p, mat, ve, re); if (ne) { q.negro = new byte[c.length]; in.readFully(q.negro); } return q; } catch (IOException e) { throw new IllegalArgumentException(e); }
    }
    private static float[] floats(DataInputStream in) throws IOException { float[] f = new float[in.readUnsignedShort()]; for (int i = 0; i < f.length; i++) f[i] = in.readFloat(); return f; }
}
