package juego;

import java.util.HashMap;
import wallop.Entrada;
import wallop.Plataforma;
import wallop.gfx.Ui;
import wallop.math.V;

/** The screens of the studio: wardrobe, choice of director, première, the film itself and its reviews. */
final class Estudio {
    private static final int TINTA = Hud.TINTA, AMAR = Hud.AMAR, ROJO = Hud.ROJO, CREMA = Hud.CREMA, GRIS = Hud.GRIS, VERDE = Hud.VERDE, VIOLETA = 0x4A4456, TENUE = 0xC8C0D0;
    private final Juego j; private final Ui u; private final Pantallas p;
    Estudio(Juego j, Pantallas p) { this.j = j; u = j.ui; this.p = p; }

    // ------------------------------------------------------------------------------- writing something ----

    interface Fin { void listo(String s); }
    private String quien, texto = ""; private int max; private Fin fin; private boolean may; private float tTecla;
    boolean escribiendo() { return quien != null; }
    void escribe(String que, String ini, int max, Fin f) { quien = que; texto = ini; this.max = max; fin = f; may = ini.isEmpty(); j.in.escrito.setLength(0); }
    void deja() { quien = null; fin = null; }
    private static final String VALE = " ABCDEFGHIJKLMNÑOPQRSTUVWXYZabcdefghijklmnñopqrstuvwxyzáéíóúüÁÉÍÓÚÜ0123456789.,:;-¡!¿?'()&·";
    private void letra(char c) { if (c == 8) { if (!texto.isEmpty()) texto = texto.substring(0, texto.length() - 1); may = texto.isEmpty(); return; } if (c == 13) { termina(); return; } if (VALE.indexOf(c) < 0 || texto.length() >= max || c == ' ' && (texto.isEmpty() || texto.endsWith(" "))) return; texto += c; may = c == ' ' && max > 20 ? may : false; }
    private void termina() { String s = texto.trim(); Fin f = fin; if (s.isEmpty()) { j.son.toca("no", null, 1, 1); return; } deja(); f.listo(s); }
    private static final String[] FILAS = {"1234567890", "QWERTYUIOP", "ASDFGHJKLÑ", "ZXCVBNM,.-", "ÁÉÍÓÚÜ¡!¿?"};
    void teclado() {
        tTecla += p.dt; for (int i = 0; i < j.in.escrito.length() && quien != null; i++) letra(j.in.escrito.charAt(i)); if (quien == null) return; p.velo(.86f); float W = Math.min(980, u.w - 60), x0 = (u.w - W) / 2, y = 34; u.texto(Ui.TITULO, quien, u.w / 2, y + 12, 30, Ui.CEN, CREMA, 1); y += 44;
        u.caja(x0, y, W, 74, 14, 0x241F2C, 0x1A1622, 1, 1, AMAR, 2.5f); float px = 42; while (px > 16 && u.ancho(Ui.TITULO, texto, px) > W - 150) px--; u.texto(Ui.TITULO, texto, u.w / 2, y + 38, px, Ui.CEN, CREMA, 1); if (tTecla % 1 < .55f) u.caja(u.w / 2 + u.ancho(Ui.TITULO, texto, px) / 2 + 4, y + 18, 3, 38, 1, AMAR, 1); u.texto(Ui.TEXTO, texto.length() + "/" + max, x0 + W - 18, y + 38, 16, Ui.DER, GRIS, 1); y += 92;
        float g = 8, w = (W - 9 * g) / 10, h = Math.min(70, (u.h - y - 24) / 6 - g); for (String f : FILAS) { for (int i = 0; i < f.length(); i++) { String c = f.substring(i, i + 1); if (!may) c = c.toLowerCase(new java.util.Locale("es")); if (p.boton("k" + f.charAt(i), c, null, x0 + i * (w + g), y, w, h, 0x4A4456)) { letra(c.charAt(0)); if (quien == null) return; } } y += h + g; }
        float a = w * 1.6f; if (p.boton("k^", may ? "ABC" : "abc", null, x0, y, a, h, may ? CREMA : 0x5A5468)) may = !may; if (p.boton("k<", "", "izq", x0 + a + g, y, a, h, 0x5A5468)) letra((char) 8); if (p.boton("k_", "espacio", null, x0 + 2 * (a + g), y, W - 2 * (a + g) - 2 * (w * 1.9f + g), h, 0x4A4456)) letra(' '); if (p.boton("k0", "Dejar", null, x0 + W - 2 * w * 1.9f - g, y, w * 1.9f, h, 0x5A5468)) { deja(); return; } if (p.boton("kok", "Vale", "ok", x0 + W - w * 1.9f, y, w * 1.9f, h, AMAR)) termina();
    }

    // -------------------------------------------------------------------------------------- wardrobe ----

    private static final String[] PEST = {"Cuerpo", "Pelo", "Cabeza", "Cara", "Espalda", "Traje", "Colores", "Voz"}, PIC = {"persona", "peine", "sombrero", "gafas", "capa", "camiseta", "paleta", "megafono"}; private int pest = 2; private String aviso = ""; private float tAviso;
    private void avisa(String s) { aviso = s; tAviso = 2.8f; }
    void vestuario() {
        Vestuario.Look l = j.g.look; float W = u.w, H = u.h, x = Math.max(W * .42f, W - 780), w = W - x - 26, y = 20; if (p.volver()) { j.dejaVestuario(); return; } u.texto(Ui.TITULO, "Vestuario", 100, 47, 38, Ui.IZQ, CREMA, 1, TINTA, 4);
        float nx = (x - 20) / 2, nw = u.ancho(Ui.TITULO, l.nombre, 34) + 86; u.caja(nx - nw / 2, H - 76, nw, 52, 14, 0x241F2C, .92f); u.texto(Ui.TITULO, l.nombre, nx - 24, H - 49, 34, Ui.CEN, AMAR, 1); u.icono("lapiz", nx + nw / 2 - 32, H - 50, 28, CREMA, 1); if (p.pulsa("nom", nx - nw / 2, H - 76, nw, 52)) { escribe("¿Cómo se llama tu especialista?", l.nombre, 12, new Fin() { @Override public void listo(String s) { j.g.look.nombre = s; j.g.guarda(); } }); return; }
        u.sombra(x, y + 4, w, H - 40, 18, 24, .5f); u.caja(x, y, w, H - 40, 18, 0x2A2434, 0x1A1622, .96f, .96f, AMAR, 2.5f); float tw = (w - 28) / 8; for (int i = 0; i < 8; i++) { float bx = x + 14 + i * tw; if (p.pulsa("v" + i, bx, y + 12, tw, 72)) { pest = i; tAviso = 0; } boolean s = pest == i; if (s) j.enfoca(i); u.caja(bx + 2, y + 14, tw - 4, 68, 11, s ? AMAR : 0x3A3446, 1); u.icono(PIC[i], bx + tw / 2, y + 40, 30, s ? TINTA : CREMA, 1); u.texto(Ui.TEXTO, PEST[i], bx + tw / 2, y + 69, Math.min(14, tw * .19f), Ui.CEN, s ? TINTA : TENUE, 1); }
        float cy = y + 100, cx = x + 18, cw = w - 36; boolean cambia = false;
        if (pest == 6) {
            float rh = Math.min(62, (H - 40 - 100 - 84) / Vestuario.NC); for (int c = 0; c < Vestuario.NC; c++) { int[] q = Vestuario.COLOR[c]; float ry = cy + c * rh + rh / 2; u.texto(Ui.TEXTO, Vestuario.NOMBRE_C[c], cx, ry, 18, Ui.IZQ, CREMA, 1); float sx = cx + 88, sw = Math.min(46, (cw - 88) / 16f); if (q.length <= 12) sw = Math.min(46, (cw - 88) / 12f); for (int i = 0; i < q.length; i++) { float ex = sx + sw * (i + .5f), r = Math.min(sw * .42f, 19); if (p.pulsa("c" + c + "_" + i, ex - sw / 2, ry - rh / 2, sw, rh)) { l.c[c] = i; cambia = true; } if (l.c[c] == i) u.disco(ex, ry, r + 5, AMAR, 1); u.disco(ex, ry, r + 1.5f, TINTA, 1); u.disco(ex, ry, r, q[i], 1); } }
        } else if (pest == 7) {
            Vestuario.Prenda[] q = Vestuario.TODO[Vestuario.VOZ]; for (int i = 0; i < q.length; i++) { boolean ab = Vestuario.tiene(j.g, q[i]); float by = cy + 6 + i * 82; if (p.boton("z" + i, q[i].nombre, ab ? "sonido" : "candado", cx, by, cw, 68, l.p[Vestuario.VOZ] == i ? AMAR : (ab ? 0x4A4456 : 0x2E2938))) { if (ab) { l.p[Vestuario.VOZ] = i; j.son.toca("ay", null, 1, q[i].num); cambia = true; } else { avisa(Vestuario.pide(q[i])); j.son.toca("no", null, 1, 1); } } }
        } else {
            Vestuario.Prenda[] q = Vestuario.TODO[pest]; int base = 0; for (int i = 0; i < pest; i++) base += Vestuario.TODO[i].length; int col = q.length > 9 ? 4 : 3; float g = 12, c = Math.min((cw - g * (col - 1)) / col, (H - 40 - 100 - 92 - g * 2) / 3 - 4); float gx = cx + (cw - col * c - (col - 1) * g) / 2; int f = p.foto("ui/ropa.png");
            for (int i = 0; i < q.length; i++) { float ex = gx + i % col * (c + g), ey = cy + i / col * (c + g); boolean ab = Vestuario.tiene(j.g, q[i]), s = l.p[pest] == i; String id = "r" + pest + "_" + i; boolean ok = p.pulsa(id, ex, ey, c, c); if (p.hundido(id)) u.gira(ex + c / 2, ey + c / 2, 0, .95f); u.caja(ex, ey, c, c, 14, p.encima(ex, ey, c, c) ? 0x5A5070 : 0x443C54, 0x322C40, 1, 1, s ? AMAR : 0x5A5468, s ? 4 : 1.5f); int cel = base + i; float k = 1 / 8f; if (f != 0) u.foto(f, ex + 5, ey + 3, c - 10, c - 10, cel % 8 * k, cel / 8 * k, cel % 8 * k + k, cel / 8 * k + k, 0xFFFFFF, ab ? 1 : .25f); if (!ab) u.icono("candado", ex + c / 2, ey + c * .42f, c * .32f, CREMA, .9f); String n = ab ? q[i].nombre : corto(q[i]); float px = 15; while (u.ancho(Ui.TEXTO, n, px) > c - 12 && px > 9) px -= .5f; u.caja(ex + 3, ey + c - 25, c - 6, 22, 9, TINTA, .78f); u.texto(Ui.TEXTO, n, ex + c / 2, ey + c - 13, px, Ui.CEN, s ? AMAR : CREMA, 1); u.quieto(); if (ok) { if (ab) { l.p[pest] = i; cambia = true; } else { avisa(Vestuario.pide(q[i])); j.son.toca("no", null, 1, 1); } } }
        }
        float by = H - 20 - 74, bw = (cw - 24) / 3; if (p.boton("vaz", "Al azar", "dado", cx, by, bw, 56, CREMA)) { Vestuario.azar(l, j.g, j.az); cambia = true; } if (p.boton("vor", "Original", "giro", cx + bw + 12, by, bw, 56, 0x5A5468)) { l.original(); cambia = true; } if (p.boton("vok", "Listo", "ok", cx + 2 * bw + 24, by, bw, 56, AMAR)) { j.dejaVestuario(); return; }
        if (tAviso > 0) { tAviso -= p.dt; float a = Math.min(1, tAviso * 2), aw = u.ancho(Ui.TITULO, aviso, 24) + 80, ax = nx; u.caja(ax - aw / 2, H - 152, aw, 50, 14, ROJO, a); u.icono("candado", ax - aw / 2 + 28, H - 127, 26, CREMA, a); u.texto(Ui.TITULO, aviso, ax + 16, H - 126, 24, Ui.CEN, CREMA, a); }
        if (cambia) j.viste(); Entrada.Dedo d = j.in.d[0]; if (d.abajo && d.x0 < x && d.y0 > 80 && d.y0 < H - 90) j.giroM = j.giroV += d.dx * .011f; if (!Plataforma.p.touch() || j.tEstado < 5) u.texto(Ui.TEXTO, "Arrastra para girar", nx, H - 96, 15, Ui.CEN, CREMA, .7f, TINTA, 1.6f);
    }
    private static String corto(Vestuario.Prenda q) { int n = Integer.parseInt(q.req.substring(1)); return q.req.charAt(0) == 'c' ? n + " claquetas" : (q.req.charAt(0) == 'e' ? n + (n == 1 ? " estreno" : " estrenos") : n + (n == 1 ? " tomate" : " tomates")); }

    // ------------------------------------------------------------------------------------- directors ----

    /** Head and shoulders of a director. */
    void retrato(Directores.Director d, float x, float y, float t, float a) { int f = p.foto("ui/ropa.png"), cel = 56; for (int i = 0; i < Directores.TODOS.length; i++) if (Directores.TODOS[i] == d) cel += i; float k = 1 / 8f; u.caja(x, y, t, t, t * .16f, Pantallas.cla(d.color, .25f), Pantallas.osc(d.color, .7f), a, a, CREMA, 2); if (f != 0) u.foto(f, x + 2, y + 2, t - 4, t - 4, cel % 8 * k, cel / 8 * k, cel % 8 * k + k, cel / 8 * k + k, 0xFFFFFF, a); }
    void directores() {
        if (p.volver()) { j.va(Juego.ESCENAS); return; } float W = u.w, H = u.h, x = Math.max(W * .40f, W - 800), w = W - x - 26; u.texto(Ui.TITULO, "¿Quién dirige?", 100, 47, 38, Ui.IZQ, CREMA, 1, TINTA, 4); u.texto(Ui.TEXTO, "«" + j.peli.titulo + "»", 102, 82, 18, Ui.IZQ, Pantallas.cla(j.peli.color, .4f), 1, TINTA, 2);
        Directores.Director s = j.mira == null ? Directores.dame(j.g.director(j.peli.id)) : j.mira; float g = 12, cw = (w - g) / 2, ch = 134, y = 22; for (int i = 0; i < Directores.TODOS.length; i++) {
            Directores.Director d = Directores.TODOS[i]; float cx = x + i % 2 * (cw + g), cy = y + i / 2 * (ch + g); boolean ab = Directores.abierto(j.g, d), este = d == s; String id = "d" + d.id; boolean ok = p.pulsa(id, cx, cy, cw, ch); if (p.hundido(id)) u.gira(cx + cw / 2, cy + ch / 2, 0, .98f); u.caja(cx, cy, cw, ch, 14, p.encima(cx, cy, cw, ch) ? 0x3A3346 : 0x2A2434, 0x201B28, .97f, .97f, este ? AMAR : (ab ? d.color : VIOLETA), este ? 4 : 2); retrato(d, cx + 12, cy + 12, 110, ab ? 1 : .35f); if (!ab) u.icono("candado", cx + 67, cy + 62, 44, CREMA, .95f);
            float tx = cx + 136, tw = cw - 148; u.texto(Ui.TITULO, d.nombre, tx, cy + 28, Math.min(25, 25 * tw / u.ancho(Ui.TITULO, d.nombre, 25)), Ui.IZQ, CREMA, ab ? 1 : .6f); u.texto(Ui.TEXTO, d.estilo, tx, cy + 54, 16, Ui.IZQ, Pantallas.cla(d.color, .35f), ab ? 1 : .6f); if (ab) { u.icono("corazon", tx + 8, cy + 82, 16, 0xFF5A6E, 1); float pg = tw < 200 ? 13 : 15; u.parrafo(Ui.TEXTO, d.gusto, tx + 24, cy + 82, pg, tw - (tw < 200 ? 18 : 24), Ui.IZQ, TENUE, 1); } else u.texto(Ui.TEXTO, "Consigue " + d.abre + " claquetas", tx, cy + 86, 15, Ui.IZQ, TENUE, 1); u.quieto(); if (ok) j.miraA(d);
        }
        float by = y + 3 * (ch + g) + 2, bh = H - by - 22; u.caja(x, by, w, bh, 16, 0x2A2434, 0x1A1622, .97f, .97f, s.color, 2); u.texto(Ui.TITULO, s.nombre, x + 24, by + 32, 32, Ui.IZQ, Pantallas.cla(s.color, .3f), 1); u.parrafo(Ui.TEXTO, s.bio, x + 24, by + 66, 18, w - 48 - 250, Ui.IZQ, CREMA, 1); u.icono("estrella", x + 34, by + bh - 34, 24, AMAR, 1); String b = s.gusto + ": +50 %"; u.texto(Ui.TEXTO, b, x + 54, by + bh - 33, Math.min(17, 17 * (w - 330) / u.ancho(Ui.TEXTO, b, 17)), Ui.IZQ, AMAR, 1);
        boolean ab = Directores.abierto(j.g, s), ya = s.id.equals(j.g.director(j.peli.id)); if (p.boton("con", ya ? "Ya dirige" : (ab ? "Contratar" : "Aún no"), ya ? "ok" : (ab ? "megafono" : "candado"), x + w - 246, by + bh / 2 - 34, 222, 68, ya ? VERDE : (ab ? AMAR : 0x5A5468))) { if (ab) { j.g.director(j.peli.id, s.id); j.g.guarda(); j.va(Juego.ESCENAS); } else j.son.toca("no", null, 1, 1); }
    }

    // -------------------------------------------------------------------------------------- première ----

    private final HashMap<String, Object> carteles = new HashMap<>();
    /** Poster of a film that has been released, or 0 while it is being read. */
    int cartel(final String peli) {
        Object o; synchronized (carteles) { o = carteles.get(peli); } if (o instanceof Integer) return (Integer) o; if (o instanceof Plataforma.Imagen) { int t = u.picture((Plataforma.Imagen) o); synchronized (carteles) { carteles.put(peli, t); } return t; } if (o != null) return 0; synchronized (carteles) { carteles.put(peli, "leyendo"); }
        Thread h = new Thread(new Runnable() { @Override public void run() { Object r = 0; try { Toma.espera(); r = wallop.Png.lee(Toma.bytes(Estreno.cartel(peli))); } catch (java.io.IOException | RuntimeException e) { } synchronized (carteles) { if ("leyendo".equals(carteles.get(peli))) carteles.put(peli, r); } } }, "cartel"); h.setDaemon(true); h.start(); return 0;
    }
    void olvida(String peli) { Object o; synchronized (carteles) { o = carteles.remove(peli); } if (o instanceof Integer && (Integer) o != 0) wallop.gfx.GL.gl.deleteTexture((Integer) o); }
    void olvida() { synchronized (carteles) { carteles.clear(); } }

    private void marco(float x, float y, float w, float h) { u.sombra(x, y + 8, w, h, 8, 26, .7f); u.caja(x - 7, y - 7, w + 14, h + 14, 9, 0x17141C, 1); u.caja(x - 7, y - 7, w + 14, h + 14, 9, 0, 0, 0, 0, AMAR, 2.5f); }
    void estreno() {
        final Estreno e = j.estreno; if (p.volver()) { j.dejaEstreno(); return; } float W = u.w, H = u.h, ph = H - 70, pw = ph / 1.5f, x0 = Math.max(108, W * .27f - pw / 2 + 30), y0 = 35; int t = j.afiche.textura(); marco(x0, y0, pw, ph); if (t != 0) u.foto(t, x0, y0, pw, ph, 0, 1, 1, 0, 0xFFFFFF, 1); float x = x0 + pw + 54, w = Math.min(640, W - x - 30), y = 58;
        u.texto(Ui.TITULO, "El estreno", x, y, 46, Ui.IZQ, CREMA, 1, TINTA, 4); y += 36; u.texto(Ui.TEXTO, "Las cuatro escenas ya están montadas. Falta venderla.", x, y, Math.min(18, w * .037f), Ui.IZQ, TENUE, 1); y += 34; float h = 118;
        u.caja(x, y, w, h + 26, 16, 0x2A2434, 0x1A1622, .95f, .95f, VIOLETA, 2); u.texto(Ui.TEXTO, "TÍTULO", x + 20, y + 22, 14, Ui.IZQ, GRIS, 1); u.texto(Ui.TITULO, e.titulo, x + 20, y + 52, Math.min(30, 30 * (w - 40) / u.ancho(Ui.TITULO, e.titulo, 30)), Ui.IZQ, AMAR, 1); float bw = (w - 52) / 2; if (p.boton("eo", "Otro título", "dado", x + 20, y + 78, bw, 50, CREMA)) j.otroTitulo(); if (p.boton("ee", "Escribirlo yo", "lapiz", x + 32 + bw, y + 78, bw, 50, CREMA)) { escribe("¿Cómo se titula la película?", e.titulo, 34, new Fin() { @Override public void listo(String s) { e.titulo = s; j.pintaCartel(); } }); return; } y += h + 40;
        u.caja(x, y, w, h, 16, 0x2A2434, 0x1A1622, .95f, .95f, VIOLETA, 2); u.texto(Ui.TEXTO, "CARTEL", x + 20, y + 22, 14, Ui.IZQ, GRIS, 1); u.texto(Ui.TEXTO, "Foto " + (V.modulo(e.foto, Math.max(1, j.afiche.momentos.size())) + 1) + " de " + j.afiche.momentos.size() + " · Estilo " + Afiche.ESTILOS[V.modulo(e.estilo, 5)].toLowerCase(java.util.Locale.ROOT), x + w - 20, y + 22, 15, Ui.DER, TENUE, 1); if (p.boton("ef", "Otra foto", "camara", x + 20, y + 48, bw, 50, CREMA)) { e.foto++; j.pintaCartel(); } if (p.boton("es", "Otro estilo", "paleta", x + 32 + bw, y + 48, bw, 50, CREMA)) { e.estilo++; j.pintaCartel(); } y += h + 14;
        Directores.Director d = Directores.dame(e.director); float dh = Math.max(84, H - 35 - 92 - y - 14); u.caja(x, y, w, dh, 16, CREMA, 0xE8E0CC, 1, 1, TINTA, 3); float rt = Math.min(dh - 20, 112); retrato(d, x + 10, y + (dh - rt) / 2, rt, 1); String s = d.rodaje.replace("%n", e.actor); u.texto(Ui.TEXTO, d.nombre, x + rt + 26, y + 24, 15, Ui.IZQ, Pantallas.osc(d.color, d.id.equals("greta") ? .4f : .7f), 1); u.parrafo(Ui.TITULO, s, x + rt + 26, y + 52, 21, w - rt - 46, Ui.IZQ, TINTA, 1);
        y = H - 35 - 82; if (p.boton("est", "¡Estrenar!", "estrella", x, y, w, 80, AMAR)) j.estrena();
    }

    // --------------------------------------------------------------------------------------- the film ----

    private float tMando;
    void cine() {
        Proyector c = j.cine; if (j.tEstado < .15f) { mxa = j.in.mx; mya = j.in.my; tMando = 0; } c.encima(u, cartel(c.e.peli)); Entrada.Dedo d = j.in.d[0]; tMando -= p.dt; boolean mueve = !Plataforma.p.touch() && (j.in.mx != mxa || j.in.my != mya); mxa = j.in.mx; mya = j.in.my; if (d.nuevo || mueve || c.pausa) { if (tMando <= 0 && d.nuevo) d.nuevo = false; tMando = 2.6f; } if (j.tEstado < 3.5f && tMando <= 0) u.texto(Ui.TEXTO, Plataforma.p.touch() ? "Toca para ver los mandos" : "Mueve el ratón para ver los mandos", u.w / 2, u.h - 24, 15, Ui.CEN, CREMA, .6f * V.clamp(3.5f - j.tEstado, 0, 1)); if (tMando <= 0) return;
        float a = Math.min(1, tMando * 2.5f), y = u.h - 74, x = 24; u.caja(0, y - 16, u.w, 90, 0, 0x0A080C, .72f * a); if (p.boton("cs", "", "no", x, y, 60, 52, CREMA)) { j.finCine(); return; } x += 72; if (p.boton("cp", "", c.pausa ? "play" : "pausa", x, y, 60, 52, AMAR)) c.pausa = !c.pausa; x += 72; if (p.boton("cn", "", "der", x, y, 60, 52, CREMA)) c.salta(); x += 84; float w = u.w - x - 40; u.caja(x, y + 22, w, 8, 4, 0x5A5468, a); u.caja(x, y + 22, w * V.clamp(c.visto / c.total, 0, 1), 8, 4, AMAR, a);
    }
    private float mxa, mya;

    // ------------------------------------------------------------------------------------ the reviews ----

    void tomate(float x, float y, float t, int nota, float a) { if (nota >= 60) { u.icono("tomate", x, y, t, 0xE8321E, a, TINTA, 2.5f); u.disco(x - t * .16f, y + t * .02f, t * .08f, 0xFFB0A0, a * .8f); u.icono("hoja", x, y - t * .03f, t * .84f, 0x3AB050, a, TINTA, 1.6f); } else { u.icono("plaf", x, y, t, 0x7AB03A, a, TINTA, 2.5f); u.disco(x - t * .10f, y - t * .02f, t * .07f, 0xD8F0A0, a * .8f); u.disco(x + t * .12f, y + t * .09f, t * .045f, 0x4A7020, a); } }
    static int colorNota(int n) { return n >= 61 ? 0x4AB840 : (n >= 40 ? 0xF0B820 : 0xE04030); }
    private int pag; private String guardado = ""; private float tGuardado;
    void ficha() {
        final Estreno e = j.estreno; if (e == null || p.volver()) { j.va(Juego.ESCENAS); return; } float W = u.w, H = u.h, te = j.tEstado, ph = H - 118, pw = ph / 1.5f, x0 = Math.max(100, 100), y0 = 26; if (W < 1240) { pw = Math.min(pw, W * .30f); ph = pw * 1.5f; } marco(x0, y0, pw, ph); int t = cartel(e.peli); if (t != 0) u.foto(t, x0, y0, pw, ph, 0, 0, 1, 1, 0xFFFFFF, 1);
        float bw = (pw + 14 - 10) / 2, by = y0 + ph + 20; if (p.boton("fv", "Verla", "play", x0 - 7, by, bw, 54, AMAR)) { j.ver(j.peli); return; } if (p.boton("fg", "Cartel", "bajar", x0 - 7 + bw + 10, by, bw, 54, CREMA)) guardaCartel(e);
        float x = x0 + pw + 40, w = W - x - 28, y = 46; Directores.Director d = Directores.dame(e.director); u.texto(Ui.TITULO, e.titulo, x, y, Math.min(42, 42 * w / u.ancho(Ui.TITULO, e.titulo, 42)), Ui.IZQ, CREMA, 1); y += 34; u.texto(Ui.TEXTO, "De " + d.nombre + " · Con " + e.actor + " · Taquilla: " + Hud.miles(e.taquilla) + " €", x, y, Math.min(18, w * .027f), Ui.IZQ, TENUE, 1); y += 24;
        // the three marks
        float g = 12, cw = (w - 2 * g) / 3, ch = 112, k = V.clamp((te - .3f) / 1.1f, 0, 1); k = 1 - (1 - k) * (1 - k) * (1 - k); for (int i = 0; i < 3; i++) u.caja(x + i * (cw + g), y, cw, ch, 14, 0x2A2434, 0x1A1622, .96f, .96f, i == 0 ? 0xE8321E : (i == 1 ? colorNota(e.critica) : AMAR), 2); float iy = y + 44;
        float z = Ui.muelle((te - .2f) / .6f); u.gira(x + 44, iy, 0, z); tomate(x + 44, iy, 56, k < 1 ? 100 : e.tomate, 1); u.quieto(); u.texto(Ui.TITULO, Math.round(e.tomate * k) + "%", x + 80, iy + 2, Math.min(44, 44 * (cw - 92) / u.ancho(Ui.TITULO, "100%", 44)), Ui.IZQ, CREMA, 1); u.texto(Ui.TITULO, Estreno.TOMATES, x + 16, y + ch - 18, Math.min(17, cw * .085f), Ui.IZQ, 0xFF8A70, 1); if (cw > 200) u.texto(Ui.TEXTO, e.votos + " votos", x + cw - 14, y + ch - 18, 13, Ui.DER, GRIS, 1);
        float x2 = x + cw + g; u.caja(x2 + 16, iy - 28, 58, 56, 10, colorNota(e.critica), 1); u.texto(Ui.TITULO, "" + Math.round(e.critica * k), x2 + 45, iy + 2, 36, Ui.CEN, 0xFFFFFF, 1); String jui = e.critica >= 81 ? "Obra maestra" : (e.critica >= 61 ? "Muy buena" : (e.critica >= 40 ? "Regular" : "Un trastazo")); u.texto(Ui.TITULO, jui, x2 + 88, iy + 2, Math.min(24, 24 * (cw - 100) / u.ancho(Ui.TITULO, jui, 24)), Ui.IZQ, CREMA, 1); u.texto(Ui.TITULO, Estreno.META, x2 + 16, y + ch - 18, Math.min(17, cw * .085f), Ui.IZQ, 0x9AE090, 1);
        float x3 = x2 + cw + g; u.icono("palomitas", x3 + 44, iy, 54, e.publico >= 60 ? 0xF04A3A : 0x8A8494, 1); u.texto(Ui.TITULO, Math.round(e.publico * k) + "%", x3 + 84, iy + 2, 44, Ui.IZQ, CREMA, 1); u.texto(Ui.TITULO, Estreno.PUBLICO, x3 + 16, y + ch - 18, Math.min(17, cw * .085f), Ui.IZQ, AMAR, 1); y += ch + 12;
        u.caja(x, y, w, 62, 12, CREMA, 0xE8E0CC, 1, 1, 0, 0); retrato(d, x + 6, y + 6, 50, 1); String q = "«" + e.dice + "»"; u.texto(Ui.TITULO, q, x + 70, y + 32, Math.min(22, 22 * (w - 90) / u.ancho(Ui.TITULO, q, 22)), Ui.IZQ, TINTA, 1); y += 72;
        u.texto(Ui.TEXTO, "Consenso:", x + 2, y + 12, 16, Ui.IZQ, AMAR, 1); float cy2 = u.parrafo(Ui.TEXTO, e.consenso, x + 92, y + 12, 16, w - 96, Ui.IZQ, CREMA, 1); y += e.premios.isEmpty() ? 48 : 46;
        if (!e.premios.isEmpty()) { float px = x; for (String s : e.premios) { float aw = u.ancho(Ui.TITULO, s, 17) + 50; u.caja(px, y, aw, 32, 10, 0x4A3A10, 1); u.icono("trofeo", px + 20, y + 16, 20, AMAR, 1); u.texto(Ui.TITULO, s, px + 38, y + 17, 17, Ui.IZQ, AMAR, 1); px += aw + 10; } y += 42; }
        // the reviews, two columns
        int n = e.resenas.size(), fil = Math.max(1, (int) ((H - 18 - y) / 112)), por = fil * 2, pags = (n + por - 1) / por; if (pag >= pags) pag = 0; float rw = (w - g) / 2, rh = Math.min(140, (H - 20 - y - (fil - 1) * 10 - (pags > 1 ? 40 : 0)) / fil); for (int i = pag * por; i < Math.min(n, (pag + 1) * por); i++) { int c = (i - pag * por); Estreno.Resena r = e.resenas.get(i); float en = Ui.muelle((te - .9f - c * .12f) / .5f), rx = x + c % 2 * (rw + g), ry = y + c / 2 * (rh + 10) + (1 - en) * 120; if (en <= 0) continue; float a = Math.min(1, en); u.caja(rx, ry, rw, rh, 12, 0x2A2434, 0x201B28, .96f * a, .96f * a, VIOLETA, 1.5f); tomate(rx + 28, ry + 28, 34, r.nota, a); u.texto(Ui.TITULO, r.medio, rx + 52, ry + 20, Math.min(18, 18 * (rw - 120) / u.ancho(Ui.TITULO, r.medio, 18)), Ui.IZQ, CREMA, a); u.texto(Ui.TEXTO, r.firma, rx + 52, ry + 39, 13, Ui.IZQ, GRIS, a); u.texto(Ui.TITULO, r.nota == 100 ? "10/10" : r.nota / 10 + "," + r.nota % 10, rx + rw - 14, ry + 28, 21, Ui.DER, colorNota(r.nota), a); float tp = 15; int lin; do { lin = (int) Math.ceil(u.ancho(Ui.TEXTO, r.texto, tp) / (rw - 34)); tp -= .5f; } while (tp > 11 && lin * tp * 1.28f > rh - 62); u.parrafo(Ui.TEXTO, r.texto, rx + 14, ry + 64, tp + .5f, rw - 28, Ui.IZQ, TENUE, a); }
        if (pags > 1 && p.boton("fp", "Más reseñas (" + (pag + 1) + "/" + pags + ")", "der", x + w - 260, H - 54, 260, 40, 0x5A5468)) { pag = (pag + 1) % pags; }
        if (tGuardado > 0) { tGuardado -= p.dt; float a = Math.min(1, tGuardado * 2), aw = Math.min(W - 60, u.ancho(Ui.TEXTO, guardado, 18) + 60); u.caja(W / 2 - aw / 2, H - 70, aw, 48, 14, TINTA, .94f * a); u.texto(Ui.TEXTO, guardado, W / 2, H - 46, Math.min(18, 18 * (aw - 40) / u.ancho(Ui.TEXTO, guardado, 18)), Ui.CEN, CREMA, a); }
        String l = listo; if (l != null) { listo = null; guardado = l; tGuardado = 5; }
    }
    private volatile String listo;
    private void guardaCartel(final Estreno e) { guardado = "Guardando el cartel…"; tGuardado = 5; Thread h = new Thread(new Runnable() { @Override public void run() { String s = null; try { Toma.espera(); s = Plataforma.p.guardaImagen("Trastazo 2 - " + e.titulo.replaceAll("[^\\p{L}\\p{N} .,-]", "").trim(), Toma.bytes(Estreno.cartel(e.peli))); } catch (java.io.IOException | RuntimeException x) { } listo = s == null ? "No se ha podido guardar el cartel." : "Cartel guardado en " + s; } }, "guarda"); h.start(); }
}
