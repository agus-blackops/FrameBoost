package juego;

import java.util.HashMap;
import wallop.Entrada;
import wallop.Plataforma;
import wallop.anim.Esq;
import wallop.gfx.Ui;
import wallop.math.V;

/** Menus, clapperboard, director's cut, report card and the prop catalogue. */
final class Pantallas {
    private static final int TINTA = Hud.TINTA, AMAR = Hud.AMAR, ROJO = Hud.ROJO, CREMA = Hud.CREMA, GRIS = Hud.GRIS, VERDE = Hud.VERDE, AZUL = Hud.AZUL;
    private final Juego j; private final Ui u; private String activo; private float dt; private final HashMap<String, Integer> fotos = new HashMap<>(); private int ctx = -1; private int pest; private boolean malo;
    Pantallas(Juego j) { this.j = j; u = j.ui; }

    // ------------------------------------------------------------------------------------- pieces ----

    private boolean en(float x, float y, float w, float h, float px, float py) { return px >= x && px <= x + w && py >= y && py <= y + h; }
    /** A finger or click that started and ended on this box. */
    private boolean pulsa(String id, float x, float y, float w, float h) { Entrada.Dedo d = j.in.d[0]; boolean in = en(x, y, w, h, d.x, d.y); if (d.nuevo && in) activo = id; if (d.fin && id.equals(activo)) { activo = null; if (in && Math.hypot(d.x - d.x0, d.y - d.y0) < 60) { j.son.toca("clic", null, 1, 1); return true; } } return false; }
    private boolean hundido(String id) { return id.equals(activo); }
    private boolean encima(float x, float y, float w, float h) { return !Plataforma.p.touch() && en(x, y, w, h, j.in.mx, j.in.my); }
    private boolean boton(String id, String t, String ic, float x, float y, float w, float h, int c) {
        boolean ab = hundido(id), so = encima(x, y, w, h), ok = pulsa(id, x, y, w, h); float o = ab ? 3 : 0, px = Math.min(h * .44f, 30); boolean claro = c == AMAR || c == CREMA || c == VERDE; int tc = claro ? TINTA : CREMA; if (so && !ab) { u.gira(x + w * .5f, y + h * .5f, 0, 1.025f); }
        u.caja(x, y + 5, w, h, 14, osc(c, .45f), 1); u.caja(x, y + o, w, h, 14, cla(c, so ? .22f : .10f), c, 1, 1, TINTA, 2.5f); float iw = ic == null ? 0 : h * .62f, tw = t.isEmpty() ? 0 : u.ancho(Ui.TITULO, t, px), g = ic != null && !t.isEmpty() ? 10 : 0; while (tw + iw + g > w - 20 && px > 11) { px--; tw = u.ancho(Ui.TITULO, t, px); } float x0 = x + (w - iw - g - tw) * .5f; if (ic != null) u.icono(ic, x0 + iw * .5f, y + h * .5f + o, iw, tc, 1); if (!t.isEmpty()) u.texto(Ui.TITULO, t, x0 + iw + g, y + h * .5f + o + 1, px, Ui.IZQ, tc, 1); u.quieto(); return ok;
    }
    static int osc(int c, float k) { return (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k); }
    static int cla(int c, float k) { int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255; return (int) (r + (255 - r) * k) << 16 | (int) (g + (255 - g) * k) << 8 | (int) (b + (255 - b) * k); }
    private int foto(String a) { if (ctx != System.identityHashCode(j.r.cam) + j.r.info.hashCode()) { ctx = System.identityHashCode(j.r.cam) + j.r.info.hashCode(); } Integer t = fotos.get(a); if (t == null) { try { t = u.picture(a); } catch (RuntimeException e) { t = 0; } fotos.put(a, t); } return t; }
    void olvida() { fotos.clear(); }
    /** Yellow and black film tape. */
    private void cinta(float y, float h, float des) { u.caja(0, y, u.w, h, 0, AMAR, 1); for (float x = -h * 2 + des % (h * 2); x < u.w + h; x += h * 2) u.cuadro(x + h, y, x + h * 2, y, x + h, y + h, x, y + h, TINTA, 1); }
    private void velo(float a) { u.caja(0, 0, u.w, u.h, 0, 0x0E0C12, a); }
    private void claquetas(float x, float y, float t, float g, int n, int de) { for (int i = 0; i < de; i++) u.icono("claqueta", x + i * (t + g), y, t, i < n ? AMAR : 0x6A6476, i < n ? 1 : .55f); }
    private boolean volver() { return boton("atras", "", "izq", 24, 22, 56, 50, CREMA); }
    private void logo(float x, float y, float e) {
        u.gira(x, y, -.045f, e); u.texto(Ui.TITULO, "TRASTAZO", x + 5, y + 7, 104, Ui.IZQ, TINTA, .55f, TINTA, 11); float w = u.ancho(Ui.TITULO, "TRASTAZO", 104); u.texto(Ui.TITULO, "TRASTAZO", x, y, 104, Ui.IZQ, AMAR, 1, TINTA, 9);
        u.quieto(); u.gira(x, y, -.045f + .10f, e); float cx = x + w + 46, cy = y - 26; u.caja(cx - 44, cy - 44, 88, 88, 20, 0xF0482E, ROJO, 1, 1, TINTA, 5); u.texto(Ui.TITULO, "2", cx, cy + 2, 76, Ui.CEN, CREMA, 1, TINTA, 4); u.quieto();
    }

    void cargando() { float cx = u.w * .5f, cy = u.h * .5f; cinta(0, 26, 0); cinta(u.h - 26, 26, 0); u.icono("claqueta", cx, cy - 60, 120, AMAR, 1); String t = j.estado == Juego.MONTANDO ? "Montando el plató…" : "Trastazo 2"; u.texto(Ui.TITULO, t, cx, cy + 50, 44, Ui.CEN, CREMA, 1); u.texto(Ui.TEXTO, j.estado == Juego.MONTANDO && j.esc != null ? j.peli.titulo + " · " + j.esc.titulo : (j.estado == Juego.MONTANDO ? j.peli.titulo : "Encendiendo los focos…"), cx, cy + 100, 20, Ui.CEN, GRIS, 1); }

    // -------------------------------------------------------------------------------------- frame ----

    void dibuja(float dt) {
        this.dt = dt; if (j.in.d[0].nuevo) activo = null; float a = Math.min(1, j.tEstado * 5);
        switch (j.estado) {
            case Juego.TITULO: titulo(); break; case Juego.PELIS: velo(.62f * a); pelis(false); break; case Juego.LIBRES: velo(.62f * a); pelis(true); break; case Juego.ESCENAS: velo(.70f * a); escenas(); break; case Juego.CLAQUETA: claqueta(); break;
            case Juego.RODANDO: j.hud.dibuja(dt, !j.catalogo); if (j.catalogo) catalogo(); if (j.tEstado < .7f && j.esc != null) { float p = j.tEstado / .7f; u.gira(u.w * .5f, u.h * .42f, -.05f, 1 + p * .5f); u.texto(Ui.TITULO, "¡ACCIÓN!", u.w * .5f, u.h * .42f, 90, Ui.CEN, AMAR, 1 - p * p, TINTA, 8); u.quieto(); } break;
            case Juego.CORTEN: { j.hud.dibuja(dt, false); velo(.35f * a); float z = Ui.muelle(j.tEstado / .8f); u.gira(u.w * .5f, u.h * .5f, -.07f, z); u.texto(Ui.TITULO, "¡CORTEN!", u.w * .5f, u.h * .5f, 130, Ui.CEN, CREMA, 1, ROJO, 13); u.quieto(); break; }
            case Juego.PAUSA: velo(.60f * a); pausa(); break; case Juego.AJUSTES: velo(.72f * a); ajustes(); break; case Juego.REPE: repe(); break; case Juego.PARTE: parte(); break; default:
        }
    }

    private void titulo() {
        float h = u.h; u.caja(0, 0, u.w * .62f, h, 0, 0, 0, 0, 0, 0, 0); logo(56, 150, .72f + .28f * Ui.muelle(j.tEstado / .9f)); u.texto(Ui.TEXTO, "Tú te caes. Ellos graban.", 66, 226, 22, Ui.IZQ, CREMA, 1, TINTA, 2.6f);
        float x = 60, y = 276, w = 330, bh = 62; if (boton("rodar", "¡A rodar!", "claqueta", x, y, w, bh + 8, AMAR)) j.va(Juego.PELIS); y += bh + 26; if (boton("libre", "Plató libre", "caja", x, y, w, bh, CREMA)) j.va(Juego.LIBRES); y += bh + 18; if (boton("ajus", "Ajustes", "ajustes", x, y, Plataforma.p.touch() ? w : w * .56f, bh, CREMA)) { j.volver = Juego.TITULO; j.va(Juego.AJUSTES); } if (!Plataforma.p.touch() && boton("salir", "Salir", null, x + w * .56f + 12, y, w * .44f - 12, bh, 0x5A5468)) j.salir = true;
        int n = j.g.todas(); u.icono("claqueta", x + 18, h - 42, 30, AMAR, 1, TINTA, 2); u.texto(Ui.TITULO, n + " de " + Peliculas.TOTAL + " claquetas", x + 42, h - 41, 22, Ui.IZQ, CREMA, 1, TINTA, 2.6f); u.texto(Ui.TEXTO, "Motor Wallop · v2.0", u.w - 20, h - 24, 14, Ui.DER, CREMA, .75f, TINTA, 1.6f);
    }

    private void pelis(boolean libre) {
        if (volver()) { j.va(Juego.TITULO); return; } u.texto(Ui.TITULO, libre ? "Elige plató" : "Elige película", 100, 47, 38, Ui.IZQ, CREMA, 1); if (libre) u.texto(Ui.TEXTO, "Sin guion, sin reloj y con todo el atrezo.", 100 + u.ancho(Ui.TITULO, "Elige plató", 38) + 24, 50, 18, Ui.IZQ, GRIS, 1); int n = j.g.todas(); u.icono("claqueta", u.w - 158, 47, 32, AMAR, 1); u.texto(Ui.TITULO, n + "/" + Peliculas.TOTAL, u.w - 130, 48, 28, Ui.IZQ, CREMA, 1);
        int k = Peliculas.TODAS.length; float g = 16, m = Math.max(30, (u.w - 5 * 262 - 4 * g) * .5f), w = (u.w - m * 2 - g * (k - 1)) / k, ph = w * 1.5f, y0 = 110 + Math.max(0, (u.h - 110 - ph - 110) * .4f);
        for (int i = 0; i < k; i++) {
            Peliculas.Pelicula q = Peliculas.TODAS[i]; float x = m + i * (w + g), en = Ui.muelle((j.tEstado - i * .06f) / .6f), y = y0 + (1 - en) * 200; boolean ab = libre || j.g.abierta(i); String id = "p" + q.id; boolean so = encima(x, y, w, ph + 84), ok = pulsa(id, x, y, w, ph + 84); if (hundido(id)) u.gira(x + w / 2, y + ph / 2, 0, .97f); else if (so) u.gira(x + w / 2, y + ph / 2, 0, 1.02f);
            u.caja(x - 4, y - 4, w + 8, ph + 92, 16, 0x241F2C, 0x1A1622, .96f, .96f, ab ? q.color : 0x4A4456, 3); cartel(q, x + 4, y + 4, w - 8, ph - 8, ab ? 1 : .32f);
            if (!ab) { u.icono("candado", x + w / 2, y + ph * .42f, 60, CREMA, .9f); u.texto(Ui.TEXTO, "Consigue " + Peliculas.ABRE[i], x + w / 2, y + ph * .42f + 52, 17, Ui.CEN, CREMA, 1); u.texto(Ui.TEXTO, "claquetas", x + w / 2, y + ph * .42f + 74, 17, Ui.CEN, CREMA, 1); }
            float px = 21; while (u.ancho(Ui.TITULO, q.titulo, px) > w * 1.75f) px--; u.parrafoTit(q.titulo, x + w / 2, y + ph + 16, px, w - 14, CREMA); if (!libre) { u.icono("claqueta", x + w / 2 - 34, y + ph + 68, 20, AMAR, ab ? 1 : .4f); u.texto(Ui.TITULO, j.g.claquetas(q) + "/12", x + w / 2 - 14, y + ph + 69, 19, Ui.IZQ, CREMA, ab ? 1 : .5f); } else u.texto(Ui.TEXTO, q.genero, x + w / 2, y + ph + 69, 15, Ui.CEN, cla(q.color, .3f), 1);
            u.quieto(); if (ok) { if (!ab) j.son.toca("no", null, 1, 1); else if (libre) { j.libre(q); return; } else { j.peli = q; j.va(Juego.ESCENAS); return; } }
        }
    }
    private void cartel(Peliculas.Pelicula q, float x, float y, float w, float h, float a) { int f = foto("ui/cartel_" + q.id + ".jpg"); u.caja(x, y, w, h, 12, q.color, q.oscuro, a, a, 0, 0); if (f != 0) { float r = w / h, tr = 2 / 3f; if (r < tr) { float k = (1 - r / tr) / 2; u.foto(f, x, y, w, h, k, 0, 1 - k, 1, 0xFFFFFF, a); } else { float k = (1 - tr / r) / 2; u.foto(f, x, y, w, h, 0, k, 1, 1 - k, 0xFFFFFF, a); } } }

    private void escenas() {
        if (volver()) { j.va(Juego.PELIS); return; } Peliculas.Pelicula q = j.peli; float ph = Math.min(u.h - 130, 560), pw = ph / 1.5f, x0 = Math.max(40, (u.w - pw - 40 - 760) * .5f), y0 = 96; cartel(q, x0, y0, pw, ph, 1); float x = x0 + pw + 36, w = Math.min(780, u.w - x - 30); u.texto(Ui.TITULO, q.titulo, x, 60, Math.min(40, 40 * w / Math.max(w, u.ancho(Ui.TITULO, q.titulo, 40))), Ui.IZQ, CREMA, 1); u.texto(Ui.TEXTO, q.lema, x, 98, 18, Ui.IZQ, cla(q.color, .35f), 1);
        float y = 126, h = Math.min(126, (u.h - y - 24) / 4 - 12);
        for (Peliculas.Escena e : q.escenas) {
            boolean ab = j.g.abierta(e); String id = "e" + e.id; boolean so = encima(x, y, w, h), ok = pulsa(id, x, y, w, h); if (hundido(id)) u.gira(x + w / 2, y + h / 2, 0, .985f); u.caja(x, y, w, h, 14, so && ab ? 0x3A3346 : 0x2A2434, 0x201B28, .97f, .97f, ab ? q.color : 0x4A4456, 2); u.disco(x + 42, y + h / 2, 26, ab ? q.color : 0x4A4456, 1); if (ab) u.texto(Ui.TITULO, "" + e.num, x + 42, y + h / 2 + 1, 32, Ui.CEN, TINTA, 1); else u.icono("candado", x + 42, y + h / 2, 30, CREMA, .8f);
            float a = ab ? 1 : .5f; u.texto(Ui.TITULO, e.titulo, x + 84, y + h * .32f, 27, Ui.IZQ, CREMA, a); u.parrafo(Ui.TEXTO, ab ? e.guion : "Consigue una claqueta en la escena anterior.", x + 84, y + h * .60f, 17, w - 84 - 150, Ui.IZQ, 0xC8C0D0, a); if (ab) { for (int i = 0; i < 3; i++) u.icono("claqueta", x + w - 118 + i * 36, y + 34, 30, j.g.meta(e.id, i) ? AMAR : 0x6A6476, j.g.meta(e.id, i) ? 1 : .55f); int re = j.g.record(e.id); if (re > 0) u.texto(Ui.TEXTO, "Taquilla: " + Hud.miles(re) + " €", x + w - 18, y + h - 22, 15, Ui.DER, VERDE, 1); }
            u.quieto(); y += h + 12; if (ok) { if (ab) { j.rueda(e); return; } j.son.toca("no", null, 1, 1); }
        }
    }

    /** The clapperboard before a take. */
    private void claqueta() {
        float a = Math.min(1, j.tEstado * 3), fin = 4.2f - j.tEstado, w = 640, h = 372, x = (u.w - w) * .5f, y = (u.h - h) * .5f + 4 + (1 - Ui.muelle(j.tEstado / .7f)) * 500; float ab = -.42f * V.clamp((fin - .12f) / .3f, 0, 1); Peliculas.Escena e = j.esc; cinta(0, 14, 0); cinta(u.h - 14, 14, 0);
        u.sombra(x, y + 10, w, h, 16, 26, .6f); u.caja(x, y, w, h, 16, 0x26222C, 0x17141C, 1, 1, CREMA, 3); barra(x, y - 2, w); u.gira(x + 14, y - 4, ab, 1); barra(x, y - 48, w); u.quieto(); u.disco(x + 18, y - 4, 9, 0x9A9AA4, 1); u.disco(x + 18, y - 4, 4, 0x4A4A52, 1);
        float ty = y + 72; u.texto(Ui.TEXTO, "PELÍCULA", x + 28, ty, 14, Ui.IZQ, GRIS, 1); u.texto(Ui.TITULO, e.peli.titulo, x + 28, ty + 26, 27, Ui.IZQ, CREMA, 1); u.caja(x + 24, ty + 48, w - 48, 2, 1, CREMA, .35f); ty += 68; u.texto(Ui.TEXTO, "ESCENA", x + 28, ty, 14, Ui.IZQ, GRIS, 1); u.texto(Ui.TITULO, e.num + " · " + e.titulo, x + 28, ty + 26, 27, Ui.IZQ, AMAR, 1); u.texto(Ui.TEXTO, "TOMA", x + w - 110, ty, 14, Ui.IZQ, GRIS, 1); u.texto(Ui.TITULO, "" + j.toma, x + w - 110, ty + 27, 34, Ui.IZQ, AMAR, 1); u.caja(x + 24, ty + 50, w - 48, 2, 1, CREMA, .35f); ty += 74;
        for (int i = 0; i < 3; i++) { boolean ya = j.g.meta(e.id, i); u.icono(ya ? "ok" : "claqueta", x + 42, ty, i == 0 ? 28 : 24, ya ? VERDE : (i == 0 ? AMAR : 0xB8B0C4), 1); u.texto(Ui.TEXTO, e.metas[i].txt, x + 66, ty + 1, i == 0 ? 21 : 19, Ui.IZQ, i == 0 ? CREMA : 0xD0C8D8, 1); ty += 34; } u.texto(Ui.TEXTO, "Dir.: Pilar Trueno", x + w - 24, y + h - 24, 15, Ui.DER, GRIS, 1);
        bocadillo(j.frase, u.w * .5f, u.h - 84, a); u.texto(Ui.TEXTO, Plataforma.p.touch() ? "Toca para empezar" : "Pulsa Espacio para empezar", u.w * .5f, u.h - 34, 16, Ui.CEN, CREMA, .5f + .4f * (float) Math.sin(j.t * 4), TINTA, 2);
    }
    private void barra(float x, float y, float w) { u.caja(x, y, w, 44, 8, CREMA, 1); float n = 8, s = w / n; for (int i = 0; i < n; i++) u.cuadro(x + i * s + s * .30f, y + 3, x + i * s + s * .80f, y + 3, x + i * s + s * .55f, y + 41, x + i * s + s * .05f, y + 41, TINTA, 1); u.caja(x, y, w, 44, 8, 0, 0, 0, 0, TINTA, 3); }
    /** What the director says. */
    private void bocadillo(String s, float cx, float y, float a) { float w = u.ancho(Ui.TITULO, s, 25) + 96; u.sombra(cx - w / 2, y - 24, w, 56, 18, 14, .4f * a); u.caja(cx - w / 2, y - 28, w, 56, 18, CREMA, 0xE8E0CC, a, a, TINTA, 3); u.icono("musica", cx - w / 2 + 34, y, 0, 0, 0); u.icono("sonido", cx - w / 2 + 34, y, 32, ROJO, a); u.texto(Ui.TITULO, s, cx + 20, y + 1, 25, Ui.CEN, TINTA, a); }

    private void pausa() {
        float w = 380, x = (u.w - w) * .5f, y = u.h * .5f - 230; u.texto(Ui.TITULO, "Pausa", u.w * .5f, y, 56, Ui.CEN, CREMA, 1); if (j.esc != null) u.texto(Ui.TEXTO, j.peli.titulo + " · " + j.esc.titulo, u.w * .5f, y + 42, 18, Ui.CEN, GRIS, 1); y += 70; float h = 58, g = 16;
        if (boton("seguir", "Seguir rodando", "play", x, y, w, h, AMAR)) { j.va(Juego.RODANDO); return; } y += h + g; if (boton("rep", "Ver repetición", "repetir", x, y, w, h, CREMA)) { j.repite(false); return; } y += h + g; if (boton("otra", j.esc != null ? "Otra toma" : "Plató como nuevo", "claqueta", x, y, w, h, CREMA)) { j.otraToma(); return; } y += h + g; if (boton("aju", "Ajustes", "ajustes", x, y, w, h, CREMA)) { j.volver = Juego.PAUSA; j.va(Juego.AJUSTES); return; } y += h + g; if (boton("fuera", "Salir del rodaje", "casa", x, y, w, h, 0x5A5468)) { boolean e = j.esc != null; j.va(Juego.TITULO); if (e) j.va(Juego.ESCENAS); }
    }

    private float desliza(String id, String t, String ic, float x, float y, float w, float v, float a, float b, String val) { u.icono(ic, x + 16, y, 26, AMAR, 1); u.texto(Ui.TEXTO, t, x + 42, y, 19, Ui.IZQ, CREMA, 1); float bx = x + 230, bw = w - 230 - 76, k = (v - a) / (b - a); Entrada.Dedo d = j.in.d[0]; if (d.nuevo && en(bx - 20, y - 26, bw + 40, 52, d.x, d.y)) activo = id; if (d.abajo && id.equals(activo)) { k = V.clamp((d.x - bx) / bw, 0, 1); v = a + (b - a) * k; } if (d.fin && id.equals(activo)) { activo = null; j.son.toca("clic", null, 1, 1); } u.caja(bx, y - 5, bw, 10, 5, 0x3A3446, 1); u.caja(bx, y - 5, bw * k, 10, 5, AMAR, 1); u.disco(bx + bw * k, y, 15, CREMA, 1); u.texto(Ui.TEXTO, val, x + w, y, 18, Ui.DER, CREMA, 1); return v; }
    private boolean llave(String id, String t, float x, float y, float w, boolean v) { boolean ok = pulsa(id, x, y - 24, w, 48); if (ok) v = !v; u.texto(Ui.TEXTO, t, x, y, 18, Ui.IZQ, CREMA, 1); float bx = x + w - 58; u.caja(bx, y - 15, 58, 30, 15, v ? VERDE : 0x3A3446, 1); u.disco(bx + (v ? 43 : 15), y, 12, CREMA, 1); return v; }
    private void ajustes() {
        if (volver()) { j.g.guarda(); j.va(j.volver); return; } u.texto(Ui.TITULO, "Ajustes", 100, 47, 38, Ui.IZQ, CREMA, 1); Guardado g = j.g; float w = Math.min(960, u.w - 80), x = (u.w - w) * .5f, y = 96; u.caja(x - 24, y, w + 48, 500, 18, 0x241F2C, 0x1A1622, .96f, .96f, 0x4A4456, 2); y += 44; float l = w;
        g.sonido = desliza("vs", "Sonido", "sonido", x, y, l, g.sonido, 0, 1, Math.round(g.sonido * 100) + "%"); y += 50; g.musica = desliza("vm", "Música", "musica", x, y, l, g.musica, 0, 1, Math.round(g.musica * 100) + "%"); y += 50; g.sensible = desliza("se", "Cámara: velocidad", "camara", x, y, l, g.sensible, .3f, 2.5f, String.format(java.util.Locale.ROOT, "x%.1f", g.sensible).replace('.', ',')); y += 58;
        u.icono("ojo", x + 16, y, 26, AMAR, 1); u.texto(Ui.TEXTO, "Calidad gráfica", x + 42, y, 19, Ui.IZQ, CREMA, 1); String[] c = {"Baja", "Media", "Alta"}; for (int i = 0; i < 3; i++) { float bw = (l - 230 - 24) / 3, bx = x + 230 + i * (bw + 12); if (pulsa("q" + i, bx, y - 23, bw, 46)) j.calidad(i); boolean s = g.calidad == i; u.caja(bx, y - 22, bw, 44, 11, s ? AMAR : 0x3A3446, 1); u.texto(Ui.TITULO, c[i], bx + bw / 2, y + 1, 22, Ui.CEN, s ? TINTA : CREMA, 1); } y += 62;
        float cw = (l - 60) / 2, x2 = x + cw + 60; g.auto = llave("au", "Resolución automática (va más fluido)", x, y, cw, g.auto); boolean san = llave("sa", "Sangre de mentira", x2, y, cw, g.sangre); if (san != g.sangre) { g.sangre = san; if (j.pl != null) j.pl.sangre = san; } y += 54; g.invierte = llave("in", "Invertir cámara arriba/abajo", x, y, cw, g.invierte); g.ayuda = llave("ay", "Ayuda de controles en pantalla", x2, y, cw, g.ayuda); y += 54; if (Plataforma.p.touch()) g.vibra = llave("vi", "Vibración", x, y, cw, g.vibra); g.fps = llave("fp", "Mostrar fps", Plataforma.p.touch() ? x2 : x, y, cw, g.fps);
        u.texto(Ui.TEXTO, "Motor Wallop, hecho para este juego · Letras: Lilita One y Rubik (licencia OFL)", u.w * .5f, u.h - 62, 15, Ui.CEN, GRIS, 1); String i = j.r.info; while (u.ancho(Ui.TEXTO, i, 13) > u.w - 60) i = i.substring(0, i.length() - 4); u.texto(Ui.TEXTO, i, u.w * .5f, u.h - 36, 13, Ui.CEN, GRIS, .8f);
    }

    private void repe() {
        float b = 58; u.caja(0, 0, u.w, b, 0, 0, 1); u.caja(0, u.h - b, u.w, b, 0, 0, 1); if (j.t % 1.2f < .8f) u.disco(38, b / 2, 9, ROJO, 1); u.texto(Ui.TITULO, "REPETICIÓN", 58, b / 2 + 1, 24, Ui.IZQ, CREMA, 1); u.texto(Ui.TEXTO, "Cámara " + (j.tipoPlano + 1) + " · x" + String.format(java.util.Locale.ROOT, "%.2f", j.rv).replace('.', ','), u.w - 28, b / 2, 17, Ui.DER, GRIS, 1);
        if (j.repeAuto) { u.texto(Ui.TEXTO, Plataforma.p.touch() ? "Toca para saltar" : "Clic para saltar", u.w * .5f, u.h - b / 2, 17, Ui.CEN, CREMA, .8f); return; }
        float y = u.h - b + 6, h = 46, x = 20; if (boton("rx", "", "izq", x, y - 6, 54, h, CREMA)) { j.finRepe(); return; } x += 64; if (boton("rp", "", j.repePausa ? "play" : "pausa", x, y - 6, 54, h, AMAR)) j.repePausa = !j.repePausa; x += 64; if (boton("rc", "", "camara", x, y - 6, 54, h, CREMA)) j.siguientePlano(); x += 64; if (boton("rv", j.rv > .8f ? "x1" : (j.rv > .3f ? "x0,5" : "x0,25"), null, x, y - 6, 76, h, CREMA)) j.rv = j.rv > .8f ? .5f : (j.rv > .3f ? .25f : 1f); x += 100; float w = u.w - x - 40, k = (j.rt - j.r0) / Math.max(.1f, j.r1 - j.r0); Entrada.Dedo d = j.in.d[0]; if (d.nuevo && en(x - 14, y - 12, w + 28, 60, d.x, d.y)) activo = "rt"; if (d.abajo && "rt".equals(activo)) { float n = j.r0 + (j.r1 - j.r0) * V.clamp((d.x - x) / w, 0, 1); if (Math.abs(n - j.rt) > .02f) { j.rt = n; j.pl.rep.empieza(j.pl, n); j.foco.set(j.pl.rep.donde(n, new V())); } } u.caja(x, y + 13, w, 8, 4, 0x4A4456, 1); u.caja(x, y + 13, w * k, 8, 4, AMAR, 1); if (j.pl.esp.mejorT > j.r0) u.icono("estrella", x + w * (j.pl.esp.mejorT - j.r0) / (j.r1 - j.r0), y + 17, 22, ROJO, 1); u.disco(x + w * k, y + 17, 12, CREMA, 1);
    }

    /** Report card of the take: slates, bones and box office. */
    private void parte() {
        float te = j.tEstado, w = Math.min(640, u.w * .56f), x = 34 - (1 - Ui.muelle(te / .7f)) * 700, y = 26, h = u.h - 52; Espectaculo e = j.pl.esp; u.sombra(x, y + 6, w, h, 18, 24, .5f); u.caja(x, y, w, h, 18, 0x2A2434, 0x1A1622, .95f, .95f, CREMA, 2.5f); float cx = x + w / 2; u.texto(Ui.TITULO, j.peli.titulo, x + 28, y + 34, 22, Ui.IZQ, GRIS, 1); u.texto(Ui.TITULO, j.esc.num + " · " + j.esc.titulo, x + 28, y + 66, 34, Ui.IZQ, CREMA, 1); u.texto(Ui.TEXTO, "Toma " + j.toma, x + w - 28, y + 36, 18, Ui.DER, GRIS, 1);
        float yy = y + 116; for (int i = 0; i < 3; i++) { boolean ok = j.hecha[i], ya = j.g.meta(j.esc.id, i); float z = ok ? Ui.muelle((te - .6f - i * .28f) / .5f) : 1; if (ok && te > .6f + i * .28f && te - dt <= .6f + i * .28f) j.son.toca("logro", null, .7f, 1 + i * .12f); u.icono("claqueta", x + 50, yy, 40, 0x5A5468, .6f); if (ya || ok) { u.gira(x + 50, yy, 0, ok ? z : 1); u.icono("claqueta", x + 50, yy, 40, AMAR, ok ? 1 : .45f); u.quieto(); } u.texto(Ui.TEXTO, j.esc.metas[i].txt, x + 84, yy + 1, 19, Ui.IZQ, ok ? CREMA : 0xA8A0B4, 1); if (ok) u.icono("ok", x + w - 46, yy, 28, VERDE, Math.min(1, z)); else if (ya) u.texto(Ui.TEXTO, "ya la tenías", x + w - 28, yy, 14, Ui.DER, GRIS, 1); yy += 44; }
        u.caja(x + 24, yy - 6, w - 48, 2, 1, CREMA, .25f); yy += 18; u.icono("hueso", x + 44, yy + 2, 28, CREMA, 1); u.texto(Ui.TITULO, "Parte médico (de mentira)", x + 68, yy + 3, 22, Ui.IZQ, CREMA, 1); cuerpo(x + 92, yy + 34, 1.02f); float px = x + 190, py = yy + 40; int n = (int) e.vale("huesos"); if (e.parte.isEmpty()) u.parrafo(Ui.TEXTO, "Ni un rasguño. El departamento médico se aburre y pide que te esfuerces más.", px, py, 17, w - 220, Ui.IZQ, 0xC8C0D0, 1); else { StringBuilder s = new StringBuilder("Trasto se ha roto "); for (int i = 0; i < e.parte.size(); i++) s.append(i == 0 ? "" : (i == e.parte.size() - 1 ? " y " : ", ")).append(e.parte.get(i)); s.append(". Reposo recomendado: cinco minutos."); u.parrafo(Ui.TEXTO, s.toString(), px, py, e.parte.size() > 7 ? 15 : 17, w - 220, Ui.IZQ, 0xD8D0E0, 1); }
        float by = y + h - 88, ty = by - 104; u.caja(x + 24, ty - 14, w - 48, 2, 1, CREMA, .25f); float k = V.clamp((te - 1.2f) / 1.2f, 0, 1); u.texto(Ui.TEXTO, "Espectáculo", x + 28, ty + 10, 17, Ui.IZQ, 0xC8C0D0, 1); u.texto(Ui.TEXTO, Hud.miles(e.total) + (n > 0 ? "   +" + n * 5 + "% por " + n + (n == 1 ? " hueso" : " huesos") : ""), x + w - 28, ty + 10, 17, Ui.DER, 0xC8C0D0, 1); u.texto(Ui.TITULO, "Taquilla", x + 28, ty + 50, 30, Ui.IZQ, CREMA, 1); u.texto(Ui.TITULO, Hud.miles(Math.round(j.taquilla * k)) + " €", x + w - 28, ty + 50, 44, Ui.DER, VERDE, 1); if (j.nuevoRecord && k >= 1) { float z = Ui.muelle((te - 2.4f) / .5f); u.gira(x + w * .47f, ty + 50, -.08f, z); u.caja(x + w * .47f - 62, ty + 34, 124, 32, 9, ROJO, 1); u.texto(Ui.TITULO, "¡Récord!", x + w * .47f, ty + 51, 22, Ui.CEN, CREMA, 1); u.quieto(); }
        Peliculas.Escena sig = j.esc.num < 4 ? j.esc.peli.escenas[j.esc.num] : null; boolean ab = sig != null && j.g.abierta(sig); float bw = (w - 48 - 36) / 4; float bx = x + 24; if (boton("pm", "Menú", "casa", bx, by, bw, 60, 0x5A5468)) { j.va(Juego.TITULO); j.va(Juego.ESCENAS); return; } bx += bw + 12; if (boton("pr", "Ver", "repetir", bx, by, bw, 60, CREMA)) { j.repite(false); return; } bx += bw + 12; if (boton("po", "Otra", "claqueta", bx, by, bw, 60, ab ? CREMA : AMAR)) { j.otraToma(); return; } bx += bw + 12; if (ab) { if (boton("ps", "Siguiente", null, bx, by, bw, 60, AMAR)) j.rueda(sig); } else { u.caja(bx, by, bw, 60, 14, 0x3A3446, .7f); u.icono(sig == null ? "trofeo" : "candado", bx + bw / 2, by + 30, 30, GRIS, 1); }
        float fw = u.w - (x + w) - 60; if (te > .5f && fw > 200) { float cxx = x + w + 30 + fw / 2, z = Ui.muelle((te - .5f) / .6f); u.gira(cxx, 90, 0, z); float hh = 0; String s = j.frase; float px2 = 24; float tw = Math.min(fw - 40, u.ancho(Ui.TITULO, s, px2)); int lin = (int) Math.ceil(u.ancho(Ui.TITULO, s, px2) / (fw - 60)); hh = lin * 31 + 30; u.sombra(cxx - tw / 2 - 24, 54, tw + 48, hh, 18, 16, .4f); u.caja(cxx - tw / 2 - 24, 50, tw + 48, hh, 18, CREMA, 0xE8E0CC, 1, 1, TINTA, 3); u.parrafo(Ui.TITULO, s, cxx, 50 + hh / 2 - (lin - 1) * 15.4f, px2, fw - 60, Ui.CEN, TINTA, 1); u.quieto(); }
    }
    /** Body chart: what hurts is red. */
    private void cuerpo(float cx, float y, float e) {
        Actor a = j.pl.yo; float[][] p = {{0, 74, 26, 20, 0}, {0, 44, 34, 40, 0}, {0, 8, 26, 28, 0}, {-25, 40, 11, 32, .35f}, {-34, 68, 10, 30, .15f}, {-37, 88, 11, 11, 0}, {25, 40, 11, 32, -.35f}, {34, 68, 10, 30, -.15f}, {37, 88, 11, 11, 0}, {-9, 104, 13, 38, .06f}, {-11, 140, 11, 36, .03f}, {-14, 162, 18, 9, 0}, {9, 104, 13, 38, -.06f}, {11, 140, 11, 36, -.03f}, {14, 162, 18, 9, 0}};
        for (int i = 0; i < Esq.N && i < p.length; i++) { float[] q = p[i]; float d = V.clamp(a.golpes[i] / 9f, 0, 1); int c = a.roto[i] ? (j.t * 2 % 1 < .5f ? 0xFF4A34 : ROJO) : mez(0xE8E0D0, 0xF09A3A, d); u.gira(cx + q[0] * e, y + q[1] * e, q[4], e); float x = cx + q[0] * e; u.caja(x - q[2] / 2, y + q[1] * e - q[3] / 2, q[2], q[3], Math.min(q[2], q[3]) * .48f, c, osc(c, .85f), 1, 1, TINTA, 1.5f); u.quieto(); if (a.roto[i]) { u.icono("rayo", x + 5, y + q[1] * e, 15, CREMA, 1); } }
    }
    private static int mez(int a, int b, float k) { int o = 0; for (int s = 16; s >= 0; s -= 8) { int x = a >> s & 255, y = b >> s & 255; o |= (int) (x + (y - x) * k) << s; } return o; }

    // ---------------------------------------------------------------------------- prop catalogue ----

    private static final String[] PEST = {"Madera", "Blando", "Romper", "¡Bum!", "Motor", "Pesado", "Gente"}, PIC = {"caja", "corazon", "mas", "bomba", "coche", "bola", "persona"};
    private void catalogo() {
        float ph = 304, y = u.h - ph, W = Math.min(u.w - 40, 1240), x = (u.w - W) * .5f; u.sombra(0, y, u.w, ph, 0, 26, .5f); u.caja(0, y, u.w, ph + 20, 18, 0x2A2434, 0x1A1622, .95f, .95f, AMAR, 2.5f); float bw = (W - 6 * 8 - 70) / 7; for (int i = 0; i < 7; i++) { float bx = x + i * (bw + 8); if (pulsa("t" + i, bx, y + 12, bw, 44)) pest = i; boolean s = pest == i; u.caja(bx, y + 14, bw, 40, 11, s ? AMAR : 0x3A3446, 1); float px = 20; while (u.ancho(Ui.TITULO, PEST[i], px) > bw - 12) px--; u.texto(Ui.TITULO, PEST[i], bx + bw / 2, y + 35, px, Ui.CEN, s ? TINTA : CREMA, 1); } if (boton("cx", "", "no", x + W - 54, y + 12, 54, 42, ROJO)) { j.catalogo = false; return; }
        int f = foto("ui/atrezo.png"), k = 0; float gx = x, gy = y + 68, c = 104, gap = 10; int col = (int) ((W - 190 + gap) / (c + gap)); boolean gente = pest == 6; if (gente) { col = (int) ((W - 190 + gap) / (c * .86f + gap)); c *= .86f; }
        if (gente) for (int i = 0; i < Reparto.TODOS.length; i++) ficha(Reparto.TODOS[i], Reparto.ficha(Reparto.TODOS[i]).nombre.split(" ")[0], Atrezo.CATALOGO.length + i, f, gx + (k % col) * (c + gap), gy + (k++ / col) * (c + 12), c, 0); else for (int i = 0; i < Atrezo.CATALOGO.length; i++) if (Atrezo.CATALOGO[i][2].equals(PEST[pest])) ficha(Atrezo.CATALOGO[i][0], Atrezo.CATALOGO[i][1], i, f, gx + (k % col) * (c + gap), gy + (k++ / col) * (c + 12), c, 1);
        float ax = x + W - 172, ay = y + 72; if (boton("cb", "Quitar", "borrar", ax, ay, 172, 48, CREMA)) j.borra(); ay += 60; if (boton("cv", "Vaciar", "giro", ax, ay, 172, 48, CREMA)) j.vacia(); ay += 60; if (gente) malo = llave("cm", "Enfadado", ax, ay + 24, 172, malo); else u.parrafo(Ui.TEXTO, "Aparece en el aro verde. Mueve la cámara para apuntar.", ax, ay + 12, 14, 172, Ui.IZQ, GRIS, 1);
        // the picture above still turns the camera
        Entrada.Dedo d = j.in.d[0]; if (d.nuevo) d.uso = d.y < y ? 9 : 0; if (d.abajo && d.uso == 9) j.mira(d.dx, d.dy);
    }
    private void ficha(String id, String n, int cel, int f, float x, float y, float c, int tipo) { String k = "i" + id; boolean ok = pulsa(k, x, y, c, c + 4); if (hundido(k)) u.gira(x + c / 2, y + c / 2, 0, .94f); boolean so = encima(x, y, c, c); u.caja(x, y, c, c, 12, so ? 0x5A5070 : 0x443C54, 0x322C40, 1, 1, 0x5A5468, 1.5f); if (f != 0) { float q = 1 / 8f; u.foto(f, x + 3, y + 1, c - 6, c - 6, cel % 8 * q, cel / 8 * q, cel % 8 * q + q, cel / 8 * q + q, 0xFFFFFF, 1); } float px = 14; while (u.ancho(Ui.TEXTO, n, px) > c - 6 && px > 9) px--; u.caja(x + 2, y + c - 21, c - 4, 19, 8, TINTA, .75f); u.texto(Ui.TEXTO, n, x + c / 2, y + c - 11, px, Ui.CEN, CREMA, 1); u.quieto(); if (ok && !j.pon(id, malo)) j.son.toca("no", null, 1, 1); }
}
