package wallop.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Arrays;
import java.util.HashMap;
import wallop.Plataforma;

/** Flat drawing for menus and signs: rounded boxes, distance-field text and icons, rings and pictures. Units: the screen is 720 high. */
public final class Ui {
    public static final int TITULO = 0, TEXTO = 1; public static final int IZQ = 0, CEN = 1, DER = 2;
    private static final int F = 16;
    private static final class Fuente { float px, asc, alto; final HashMap<Integer, float[]> g = new HashMap<>(); }
    private final Fuente[] fu = new Fuente[2]; private final HashMap<String, float[]> icono = new HashMap<>(); private float atlas = 1024, spread = 7;
    private int prog, vao, vbo, tex, uScr, uTex, uPic; private FloatBuffer b = buf(4096); private int n, pic, cap = 4096;
    /** Pixels per unit, and the size of the screen in units. */
    public float s = 1, w = 1280, h = 720;
    // transform (turn and scale about a point) and general opacity
    private float ma = 1, mb = 0, mc = 0, md = 1, mx = 0, my = 0; public float alfa = 1; private int pw, ph; private boolean corta;

    private static FloatBuffer buf(int q) { return ByteBuffer.allocateDirect(q * 6 * F * 4).order(ByteOrder.nativeOrder()).asFloatBuffer(); }

    public void init() {
        GL g = GL.gl; String hd = g.header(); prog = g.program(hd + Glsl.UI_VS, hd + Glsl.UI_FS); uScr = g.uniform(prog, "uScr"); uTex = g.uniform(prog, "uTex"); uPic = g.uniform(prog, "uPic");
        vao = g.vao(); vbo = g.buffer(); g.bindVao(vao); g.bindBuffer(GL.ARRAY, vbo); for (int i = 0; i < 4; i++) { g.attrib(i, 4, GL.FLOAT, false, F * 4, i * 16); g.enableAttrib(i); } g.bindVao(0);
        tex = picture("ui/letras.png"); lee();
    }
    public int picture(String a) {
        return picture(Plataforma.p.image(a)); }
    public int picture(Plataforma.Imagen m) {
        GL g = GL.gl; ByteBuffer d = ByteBuffer.allocateDirect(m.w * m.h * 4); for (int c : m.argb) d.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) (c >>> 24)); d.flip();
        int t = g.texture(); g.bindTexture(GL.TEX2D, t); g.image2D(GL.TEX2D, 0, GL.RGBA8, m.w, m.h, GL.RGBA, GL.UBYTE, d); g.mipmap(GL.TEX2D); g.param(GL.TEX2D, GL.MIN, GL.LINEAR_MIP); g.param(GL.TEX2D, GL.MAG, GL.LINEAR); g.param(GL.TEX2D, GL.WRAP_S, GL.CLAMP); g.param(GL.TEX2D, GL.WRAP_T, GL.CLAMP); return t;
    }
    private void lee() {
        String[] ls; try { ls = new String(Plataforma.p.bytes("ui/letras.txt"), "UTF-8").split("\n"); } catch (java.io.UnsupportedEncodingException e) { throw new RuntimeException(e); } Fuente f = null; int k = 0;
        for (String l : ls) { String[] q = l.trim().split(" "); switch (q[0]) {
            case "A": atlas = Float.parseFloat(q[1]); spread = Float.parseFloat(q[2]); break;
            case "F": f = fu[k++] = new Fuente(); f.px = Float.parseFloat(q[2]); f.asc = Float.parseFloat(q[3]); f.alto = Float.parseFloat(q[4]); break;
            case "G": f.g.put(Integer.parseInt(q[1]), nums(q, 2)); break;
            case "I": icono.put(q[1], nums(q, 2)); break; default: } }
    }
    private static float[] nums(String[] q, int d) { float[] o = new float[q.length - d]; for (int i = 0; i < o.length; i++) o[i] = Float.parseFloat(q[i + d]); return o; }

    // ------------------------------------------------------------------------------------- frame ----

    public void size(int pxw, int pxh) { pw = pxw; ph = pxh; s = pxh / 720f; if (pxw / s < 1080) s = pxw / 1080f; w = pxw / s; h = pxh / s; }
    public void begin(int target) { GL g = GL.gl; g.bindFbo(GL.FBO, target); g.viewport(0, 0, pw, ph); g.disable(GL.DEPTH_TEST); g.disable(GL.CULL_FACE); g.enable(GL.BLEND); g.blend(GL.ONE, GL.ONE_MINUS_SRC_ALPHA); n = 0; b.clear(); pic = 0; quieto(); alfa = 1; }
    public void end() { flush(); if (corta) { GL.gl.disable(GL.SCISSOR); corta = false; } GL.gl.disable(GL.BLEND); }
    private void flush() {
        if (n == 0) return; GL g = GL.gl; b.flip(); g.use(prog); g.u2f(uScr, w, h); g.active(0); g.bindTexture(GL.TEX2D, tex); g.u1i(uTex, 0); g.active(1); g.bindTexture(GL.TEX2D, pic == 0 ? tex : pic); g.u1i(uPic, 1);
        g.bindBuffer(GL.ARRAY, vbo); g.data(GL.ARRAY, b, GL.STREAM_DRAW); g.bindVao(vao); g.drawArrays(GL.TRIANGLES, 0, n * 6); g.bindVao(0); n = 0; b.clear();
    }
    /** Limits drawing to a box; null-size turns it off. */
    public void recorta(float x, float y, float cw, float ch) { flush(); GL g = GL.gl; if (cw <= 0) { g.disable(GL.SCISSOR); corta = false; } else { g.enable(GL.SCISSOR); g.scissor(Math.round(x * s), Math.round((h - y - ch) * s), Math.round(cw * s), Math.round(ch * s)); corta = true; } }

    /** Everything after this is turned and scaled about (cx, cy). */
    public void gira(float cx, float cy, float ang, float esc) { float c = (float) Math.cos(ang) * esc, q = (float) Math.sin(ang) * esc; ma = c; mb = q; mc = -q; md = c; mx = cx - ma * cx - mc * cy; my = cy - mb * cx - md * cy; }
    public void quieto() { ma = md = 1; mb = mc = mx = my = 0; }

    private void v(float x, float y, float u, float t, int c, float ca, int c2, float a2, float p0, float p1, float p2, float p3) {
        b.put(ma * x + mc * y + mx).put(mb * x + md * y + my).put(u).put(t); b.put((c >> 16 & 255) / 255f).put((c >> 8 & 255) / 255f).put((c & 255) / 255f).put(ca * alfa); b.put((c2 >> 16 & 255) / 255f).put((c2 >> 8 & 255) / 255f).put((c2 & 255) / 255f).put(a2); b.put(p0).put(p1).put(p2).put(p3);
    }
    private void quad(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int c, int d, float ca, float da, int c2, float a2, float p0, float p1, float p2, float p3) {
        if (n == cap) { if (cap < 32768) { cap *= 2; FloatBuffer q = buf(cap); b.flip(); q.put(b); b = q; } else flush(); }
        v(x0, y0, u0, v0, c, ca, c2, a2, p0, p1, p2, p3); v(x0, y1, u0, v1, d, da, c2, a2, p0, p1, p2, p3); v(x1, y1, u1, v1, d, da, c2, a2, p0, p1, p2, p3); v(x0, y0, u0, v0, c, ca, c2, a2, p0, p1, p2, p3); v(x1, y1, u1, v1, d, da, c2, a2, p0, p1, p2, p3); v(x1, y0, u1, v0, c, ca, c2, a2, p0, p1, p2, p3); n++;
    }
    /** Rounded box, plain. */
    public void caja(float x, float y, float cw, float ch, float r, int c, float a) { caja(x, y, cw, ch, r, c, c, a, a, 0, 0); }
    /** Rounded box with a vertical gradient and an outline of the given width. */
    public void caja(float x, float y, float cw, float ch, float r, int c, int d, float a, float da, int borde, float g) {
        float hx = cw * .5f, hy = ch * .5f, e = 1.5f; float vx = hx + e, vy = hy + e; r = Math.min(r, Math.min(hx, hy)); quad(x - e, y - e, x + cw + e, y + ch + e, -vx, -vy, vx, vy, c, d, a, da, borde, g / 40f, 0, hx, hy, r);
    }
    public void sombra(float x, float y, float cw, float ch, float r, float dif, float a) { float hx = cw * .5f, hy = ch * .5f, e = dif; quad(x - e, y - e, x + cw + e, y + ch + e, -hx - e, -hy - e, hx + e, hy + e, 0, 0, a, a, Math.min(255, (int) (dif * 255)) << 16, 0, 4, hx, hy, r); sombraDif(dif); }
    // the blur of a shadow travels in the red channel of the second colour, which is not limited to 1
    private void sombraDif(float dif) { int o = (n - 1) * 6 * F; for (int i = 0; i < 6; i++) b.put(o + i * F + 8, dif); }
    /** Any four-cornered shape. */
    public void cuadro(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, int c, float a) {
        if (n == cap) flush(); v(x0, y0, 0, 0, c, a, 0, 0, 0, 99, 99, 0); v(x1, y1, 0, 0, c, a, 0, 0, 0, 99, 99, 0); v(x2, y2, 0, 0, c, a, 0, 0, 0, 99, 99, 0); v(x0, y0, 0, 0, c, a, 0, 0, 0, 99, 99, 0); v(x2, y2, 0, 0, c, a, 0, 0, 0, 99, 99, 0); v(x3, y3, 0, 0, c, a, 0, 0, 0, 99, 99, 0); n++;
    }
    /** Ring: frac of it in colour c, the rest in c2. */
    public void aro(float cx, float cy, float r, float g, float frac, int c, float a, int c2, float a2) { float e = r + g + 2, k = e / r; quad(cx - e, cy - e, cx + e, cy + e, -k, -k, k, k, c, c, a, a, c2, a2 * alfa, 3, 1, g / r, frac); }
    public void disco(float cx, float cy, float r, int c, float a) { caja(cx - r, cy - r, r * 2, r * 2, r, c, a); }
    public void foto(int t, float x, float y, float cw, float ch, float u0, float v0, float u1, float v1, int c, float a) { if (pic != t) { if (pic != 0) flush(); pic = t; } quad(x, y, x + cw, y + ch, u0, v0, u1, v1, c, c, a, a, 0, 0, 2, 0, 0, 0); }

    // -------------------------------------------------------------------------------- text & icons ----

    public float ancho(int f, String t, float px) { Fuente q = fu[f]; float x = 0, m = 0; for (int i = 0; i < t.length(); i++) { char c = t.charAt(i); if (c == '\n') { m = Math.max(m, x); x = 0; continue; } float[] g = q.g.get((int) c); if (g != null) x += g[6]; } return Math.max(m, x) * px / q.px; }
    public void texto(int f, String t, float x, float y, float px, int al, int c, float a) { texto(f, t, x, y, px, al, c, a, 0, 0); }
    /** y: middle of the capitals. borde: outline in pixels of the letter's own size (up to about px / 9). */
    public void texto(int f, String t, float x, float y, float px, int al, int c, float a, int cb, float borde) {
        Fuente q = fu[f]; float k = px / q.px, ox = al == IZQ ? x : (al == CEN ? x - ancho(f, t, px) * .5f : x - ancho(f, t, px)), by = y - q.asc * k + q.asc * k * .35f * (f == TITULO ? 1.05f : 1f); float cx = ox, o = borde / k / (spread * 2);
        by = y - (q.asc - (f == TITULO ? .355f : .35f) * q.px) * k;
        for (int i = 0; i < t.length(); i++) { char ch = t.charAt(i); if (ch == '\n') { cx = ox; by += px * 1.2f; continue; } float[] g = q.g.get((int) ch); if (g == null) g = q.g.get((int) '?'); if (g[2] > 0) quad(cx + g[4] * k, by + g[5] * k, cx + (g[4] + g[2]) * k, by + (g[5] + g[3]) * k, g[0] / atlas, g[1] / atlas, (g[0] + g[2]) / atlas, (g[1] + g[3]) / atlas, c, c, a, a, cb, borde > 0 ? a * alfa : 0, 1, 0, Math.min(.42f, o), 0); cx += g[6] * k; }
    }
    /** Text in lines no wider than the given width. Returns how high it is. */
    public float parrafo(int f, String t, float x, float y, float px, float max, int al, int c, float a) {
        String l = ""; float y0 = y; for (String p : t.split(" ")) { String m = l.isEmpty() ? p : l + " " + p; if (ancho(f, m, px) > max && !l.isEmpty()) { texto(f, l, x, y, px, al, c, a); y += px * 1.28f; l = p; } else l = m; } if (!l.isEmpty()) { texto(f, l, x, y, px, al, c, a); y += px * 1.28f; } return y - y0;
    }
    /** Up to two centred lines of title. */
    public void parrafoTit(String t, float cx, float y, float px, float max, int c) { int n = ancho(TITULO, t, px) > max ? 2 : 1; parrafo(TITULO, t, cx, n == 1 ? y + px * .55f : y, px, max, CEN, c, 1); }
    public void icono(String i, float cx, float cy, float t, int c, float a) { icono(i, cx, cy, t, c, a, 0, 0); }
    public void icono(String i, float cx, float cy, float t, int c, float a, int cb, float borde) { float[] g = icono.get(i); if (g == null) return; float k = t / (g[2] - g[4] * 2), e = g[2] * k * .5f; quad(cx - e, cy - e, cx + e, cy + e, g[0] / atlas, g[1] / atlas, (g[0] + g[2]) / atlas, (g[1] + g[3]) / atlas, c, c, a, a, cb, borde > 0 ? a * alfa : 0, 1, 0, Math.min(.42f, borde / k / (g[4] * 2)), 0); }
    public static float muelle(float t) { return t <= 0 ? 0 : (t >= 1 ? 1 : (float) (1 + Math.pow(2, -9 * t) * Math.sin((t * 9 - .75) * 2.0944) )); }
}
