package juego;

import wallop.Entrada;
import wallop.Plataforma;
import wallop.gfx.Ui;
import wallop.math.V;

/** What is on top of the picture while filming: controls, score, objectives and signs. */
final class Hud {
    static final int TINTA = 0x17141C, AMAR = 0xF6B21C, ROJO = 0xD8321E, CREMA = 0xF8F2E4, GRIS = 0x8C8698, VERDE = 0x3CC46A, AZUL = 0x3AA0E8;
    private final Juego j; private static final int STICK = 1, CAM = 2, BOT = 3;
    Hud(Juego j) { this.j = j; }

    /** A round button of the touch controls. */
    private static final class Boton { String ic; float x, y, r; int c; boolean abajo, nuevo, ve = true; int dedo = -1; float pop; Boton(String i, int c) { ic = i; this.c = c; } }
    private final Boton tras = new Boton("trastazo", AMAR), salto = new Boton("salto", CREMA), golpe = new Boton("puno", CREMA), coge = new Boton("mano", CREMA), usa = new Boton("coche", VERDE), lento = new Boton("lento", CREMA), pausa = new Boton("pausa", CREMA), corten = new Boton("claqueta", CREMA), cat = new Boton("caja", AMAR), gas = new Boton("gas", VERDE), freno = new Boton("freno", ROJO);
    private final Boton[] todos = {tras, salto, golpe, coge, usa, lento, pausa, corten, cat, gas, freno};
    private float sx, sy, px, py; private int stick = -1; private float tAyuda, total; private int cobro;

    private void coloca() {
        float w = j.ui.w, h = j.ui.h; Actor y = j.pl.yo; boolean co = y.estado == Actor.COCHE, ca = y.estado == Actor.CANON, mu = y.estado == Actor.MUNECO, toca = Plataforma.p.touch();
        pon(tras, w - 118, h - 116, 66, toca); pon(salto, w - 262, h - 84, 47, toca && !ca && !co); pon(golpe, w - 238, h - 200, 43, toca && !co && !ca && !mu); pon(coge, w - 120, h - 246, 43, toca && !co && !ca && !mu); pon(usa, w - 232, h - 312, 43, toca && (j.usa != null || co || ca || j.frasco())); pon(lento, w - 52, h - 336, 33, toca);
        if (co || ca) { usa.x = w - 236; usa.y = h - 214; } pon(gas, w - 262, h - 84, 50, false); pon(freno, 0, 0, 10, false);
        if (co) { pon(gas, w - 120, h - 262, 52, toca); pon(freno, w - 262, h - 92, 48, toca); }
        pon(pausa, w - 44, 44, 28, true); pon(corten, w - 112, 44, 28, j.esc != null && j.hecha[0]); pon(cat, w - 112, 44, 28, j.esc == null);
        tras.ic = ca ? "canon" : (co ? "salir" : "trastazo"); usa.ic = co || ca ? "salir" : j.frasco() ? "frasco" : (j.usa != null && j.usa.canon != null ? "canon" : "coche"); golpe.ic = y.mano != null ? "flecha" : j.pl.inf != null && j.pl.inf.yoZombi ? "zombi" : "puno"; if (co) tras.ic = "trastazo";
    }
    private static void pon(Boton b, float x, float y, float r, boolean ve) { b.x = x; b.y = y; b.r = r; b.ve = ve; }

    /** Turns fingers, mouse and keys into orders. */
    void manda(float dt) {
        Entrada in = j.in; coloca(); j.mx = j.my = 0; j.aSalto = j.aTras = j.aGolpe = j.aCoge = j.aUsa = false; for (Boton b : todos) { b.nuevo = false; if (b.pop > 0) b.pop -= dt * 5; }
        boolean pc = !Plataforma.p.touch(); if (j.catalogo) { suelta(); if (in.pulsa[Entrada.K_CAT]) j.catalogo = false; teclas(in); return; }
        for (int i = 0; i < Entrada.MAX; i++) {
            Entrada.Dedo d = in.d[i]; if (d.nuevo && !(pc && j.quiereRaton() && in.raton)) {
                Boton hit = null; float bd = 1.25f; for (Boton b : todos) if (b.ve && b.dedo < 0) { float q = (float) Math.hypot(d.x - b.x, d.y - b.y) / b.r; if (q < bd) { bd = q; hit = b; } }
                if (hit != null) { hit.dedo = i; hit.nuevo = hit.abajo = true; hit.pop = 1; d.uso = BOT; } else if (d.x < j.ui.w * .42f && stick < 0) { stick = i; d.uso = STICK; sx = V.clamp(d.x, 95, 400); sy = Math.min(d.y, j.ui.h - 95); px = py = 0; } else d.uso = CAM;
            }
            if (d.abajo && (d.uso == CAM || d.uso == BOT)) j.mira(d.dx, d.dy);
        }
        for (Boton b : todos) if (b.dedo >= 0 && !in.d[b.dedo].abajo) { b.dedo = -1; b.abajo = false; }
        if (stick >= 0) { Entrada.Dedo d = in.d[stick]; if (!d.abajo) { stick = -1; px = py = 0; } else { float x = d.x - sx, y = d.y - sy, l = (float) Math.hypot(x, y), m = 72; if (l > m) { if (l > m * 1.5f) { sx += x * (1 - m * 1.5f / l); sy += y * (1 - m * 1.5f / l); } x *= m / l; y *= m / l; } px = x / m; py = y / m; float q = (float) Math.hypot(px, py), k = q < .14f ? 0 : Math.min(1, (q - .14f) / .72f) / q; j.mx = px * k; j.my = -py * k; } }
        j.aSalto = salto.nuevo; j.mSalto = salto.abajo; j.aTras = tras.nuevo; j.aGolpe = golpe.nuevo; j.aCoge = coge.nuevo; j.aUsa = usa.nuevo; if (lento.nuevo) camaraLenta();
        if (gas.ve) { if (gas.abajo) j.my = 1; else if (freno.abajo) j.my = -1; }
        if (pausa.nuevo) { j.son.toca("clic", null, 1, 1); j.va(Juego.PAUSA); return; } if (corten.nuevo) j.corten(); if (cat.nuevo) j.catalogo = true;
        teclas(in);
    }
    private void camaraLenta() { if (j.lento) j.lento = false; else if (j.conc > .15f) { j.lento = true; j.son.toca("aire", null, .7f, .5f); } }
    private void teclas(Entrada in) {
        boolean[] k = in.tecla, p = in.pulsa; float x = (k[Entrada.K_DER] ? 1 : 0) - (k[Entrada.K_IZQ] ? 1 : 0), y = (k[Entrada.K_ARR] ? 1 : 0) - (k[Entrada.K_ABA] ? 1 : 0); if (x != 0 || y != 0) { float l = j.pl.yo.estado == Actor.COCHE ? 1 : (float) Math.hypot(x, y); j.mx = x / l; j.my = y / l; }
        j.aSalto |= p[Entrada.K_SALTO]; j.mSalto |= k[Entrada.K_SALTO]; if (Plataforma.p.touch() && !salto.abajo && !k[Entrada.K_SALTO]) j.mSalto = false; if (!Plataforma.p.touch()) j.mSalto = k[Entrada.K_SALTO]; j.aTras |= p[Entrada.K_TRAS]; j.aGolpe |= p[Entrada.K_GOLPE]; j.aCoge |= p[Entrada.K_COGE]; j.aUsa |= p[Entrada.K_USA];
        if (p[Entrada.K_LENTO]) camaraLenta(); if (p[Entrada.K_REP]) j.corten(); if (p[Entrada.K_CAT] && j.esc == null && !j.catalogo) { j.catalogo = true; p[Entrada.K_CAT] = false; } if (in.raton) j.mira(in.rx * .55f, in.ry * .55f);
    }
    private void suelta() { stick = -1; px = py = 0; for (Boton b : todos) { b.dedo = -1; b.abajo = false; } j.mSalto = false; }

    // ------------------------------------------------------------------------------------ drawing ----

    void dibuja(float dt, boolean mandos) {
        Ui u = j.ui; Plato pl = j.pl; Espectaculo e = pl.esp; float w = u.w, h = u.h; Actor y = pl.yo;
        // slow motion bars
        if (j.escala < .9f) { float k = V.clamp((1 - j.escala) * 1.3f, 0, 1); u.caja(0, 0, w, 40 * k, 0, 0, .85f); u.caja(0, h - 40 * k, w, 40 * k, 0, 0, .85f); }
        zonas(u); letreros(u, e);
        // score
        total += (e.total - total) * Math.min(1, dt * 7); if (Math.abs(total - e.total) < 3) total = e.total; float cx = w * .5f; u.texto(Ui.TITULO, miles(Math.round(total)), cx, 34, 44, Ui.CEN, CREMA, 1, TINTA, 4);
        if (e.serie > 0) { float p = V.clamp(e.calma / 3.2f, 0, 1), z = 1 + .12f * Math.max(0, p - .85f) * 6; u.gira(cx, 82, 0, z); u.texto(Ui.TITULO, miles(e.serie) + (e.mult > 1 ? "  x" + e.mult : ""), cx, 80, 32, Ui.CEN, e.mult >= 5 ? 0xFF6A3A : AMAR, 1, TINTA, 3.4f); u.quieto(); u.caja(cx - 80, 102, 160, 7, 3.5f, TINTA, .6f); u.caja(cx - 80, 102, 160 * p, 7, 3.5f, AMAR, 1); }
        else if (e.tCobro > 0) { float p = 1 - e.tCobro / 1.6f; u.texto(Ui.TITULO, "+" + miles(e.cobrado), cx, 84 - p * 30, 30, Ui.CEN, VERDE, 1 - p, TINTA, 3.4f); }
        if (j.esc != null) metas(u, e); else u.texto(Ui.TITULO, pl.abierto ? "El valle" : "Plató libre", 26, 32, 24, Ui.IZQ, CREMA, .9f, TINTA, 2.6f); if (pl.inf != null && j.esc == null) peste(u, pl.inf); else if (pl.inf != null) contagio(u, pl.inf, 22, 200);
        if (mandos) { if (Plataforma.p.touch()) tactil(u); else ordenador(u, dt); for (Boton b : new Boton[]{pausa, corten, cat}) if (b.ve) boton(u, b); }
        if (y.estado == Actor.COCHE && y.coche != null) { int v = Math.round(Math.abs(y.coche.coche.forwardSpeed()) * 3.6f); float X = cx, Y = h - 70; u.aro(X, Y, 46, 6, Math.min(1, v / 110f), v > 70 ? ROJO : AMAR, 1, TINTA, .55f); u.texto(Ui.TITULO, "" + v, X, Y - 4, 34, Ui.CEN, CREMA, 1, TINTA, 3); u.texto(Ui.TEXTO, "km/h", X, Y + 22, 14, Ui.CEN, CREMA, .9f, 0, 1.5f); }
        else if (y.estado == Actor.MUNECO && y.aire > .6f) { u.texto(Ui.TITULO, String.format(java.util.Locale.ROOT, "%.1f s", y.aire).replace('.', ','), cx, h - 60, 32, Ui.CEN, CREMA, 1, TINTA, 3.2f); }
        else if (y.estado == Actor.CANON) { u.texto(Ui.TITULO, "Apunta y dispara", cx, h - 56, 26, Ui.CEN, CREMA, 1, TINTA, 3); }
    }
    static String miles(int n) { String s = "" + Math.abs(n), o = ""; while (s.length() > 3) { o = "." + s.substring(s.length() - 3) + o; s = s.substring(0, s.length() - 3); } return (n < 0 ? "-" : "") + s + o; }
    static String tiempo(float s) { int n = Math.max(0, (int) Math.ceil(s)); return n / 60 + ":" + (n % 60 < 10 ? "0" : "") + n % 60; }

    /** The little map with the people on it, the count of the plague and its signs. */
    private void peste(Ui u, Infeccion f) {
        float x = 22, y = 54, l = 172; boolean act = f.activa() || f.oleadas; if (f.p.abierto) { mapa(u, f, x, y, l); x += l + 12; } else if (!act) return; if (act) {
            if (f.oleadas) { String s = f.oleada > 0 ? "Oleada " + f.oleada : "Prepárate"; float w = u.ancho(Ui.TITULO, s, 21) + 26; u.caja(x, y, w, 34, 10, TINTA, .72f); u.texto(Ui.TITULO, s, x + 13, y + 18, 21, Ui.IZQ, AMAR, 1); y += 40; if (f.record > 1) { u.texto(Ui.TEXTO, "Récord: " + f.record, x + 6, y + 8, 14, Ui.IZQ, CREMA, .9f, TINTA, 1.8f); y += 24; } }
            chapa(u, "zombi", f.malos + f.incuban, x, y, 0x7ACB5A); chapa(u, "persona", f.sanos, x, y + 40, CREMA); if (f.p.gore) { chapa(u, "hueso", f.rematados, x, y + 80, 0xE85A4A); y += 40; } y += 86;
        } contagio(u, f, 22, f.p.abierto ? 54 + l + 34 : y + 6);
        Infeccion.Vecino v = act ? f.cercano(f.p.yo.pos) : null; if (v != null && !f.yoZombi) { float d = (float) Math.hypot(v.x - f.p.yo.pos.x, v.z - f.p.yo.pos.z); if (d > 26) rumbo(u, new V(v.x, f.suelo(v.x, v.z) + 1.9f, v.z), d); }
        if (f.tCartel > 0) { float a = Math.min(1, f.tCartel * 2), w = Math.max(u.ancho(Ui.TITULO, f.cartel, 40), u.ancho(Ui.TEXTO, f.debajo, 19)) + 70, cx = u.w * .5f; u.alfa = a; u.caja(cx - w / 2, 126, w, 92, 16, TINTA, .78f); u.texto(Ui.TITULO, f.cartel, cx, 158, 40, Ui.CEN, f.cartel.startsWith("¡V") || f.cartel.startsWith("Ha") ? VERDE : AMAR, 1); u.texto(Ui.TEXTO, f.debajo, cx, 195, 19, Ui.CEN, CREMA, 1); u.alfa = 1; }
    }
    private void chapa(Ui u, String ic, int n, float x, float y, int c) { u.caja(x, y, 84, 34, 10, TINTA, .66f); u.icono(ic, x + 21, y + 17, 26, c, 1); u.texto(Ui.TITULO, "" + n, x + 56, y + 18, 23, Ui.CEN, CREMA, 1); }
    private void contagio(Ui u, Infeccion f, float x, float y) { if (f.contagio < 1) return; float k = V.clamp(f.contagio / 100, 0, 1), z = f.yoZombi || k > .7f ? 1 + .03f * (float) Math.sin(j.t * 9) : 1; u.gira(x + 86, y + 17, 0, z); u.caja(x, y, 172, 34, 10, TINTA, .76f); u.caja(x + 38, y + 10, 124, 14, 7, 0x3A3446, 1); if (k > .06f) u.caja(x + 38, y + 10, 124 * k, 14, 7, k > .7f ? 0xD8E83A : 0x6AC83A, 1); u.icono(f.yoZombi ? "zombi" : "frasco", x + 20, y + 17, 25, 0x8ADB5A, 1); u.quieto(); u.texto(Ui.TEXTO, f.yoZombi ? "¡Eres un zombi! Se pasa solo" : "Contagio", x + 4, y + 46, 14, Ui.IZQ, CREMA, .95f, TINTA, 1.8f); }
    private void rumbo(Ui u, V p, float d) { V o = new V(); j.r.cam.project(p, o); float x = o.x * u.w, y = o.y * u.h; if (o.z < 0) { V q = new V(p).sub(j.r.cam.pos); x = q.dot(j.r.cam.right) > 0 ? u.w - 60 : 60; y = u.h * .5f; } x = V.clamp(x, 60, u.w - 60); y = V.clamp(y, 250, u.h - 250); u.disco(x, y, 21, TINTA, .7f); u.icono("zombi", x, y, 27, 0x7ACB5A, 1); u.texto(Ui.TEXTO, Math.round(d) + " m", x, y + 33, 14, Ui.CEN, CREMA, .9f, TINTA, 2f); }
    private void trozo(Ui u, float cx, float cz, float hx, float hz, float X, float Y, float l, float k, int c) { float x0 = Math.max(X, X + l / 2 + (cx - hx) * k), x1 = Math.min(X + l, X + l / 2 + (cx + hx) * k), y0 = Math.max(Y, Y + l / 2 + (cz - hz) * k), y1 = Math.min(Y + l, Y + l / 2 + (cz + hz) * k); if (x1 > x0 && y1 > y0) u.caja(x0, y0, x1 - x0, y1 - y0, 0, c, 1); }
    private void mapa(Ui u, Infeccion f, float X, float Y, float l) {
        V c = f.p.yo.pos; float k = l / 150f, h = l / 2; u.caja(X - 4, Y - 4, l + 8, l + 8, 14, TINTA, .85f); u.caja(X, Y, l, l, 0, j.deNoche ? 0x2C4A34 : 0x6E9A52, 1); trozo(u, -c.x, -40 - c.z, 146, 6, X, Y, l, k, j.deNoche ? 0x2A4A7A : 0x4A90C8);
        for (int e = 1; e >= 0; e--) for (float[] v : Valle.VIAS) if ((v[4] > 0) == (e == 1)) trozo(u, v[0] - c.x, v[1] - c.z, v[2], v[3], X, Y, l, k, e == 1 ? 0xB09468 : 0x8A8A92); for (float[] v : Valle.PLANO) trozo(u, v[0] - c.x, v[1] - c.z, v[2], v[3], X, Y, l, k, 0x4A4048);
        boolean act = f.activa(); for (int e = 0; e < 2; e++) for (Infeccion.Vecino v : f.todos) { boolean z = v.estado != Infeccion.SANO; if (z != (e == 1)) continue; float x = X + h + (v.x - c.x) * k, y = Y + h + (v.z - c.z) * k; if (x < X + 3 || y < Y + 3 || x > X + l - 3 || y > Y + l - 3) { if (!z) continue; float q = (h - 4) / Math.max(Math.abs(x - X - h), Math.abs(y - Y - h)); x = X + h + (x - X - h) * q; y = Y + h + (y - Y - h) * q; } u.disco(x, y, z ? 3.6f : 2.6f, TINTA, .8f); u.disco(x, y, z ? 2.8f : 1.9f, z ? 0xB8FF3A : CREMA, 1); }
        float a = f.p.yo.estado == Actor.COCHE && f.p.yo.coche != null ? f.p.yo.coche.b.rot(new wallop.math.Q()).yaw() : f.p.yo.yaw; u.gira(X + h, Y + h, -a, 1); u.icono("flecha", X + h, Y + h, 17, AMAR, 1, TINTA, 2.4f); u.quieto();
        String n = "Campo"; float bd = 32 * 32; for (Object[] s : Valle.SITIOS) { float dx = (Float) s[1] - c.x, dz = (Float) s[2] - c.z, d = dx * dx + dz * dz; if (d < bd) { bd = d; n = (String) s[0]; } } u.texto(Ui.TEXTO, n, X + h, Y + l + 16, 15, Ui.CEN, CREMA, .95f, TINTA, 2);
    }
    private void metas(Ui u, Espectaculo e) {
        float x = 22, y = 22; boolean poco = j.reloj < 15; float ew = 340;
        u.caja(x, y, 104, 40, 12, TINTA, .72f); u.icono("camara", x + 23, y + 20, 24, poco ? ROJO : AMAR, 1); u.texto(Ui.TITULO, tiempo(j.reloj), x + 68, y + 21, 26, Ui.CEN, poco && (j.t * 4 % 2 < 1) ? 0xFF6A5A : CREMA, 1); y += 50;
        for (int i = 0; i < 3; i++) {
            Peliculas.Meta m = j.esc.metas[i]; boolean ok = j.hecha[i]; float p = Math.max(0, j.tHecha[i] - 2.3f) / .7f; String s = m.txt; float v = e.vale(m.clave); if (!ok && m.n > 1 && m.n < 100 && !m.clave.equals("altura") && !m.clave.equals("aire") && !m.clave.equals("saltoCoche")) s += "  " + (int) Math.min(v, m.n) + "/" + (int) m.n;
            float tw = u.ancho(Ui.TEXTO, s, i == 0 ? 18 : 16) + 58; u.gira(x, y + 17, 0, 1 + .12f * p); u.caja(x, y, tw, 34, 10, ok ? 0x1F6A3C : TINTA, ok ? .85f : .62f); u.icono(ok ? "ok" : "claqueta", x + 21, y + 17, i == 0 ? 25 : 21, ok ? CREMA : (i == 0 ? AMAR : 0xC8C0D0), 1); u.texto(Ui.TEXTO, s, x + 42, y + 18, i == 0 ? 18 : 16, Ui.IZQ, CREMA, 1); u.quieto(); y += 39;
        }
        for (int i = 0; i < 3; i++) if (j.tHecha[i] > .2f) { float p = 3 - j.tHecha[i], z = Ui.muelle(p / .7f), a = Math.min(1, (j.tHecha[i] - .2f) * 3); u.gira(u.w * .5f, 170, -.03f, z); u.alfa = a; String s = "¡Claqueta! " + j.esc.metas[i].txt; float tw = u.ancho(Ui.TITULO, s, 28) + 90; u.sombra(u.w * .5f - tw * .5f, 146, tw, 54, 14, 14, .5f); u.caja(u.w * .5f - tw * .5f, 142, tw, 54, 14, AMAR, 0xF09010, 1, 1, TINTA, 3); u.icono("claqueta", u.w * .5f - tw * .5f + 36, 169, 34, TINTA, 1); u.texto(Ui.TITULO, s, u.w * .5f + 22, 170, 28, Ui.CEN, TINTA, 1); u.quieto(); u.alfa = 1; break; }
    }
    private void letreros(Ui u, Espectaculo e) {
        V o = new V(); float base = u.h * .74f; for (int i = e.letreros.size() - 1; i >= 0; i--) {
            Espectaculo.Letrero l = e.letreros.get(i); if (l.ux == 0) { j.r.cam.project(l.p, o); l.ux = o.z < 0 ? .5f : V.clamp(o.x, .2f, .8f); l.uy = o.z < 0 ? .5f : V.clamp(o.y, .34f, .70f); }
            float n = l.grande ? 34 : 23, t = 1.7f - l.vida, y = Math.min(l.uy * u.h - t * 26, base - n), x = l.ux * u.w; base = y - n * .75f; if (y < 215) break; float z = t < .18f ? .5f + t / .18f * .7f : (t < .3f ? 1.2f - (t - .18f) / .12f * .2f : 1), a = Math.min(1, l.vida * 2.5f); String p = "  +" + l.pts; float w1 = u.ancho(Ui.TITULO, l.txt, n), w2 = u.ancho(Ui.TITULO, p, n * .8f), x0 = x - (w1 + w2) * .5f;
            u.gira(x, y, -.03f, z); u.texto(Ui.TITULO, l.txt, x0, y, n, Ui.IZQ, l.grande ? AMAR : CREMA, a, TINTA, n * .11f); u.texto(Ui.TITULO, p, x0 + w1, y, n * .8f, Ui.IZQ, 0x6AE890, a, TINTA, n * .09f); if (l.gusta) u.icono("corazon", x0 + w1 + w2 + n * .55f, y, n * .8f, 0xFF5A6E, a, TINTA, 2); u.quieto();
        }
    }
    private void zonas(Ui u) {
        if (j.esc == null) return; V o = new V(), c = j.pl.yo.centro(new V()); for (int i = 0; i < 3; i++) { Plato.Zona z = j.zona(i); if (z == null || j.hecha[i]) continue; V p = new V(z.x, z.y + 1.2f, z.z); j.r.cam.project(p, o); float x = o.x * u.w, y = o.y * u.h; boolean fuera = o.z < 0 || x < 60 || x > u.w - 60 || y < 130 || y > u.h - 70; if (o.z < 0) { V d = new V(p).sub(j.r.cam.pos); x = u.w * .5f + d.dot(j.r.cam.right) * 60; y = u.h * .5f; x = x > u.w * .5f ? u.w - 60 : 60; } x = V.clamp(x, 60, u.w - 60); y = V.clamp(y, 130, u.h - 150); float b = 1 + .08f * (float) Math.sin(j.t * 5); u.disco(x, y, 25 * b, TINTA, .75f); u.aro(x, y, 25 * b, 2.2f, 1, AMAR, 1, 0, 0); u.icono("claqueta", x, y, 28, AMAR, 1); u.texto(Ui.TEXTO, Math.round(c.dist(p)) + " m", x, y + 38, 16, Ui.CEN, CREMA, fuera ? .8f : 1, TINTA, 2f); }
    }
    private void boton(Ui u, Boton b) { float z = 1 - .10f * (b.abajo ? 1 : 0) + .06f * Math.max(0, b.pop); boolean osc = b.c == CREMA; float r = b.r * z; u.disco(b.x, b.y + 3, r + 1, 0, .28f); if (osc) { u.disco(b.x, b.y, r, TINTA, b.abajo ? .85f : .55f); u.aro(b.x, b.y, r - 1.5f, 1.5f, 1, CREMA, b.abajo ? .9f : .45f, 0, 0); u.icono(b.ic, b.x, b.y, r * 1.15f, b.abajo ? AMAR : CREMA, .95f); } else { u.disco(b.x, b.y, r, b.c, b.abajo ? 1 : .88f); u.aro(b.x, b.y, r - 2, 2, 1, TINTA, .55f, 0, 0); u.icono(b.ic, b.x, b.y, r * 1.18f, TINTA, 1); } }
    private void tactil(Ui u) {
        float bx = stick >= 0 ? sx : 150, by = stick >= 0 ? sy : u.h - 140, a = stick >= 0 ? .55f : .30f; u.disco(bx, by, 82, TINTA, a * .7f); u.aro(bx, by, 80, 2, 1, CREMA, a, 0, 0); u.disco(bx + px * 52, by + py * 52, 34, CREMA, stick >= 0 ? .9f : .5f);
        for (Boton b : todos) if (b.ve && b != pausa && b != corten && b != cat) { boton(u, b); if (b == lento) u.aro(b.x, b.y, b.r + 4, 3, j.conc, j.lento ? ROJO : AMAR, .95f, TINTA, .4f); }
        if (j.pl.yo.estado == Actor.PIE && tAyuda < 1 && j.g.ayuda) { u.texto(Ui.TEXTO, "¡Trastazo!", tras.x, tras.y + tras.r + 16, 15, Ui.CEN, CREMA, .9f, TINTA, 1.8f); u.texto(Ui.TEXTO, "Saltar", salto.x, salto.y + salto.r + 14, 14, Ui.CEN, CREMA, .8f, TINTA, 1.8f); }
    }
    private void ordenador(Ui u, float dt) {
        int e = j.pl.yo.estado; String[] q; if (j.catalogo) return; if (e == Actor.COCHE) q = new String[]{"W A S D", "Conducir", "Espacio", "Freno de mano", "Q", "¡Saltar!", "E", "Bajar"}; else if (e == Actor.CANON) q = new String[]{"Ratón", "Apuntar", "Clic", "¡Fuego!", "E", "Bajar"}; else if (e == Actor.MUNECO) q = new String[]{"W A S D", "Girar en el aire", "Espacio", "Encogerse", "Q", "Levantarse"}; else q = j.pl.yo.mano != null ? (j.frasco() ? new String[]{"Clic", "Lanzar", "E", "Beber", "Clic der.", "Soltar"} : new String[]{"Clic", "Lanzar", "Clic der.", "Soltar"}) : new String[]{"Q", "¡Trastazo!", "Espacio", "Saltar", "Clic", "Pegar", "Clic der.", "Coger", "Mayús", "Cámara lenta"};
        if (j.g.ayuda) { float x = 24, y = u.h - 30; for (int i = 0; i < q.length; i += 2) { float a = u.ancho(Ui.TEXTO, q[i], 15) + 18; u.caja(x, y - 14, a, 28, 7, CREMA, 0xD8D0C0, .92f, .92f, TINTA, 2); u.texto(Ui.TEXTO, q[i], x + a * .5f, y + 1, 15, Ui.CEN, TINTA, 1); x += a + 8; u.texto(Ui.TEXTO, q[i + 1], x, y + 1, 15, Ui.IZQ, CREMA, .95f, TINTA, 1.8f); x += u.ancho(Ui.TEXTO, q[i + 1], 15) + 20; } }
        if (j.usa != null && e == Actor.PIE) { String s = "E   " + (j.usa.canon != null ? "Meterse en el cañón" : "Subir al " + (j.usa.id.equals("rover") ? "rover" : "coche")); float a = u.ancho(Ui.TITULO, s, 22) + 40; u.caja(u.w * .5f - a * .5f, u.h - 104, a, 40, 12, AMAR, .95f); u.texto(Ui.TITULO, s, u.w * .5f, u.h - 83, 22, Ui.CEN, TINTA, 1); }
        float x = u.w - 46, y = u.h - 46; u.disco(x, y, 26, TINTA, .6f); u.icono("lento", x, y, 28, j.lento ? ROJO : CREMA, 1); u.aro(x, y, 29, 3, j.conc, j.lento ? ROJO : AMAR, .95f, TINTA, .4f);
    }
}
