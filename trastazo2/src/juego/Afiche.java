package juego;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Random;
import wallop.gfx.Ambiente;
import wallop.gfx.GL;
import wallop.gfx.Piel;
import wallop.gfx.Renderer;
import wallop.gfx.Ui;
import wallop.math.V;
import wallop.phys.World;

/** Makes the poster of a film out of a real frame of its takes. */
final class Afiche {
    static final int W = 800, H = 1200; static final String[] ESTILOS = {"Clásico", "Explosivo", "Arte", "Simétrico", "Videoclub"};
    private final Juego j; private int fFoto, tFoto, fCartel, tCartel; int foto = -1; byte[] puntos;
    /** Moments that could be the photograph: take, bit and second. */
    final ArrayList<float[]> momentos = new ArrayList<>();
    Afiche(Juego j) { this.j = j; }
    void olvida() { fFoto = tFoto = fCartel = tCartel = 0; foto = -1; }
    /** Upside-down texture of the finished poster. */
    int textura() { return tCartel; }
    static int estilo(String director) { switch (director) { case "bruno": case "rita": return 1; case "greta": return 2; case "simon": return 3; case "paco": return 4; default: return 0; } }

    void busca(Toma[] t) {
        momentos.clear(); foto = -1; ArrayList<float[]> o = new ArrayList<>(); V a = new V(), b = new V(), ar = new V(); for (int i = 0; i < t.length; i++) for (int k = 0; k < t[i].cortes.size(); k++) {
            Toma.Corte c = t[i].cortes.get(k); float mejor = c.pico, nota = -1e9f; for (float s = Math.max(.1f, c.pico - 1.6f); s < Math.min(c.dur, c.pico + .4f); s += .2f) { c.donde(s, a); c.donde(s - .1f, b); float v = a.dist(b) * 10; c.cabeza(s, b, ar); float h = Math.min(6, a.y) * .10f + Math.min(12, v) * .09f - Math.abs(s - c.pico + .35f) * .5f + .7f * ar.y + encuadra(c, s, b); if (h > nota) { nota = h; mejor = s; } } o.add(new float[]{i, k, mejor, nota + Math.min(2, c.valor * .001f)}); }
        java.util.Collections.sort(o, new java.util.Comparator<float[]>() { @Override public int compare(float[] a, float[] b) { return Float.compare(b[3], a[3]); } }); momentos.addAll(o);
    }
    /** Looks for the best place for the camera around the star; returns how good the picture would be. */
    private float encuadra(Toma.Corte c, float s, V best) {
        Plato pl = j.pl; V a = c.donde(s, new V()).add(0, .15f, 0), dir = new V(), cara = new V(), cam = new V(); c.cabeza(s, cara, cam); float bq = -1e9f, dist = lejos(c, s), ce = c.cegado(s, a) ? -3 : 0; Random az = new Random((long) (s * 1000));
        for (int i = 0; i < 24; i++) for (float al : new float[]{-.42f, -.1f, .28f}) {
            float g = i * 6.2832f / 24; dir.set((float) Math.sin(g) * (float) Math.cos(al), (float) Math.sin(al), (float) Math.cos(g) * (float) Math.cos(al)); float q = az.nextFloat() * .3f + 1.25f * cara.dot(dir) + (al < 0 ? .5f : (al < .2f ? .25f : 0)); World.Hit h = pl.w.ray(a.x, a.y, a.z, dir.x, dir.y, dir.z, dist + .35f, Atrezo.C_FIJO, null); if (h != null) q -= 2.5f * (1 - (h.t - .35f) / dist) + .3f; float d = h == null ? dist : Math.max(1.2f, h.t - .35f), py = a.y + dir.y * d; if (pl.w.water > -1e8f && (py < pl.w.water + .2f || a.y < pl.w.water + .3f)) q -= 3;
            World.Hit f = pl.w.ray(a.x, a.y, a.z, -dir.x, -dir.y, -dir.z, 60, Atrezo.C_FIJO, null); q += f == null ? .35f : Math.min(.8f, f.t * .05f); if (q - .1f < bq) continue; q -= 1.5f * Math.min(2, c.estorba(s, a, cam.set(a).mad(dir, d), true)); if (q > bq) { bq = q; best.set(cam); }
        }
        return bq + ce;
    }
    private static float lejos(Toma.Corte c, float s) { return c.motor(s) > 2 ? 5.0f : 2.9f; }
    private int fbo(int tex) { GL g = GL.gl; int f = g.fbo(); g.bindFbo(GL.FBO, f); g.attach(GL.FBO, GL.COLOR0, tex); return f; }
    private int tex() { GL g = GL.gl; int t = g.texture(); g.bindTexture(GL.TEX2D, t); g.image2D(GL.TEX2D, 0, GL.RGBA8, W, H, GL.RGBA, GL.UBYTE, null); g.param(GL.TEX2D, GL.MIN, GL.LINEAR); g.param(GL.TEX2D, GL.MAG, GL.LINEAR); g.param(GL.TEX2D, GL.WRAP_S, GL.CLAMP); g.param(GL.TEX2D, GL.WRAP_T, GL.CLAMP); return t; }

    /** Draws the poster again; the photograph only if it has changed. The set of the film has to be up. */
    void pinta(Estreno e, Toma[] t, Peliculas.Pelicula p) {
        if (tFoto == 0) { tFoto = tex(); fFoto = fbo(tFoto); tCartel = tex(); fCartel = fbo(tCartel); } int n = momentos.isEmpty() ? 0 : V.modulo(e.foto, momentos.size()); if (n != foto) { fotografia(e, t, momentos.get(n), p.id); foto = n; }
        Ui u = j.ui; int pw = j.w, ph = j.h; u.size(W, H); GL.gl.clearColor(0, 0, 0, 1); u.begin(fCartel); compone(u, e, p); u.end(); GL g = GL.gl; ByteBuffer b = ByteBuffer.allocateDirect(W * H * 4); g.bindFbo(GL.FBO, fCartel); g.read(0, 0, W, H, b); b.rewind(); puntos = new byte[W * H * 4]; b.get(puntos); g.bindFbo(GL.FBO, j.target); u.size(pw, ph);
    }
    private void fotografia(Estreno e, Toma[] t, float[] m, String set) {
        Plato pl = j.pl; Renderer r = j.r; Toma.Corte c = t[(int) m[0]].cortes.get((int) m[1]); float s = m[2]; pl.fx.clear(); c.empieza(Math.max(0, s - 1.6f)); for (float x = Math.max(0, s - 1.6f); x < s; x += 1 / 30f) { c.dibuja(pl, x, r, null, 0); pl.fx.update(1 / 30f); } c.dibuja(pl, s, r, null, 0);
        V best = new V(); encuadra(c, s, best); V a = c.donde(s, new V()).add(0, .15f, 0); boolean grande = c.motor(s) > 2;
        World.Hit f = pl.w.ray(best.x, best.y + .3f, best.z, 0, -1, 0, .7f, Atrezo.C_FIJO, null); if (f != null) best.y = Math.max(best.y, f.y + .22f); int w0 = r.w, h0 = r.h, t0 = r.target; float sc = r.scale, bl = r.blur, fo = r.focus, ab = r.aberration; Ambiente env = pl.env.copia(); Directores.revela(Directores.dame(e.director), env); env.vignette = .30f;
        r.w = W; r.h = H; r.target = fFoto; r.scale = 1; r.env = env; r.cam.fov = grande ? .95f : 1.0f; r.cam.pos.set(best); r.cam.lookAt(new V(a).add(0, -.12f * best.dist(a), 0)); V lz = new V(best).add(0, .8f, 0); float k = set.equals("neon") ? 4.5f : (set.equals("luna") ? 2.8f : set.equals("tiesos") ? 3.4f : 1.3f); r.light(lz.x, lz.y, lz.z, 7, k, k * .93f, k * .86f); r.focus = best.dist(a); r.blur = .38f; r.aberration = 0; r.fade[3] = 0; r.time = pl.t;
        V x = new V(best).sub(a); float l2 = x.len2(); for (Toma.Persona q : c.gente) { if (q.estrella || q.dib == null) continue; Piel.Dibujo b = q.dib; float px = b.x - a.x, py = b.y - a.y, pz = b.z - a.z, u = (px * x.x + py * x.y + pz * x.z) / l2; if (u < .15f || u > 1.25f) continue; float ex = px - x.x * u, ey = py - x.y * u, ez = pz - x.z * u; b.oculto = ex * ex + ez * ez < .45f && Math.abs(ey) < 1.2f; }
        r.render(pl.fx); r.w = w0; r.h = h0; r.target = t0; r.scale = sc; r.blur = bl; r.focus = fo; r.aberration = ab; pl.fx.clear();
    }

    /** Text as big as it can be in that width. */
    private static float cabe(Ui u, int f, String t, float px, float w) { float a = u.ancho(f, t, px); return a > w ? px * w / a : px; }
    /** Splits a name in two lines when it is long; the longest line decides the size. */
    private static String[] lineas(Ui u, String t, float px, float w) {
        if (u.ancho(Ui.TITULO, t, px) <= w || t.indexOf(' ') < 0) return new String[]{t}; String[] p = t.split(" "); int k = 1; float best = 1e9f; for (int i = 1; i < p.length; i++) { float a = u.ancho(Ui.TITULO, une(p, 0, i), px), b = u.ancho(Ui.TITULO, une(p, i, p.length), px); if (Math.max(a, b) < best) { best = Math.max(a, b); k = i; } } return new String[]{une(p, 0, k), une(p, k, p.length)};
    }
    private static String une(String[] p, int a, int b) { StringBuilder s = new StringBuilder(); for (int i = a; i < b; i++) s.append(i > a ? " " : "").append(p[i]); return s.toString(); }

    private void compone(Ui u, Estreno e, Peliculas.Pelicula p) {
        float w = u.w, h = u.h, cx = w / 2; Directores.Director d = Directores.dame(e.director); String may = e.actor.toUpperCase(new java.util.Locale("es")); int st = V.modulo(e.estilo, ESTILOS.length);
        switch (st) {
            case 0: {
                foto(u, 0, 0, w, h, 0, 1); degrada(u, 0, 0, w, 300, .72f, 0); degrada(u, 0, h * .55f, w, h * .45f, 0, .94f); u.texto(Ui.TEXTO, "Una película de " + d.nombre, cx, 70, 36, Ui.CEN, Hud.CREMA, 1, 0, 3); u.texto(Ui.TITULO, may, cx, 148, cabe(u, Ui.TITULO, may, 104, w * .86f), Ui.CEN, Hud.CREMA, 1, 0x120E14, 6);
                float y = nombre(u, e.titulo, cx, h - 330, 168, w * .90f, Hud.AMAR, 0x120E14, 15, -.035f, true); u.parrafo(Ui.TEXTO, p.lema, cx, y + 22, 36, w * .9f, Ui.CEN, Hud.CREMA, 1); letra(u, e, d, h - 78, Hud.CREMA); break; }
            case 1: {
                foto(u, 0, 0, w, h, 0, 1); degrada(u, 0, h * .46f, w, h * .54f, 0, .97f); u.gira(cx, h * .5f, 0, 1); for (int i = 0; i < 14; i++) { float x = i * 110 - 60; u.cuadro(x + 55, 0, x + 110, 0, x + 55, 44, x, 44, i % 2 == 0 ? Hud.AMAR : 0x17141C, 1); } u.quieto(); u.texto(Ui.TITULO, may, 60, 122, cabe(u, Ui.TITULO, may, 92, w * .6f), Ui.IZQ, 0xFFFFFF, 1, 0x120E14, 7); u.texto(Ui.TITULO, "CONTRA EL SUELO", 62, 192, 40, Ui.IZQ, Pantallas.cla(d.color, .2f), 1, 0x120E14, 4);
                float y = nombre(u, e.titulo.toUpperCase(new java.util.Locale("es")), cx, h - 330, 190, w * .94f, 0xFFB422, 0x7A1408, 16, 0, true); u.texto(Ui.TITULO, "Dirigida por " + d.nombre, cx, y + 26, 44, Ui.CEN, 0xFFFFFF, 1, 0x120E14, 4); letra(u, e, d, h - 78, 0xE8D8C8); break; }
            case 2: {
                u.caja(0, 0, w, h, 0, 0xF2F0EA, 1); foto(u, 90, 90, w - 180, h * .62f, .12f, .12f + (h * .62f) / (w - 180) * (w / h)); String t = e.titulo.toLowerCase(new java.util.Locale("es")); float y = h * .62f + 90; u.texto(Ui.TITULO, t, 90, y + 90, cabe(u, Ui.TITULO, t, 84, w - 180), Ui.IZQ, 0x161418, 1); u.texto(Ui.TEXTO, "un filme de " + d.nombre.toLowerCase(new java.util.Locale("es")), 92, y + 168, 38, Ui.IZQ, 0x5A565E, 1); u.texto(Ui.TEXTO, "con " + e.actor.toLowerCase(new java.util.Locale("es")) + " y el suelo", 92, y + 218, 38, Ui.IZQ, 0x5A565E, 1); u.caja(92, y + 262, 120, 5, 0, 0xB8242A, 1); letra(u, e, d, h - 70, 0x6A666E); break; }
            case 3: {
                int f = 0xF0C4B8, o = 0x8A2436; u.caja(0, 0, w, h, 0, f, 1); u.caja(36, 36, w - 72, h - 72, 10, 0, 0, 0, 0, o, 9); u.caja(56, 56, w - 112, h - 112, 6, 0, 0, 0, 0, o, 3); float iw = w * .66f, ih = h * .50f, x = cx - iw / 2, y = 330; u.caja(x - 26, y - 26, iw + 52, ih + 52, 8, 0xC89030, 1); u.caja(x - 14, y - 14, iw + 28, ih + 28, 4, f, 1); foto(u, x, y, iw, ih, .5f - iw / w * .42f, 0); u.texto(Ui.TEXTO, d.nombre + " presenta", cx, 118, 36, Ui.CEN, o, 1); nombre(u, e.titulo, cx, 214, 104, w * .80f, o, f, 0, 0, false); u.texto(Ui.TITULO, may, cx, y + ih + 92, cabe(u, Ui.TITULO, may, 72, w * .7f), Ui.CEN, 0x7A3C1C, 1); u.texto(Ui.TEXTO, "en el papel de " + e.actor, cx, y + ih + 148, 32, Ui.CEN, o, 1); letra(u, e, d, cx, h - 118, w * .78f, o); break; }
            default: {
                u.caja(0, 0, w, h, 0, 0x101216, 1); foto(u, 92, 150, w - 92, h - 330, 0, 0); degrada(u, 92, h - 480, w - 92, 300, 0, .85f); u.caja(0, 0, 92, h, 0, d.color, Pantallas.osc(d.color, .5f), 1, 1, 0, 0); u.gira(46, h / 2, -1.5708f, 1); u.texto(Ui.TITULO, e.titulo.toUpperCase(new java.util.Locale("es")), 46, h / 2, cabe(u, Ui.TITULO, e.titulo.toUpperCase(new java.util.Locale("es")), 56, h * .72f), Ui.CEN, 0xFFFFFF, 1); u.quieto(); u.caja(92, 0, w - 92, 150, 0, Hud.AMAR, 1); u.texto(Ui.TITULO, "VÍDEO", 130, 76, 92, Ui.IZQ, 0x17141C, 1); u.texto(Ui.TITULO, "BOBINA", 130 + u.ancho(Ui.TITULO, "VÍDEO", 92) + 26, 76, 92, Ui.IZQ, 0xD42A1E, 1);
                float y = nombre(u, e.titulo, cx + 46, h - 330, 138, w * .82f, 0x7AF0A0, 0x0A1E14, 13, -.04f, true); u.texto(Ui.TITULO, "con " + e.actor + " · de " + d.nombre, cx + 46, y + 24, 42, Ui.CEN, 0xFFFFFF, 1, 0x101216, 4); u.gira(w - 190, 330, .22f, 1); u.disco(w - 190, 330, 132, 0xD42A1E, 1); u.aro(w - 190, 330, 116, 5, 1, 0xFFFFFF, 1, 0xFFFFFF, 1); u.texto(Ui.TITULO, "¡BASADA EN", w - 190, 292, 32, Ui.CEN, 0xFFFFFF, 1); u.texto(Ui.TITULO, "GOLPES", w - 190, 334, 46, Ui.CEN, Hud.AMAR, 1); u.texto(Ui.TITULO, "REALES!", w - 190, 376, 32, Ui.CEN, 0xFFFFFF, 1); u.quieto(); letra(u, e, d, cx + 46, h - 78, w * .80f, 0xE8F0E8); }
        }
    }
    /** The photograph, keeping its proportions: u0 is where it starts from the left. */
    private void foto(Ui u, float x, float y, float w, float h, float u0, float sobra) { float ar = w / h, tr = (float) W / H; if (ar <= tr) { float k = ar / tr; float a = V.clamp(sobra == 1 ? 0 : (1 - k) / 2, 0, 1 - k); u.foto(tFoto, x, y, w, h, a, 1, a + k, 0, 0xFFFFFF, 1); } else { float k = tr / ar, a = (1 - k) * .42f; u.foto(tFoto, x, y, w, h, 0, 1 - a, 1, 1 - a - k, 0xFFFFFF, 1); } }
    private static void degrada(Ui u, float x, float y, float w, float h, float a0, float a1) { u.caja(x, y, w, h, 0, 0x0A070C, 0x0A070C, a0, a1, 0, 0); }
    /** The name in one or two lines, its last line at y. Returns where the text underneath goes. */
    private static float nombre(Ui u, String t, float cx, float y, float px, float ancho, int c, int borde, float grueso, float ang, boolean abajo) {
        String[] l = lineas(u, t, px * .62f, ancho); float p = px; for (String s : l) p = Math.min(p, cabe(u, Ui.TITULO, s, px, ancho)); float alto = p * .92f, y0 = abajo ? y - (l.length - 1) * alto : y - (l.length - 1) * alto / 2; for (int i = 0; i < l.length; i++) { float ly = y0 + i * alto; u.gira(cx, y0, ang, 1); if (grueso > 0) { u.texto(Ui.TITULO, l[i], cx + p * .045f, ly + p * .06f, p, Ui.CEN, borde, .8f, borde, grueso); u.texto(Ui.TITULO, l[i], cx, ly, p, Ui.CEN, c, 1, borde, grueso); } else u.texto(Ui.TITULO, l[i], cx, ly, p, Ui.CEN, c, 1); u.quieto(); } return y + p * .62f;
    }
    /** The small print that nobody reads. */
    private static void letra(Ui u, Estreno e, Directores.Director d, float y, int c) { letra(u, e, d, u.w / 2, y, u.w * .88f, c); }
    private static void letra(Ui u, Estreno e, Directores.Director d, float cx, float y, float w, int c) { String a = "ESTUDIOS TRASTAZO PRESENTA A " + e.actor + " EN «" + e.titulo + "» · DIRIGIDA POR " + d.nombre, b = "ESPECIALISTA " + e.actor + " · DOBLE " + e.actor + " · DOBLE DEL DOBLE " + e.actor + " · MOTOR WALLOP · YA EN CINES"; java.util.Locale es = new java.util.Locale("es"); a = a.toUpperCase(es); b = b.toUpperCase(es); u.texto(Ui.TEXTO, a, cx, y, cabe(u, Ui.TEXTO, a, 25, w), Ui.CEN, c, .85f); u.texto(Ui.TEXTO, b, cx, y + 32, cabe(u, Ui.TEXTO, b, 25, w), Ui.CEN, c, .85f); }
}
