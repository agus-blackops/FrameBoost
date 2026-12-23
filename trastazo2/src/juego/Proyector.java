package juego;

import java.util.ArrayList;
import java.util.Random;
import wallop.gfx.Ambiente;
import wallop.gfx.Piel;
import wallop.gfx.Renderer;
import wallop.gfx.Ui;
import wallop.math.Q;
import wallop.math.V;
import wallop.phys.World;

/** Shows a film: cuts the takes into shots the way its director would, and adds titles, music and credits. */
final class Proyector {
    static final int LOGO = 0, TITULO = 1, ROTULO = 2, TOMA = 3, FIN = 4, CREDITOS = 5;
    private static final int FIJA = 0, SIGUE = 1, ORBITA = 2, GRUA = 3, FRENTE = 4, CENITAL = 5, ZOOM = 6;
    static final class Parte { int tipo, cam, escena; float dur, a, b, ang, dist, alto, fov = .95f; boolean abre, cierra, lenta; Toma.Corte c; final V pos = new V(); String txt = "", sub = ""; }

    private final Juego j; Estreno e; private Toma[] tomas; private Directores.Director d; private Estreno.Datos datos; private Ambiente env; private Plato pl;
    final ArrayList<Parte> partes = new ArrayList<>(); int i; float tp, tc, total, visto; boolean pausa, acabada; private final V foco = new V(), cam = new V(), ojo = new V(); private float dEsc, tCine, tapado; private boolean corte;
    Proyector(Juego j) { this.j = j; }

    /** Everything ready to start. The set of the film has to be up. */
    void pon(Estreno e, Toma[] t) {
        this.e = e; tomas = t; d = Directores.dame(e.director); datos = new Estreno.Datos(t); pl = j.pl; env = pl.env.copia(); Directores.revela(d, env); partes.clear(); Random r = new Random(datos.semilla); i = 0; tp = 0; visto = 0; tCine = 0; pausa = acabada = false; float ult = -9;
        Parte p = nueva(LOGO, 3.4f, -1); p = nueva(TITULO, 6.0f, -1); p.c = t[0].cortes.get(0); boolean cap = d.id.equals("simon");
        for (int k = 0; k < 4; k++) {
            if (cap) { p = nueva(ROTULO, 2.6f, k); p.txt = "Capítulo " + (k + 1); p.sub = d.rotulos[4 + k]; } int n0 = partes.size(); for (Toma.Corte c : t[k].cortes) ult = monta(c, k, r, ult); if (partes.size() > n0) { partes.get(n0).abre = true; partes.get(partes.size() - 1).cierra = true; if (d.id.equals("greta")) partes.get(n0).txt = d.rotulos[(int) Math.abs((datos.semilla + k * 3) % 8)]; }
        }
        partes.get(partes.size() - 1).cierra = false; p = nueva(FIN, 3.6f, 3); p.c = partes.get(partes.size() - 2).c; p.a = p.b = p.c == null ? 0 : p.c.dur - .05f; p = nueva(CREDITOS, 17f, -1); total = 0; for (Parte q : partes) total += q.dur; empieza();
    }
    private Parte nueva(int tipo, float dur, int esc) { Parte p = new Parte(); p.tipo = tipo; p.dur = dur; p.escena = esc; partes.add(p); return p; }

    // ------------------------------------------------------------------------------------ the shots ----

    /** Cuts one moment into shots. Returns the direction of the last camera. */
    private float monta(Toma.Corte c, int esc, Random r, float ult) {
        float P = V.clamp(c.pico, .3f, Math.max(.31f, c.dur - .1f)), D = c.dur, ini = Math.max(0, P - 3.5f); ArrayList<float[]> s = new ArrayList<>();      // from, to, what for (0 before, 1 the blow, 2 after)
        if (d.corte > 5) s.add(new float[]{ini, D, 1});
        else {
            float g = P - .9f; if (g - ini < .7f) g = ini; else { int n = Math.max(1, Math.round((g - ini) / d.corte)); for (int k = 0; k < n; k++) s.add(new float[]{ini + (g - ini) * k / n, ini + (g - ini) * (k + 1) / n, 0}); }
            float f = Math.min(D, P + 1.1f); if (D - f < .5f) f = D; if (d.angulos > 1 && c.dur > 2) { s.add(new float[]{g, Math.min(D, P + .30f), 1}); s.add(new float[]{Math.max(0, P - .55f), f, 1}); } else s.add(new float[]{g, f, 1}); if (D - f > .5f) s.add(new float[]{f, D, 2});
        }
        for (int k = 0; k < s.size(); k++) {
            float[] q = s.get(k); Parte p = nueva(TOMA, 0, esc); p.c = c; p.a = q[0]; p.b = q[1]; int que = (int) q[2]; p.lenta = que == 1; tipo(p, que, k, r); ult = coloca(p, r, ult); float t = p.a; while (t < p.b) { t += vel(p, t) / 60f; p.dur += 1 / 60f; }
        }
        return ult;
    }
    private void tipo(Parte p, int que, int k, Random r) {
        float l = d.lejos; p.alto = d.alto;
        switch (d.id) {
            case "greta": p.cam = FIJA; p.dist = 9.5f; p.alto = 1.2f; p.fov = .62f; return;
            case "simon": p.cam = que == 1 && r.nextInt(3) == 0 ? CENITAL : FRENTE; p.dist = que == 1 ? 6.4f : 8.4f; p.alto = .25f; p.fov = .62f; return;
            case "rita": p.cam = que == 1 && k % 2 == 1 ? ORBITA : SIGUE; p.dist = 3.6f; p.alto = .35f + .5f * r.nextFloat(); p.fov = 1.05f; return;
            case "bruno": p.cam = que == 2 ? GRUA : (que == 1 ? ORBITA : r.nextInt(2)); p.dist = que == 1 ? 4.6f : 6.4f; p.alto = que == 1 ? .15f : .5f; p.fov = 1.05f; return;
            case "paco": p.cam = que == 2 || r.nextInt(3) == 0 ? FIJA : ZOOM; p.dist = 5.6f; p.alto = 1.2f; p.fov = .95f; return;
            default: p.cam = que == 0 ? (k == 0 ? FIJA : SIGUE) : (que == 1 ? (r.nextInt(3) == 0 ? ORBITA : FIJA) : GRUA); p.dist = (que == 0 ? 7f : (que == 1 ? 5.2f : 6.5f)) * l; p.alto = que == 1 ? .5f : 1.4f; p.fov = que == 0 ? .95f : .85f;
        }
    }
    /** Looks for the side from which the star is best seen during the whole shot. */
    private float coloca(Parte p, Random r, float ult) {
        V s = new V(), a = p.c.donde(p.a, new V()), b = p.c.donde(p.b, new V()), m = p.c.donde(p.lenta ? V.clamp(p.c.pico, p.a, p.b) : (p.a + p.b) * .5f, new V()); float largo = a.dist(b); if (p.cam == FIJA || p.cam == GRUA || p.cam == ZOOM) { p.dist = Math.max(p.dist, Math.min(16, largo * .62f)); if (p.cam != ZOOM) m.lerp(p.c.donde((p.a + p.b) * .5f, s), .35f); }
        if (p.cam == CENITAL) { World.Hit h = pl.w.ray(m.x, m.y + .5f, m.z, 0, 1, 0, 9, Atrezo.C_FIJO, null); if (h != null && h.t < 5) p.cam = FRENTE; else { p.dist = h == null ? 8.5f : h.t - .4f; return ult; } }
        if (pl.w.water > -1e8f && p.cam != CENITAL && m.y < pl.w.water + .2f) p.alto = Math.max(p.alto, p.dist * .75f);      // whoever sinks is seen from above
        int tapada = 0; float ini = r.nextFloat() * 6.2832f, best = -1e9f, ba = 0; int n = p.cam == FRENTE ? 4 : 16; V bp = new V(), c = new V(), dir = new V();
        for (int k = 0; k < n; k++) {
            float g = p.cam == FRENTE ? k * 1.5708f : ini + k * 6.2832f / n; dir.set((float) Math.sin(g) * p.dist, p.alto, (float) Math.cos(g) * p.dist); float l = dir.len(), q = r.nextFloat() * .5f; World.Hit h = pl.w.ray(m.x, m.y, m.z, dir.x / l, dir.y / l, dir.z / l, l + .4f, Atrezo.C_FIJO, null); float e = h == null ? 1 : Math.max(.2f, (h.t - .45f) / l); c.set(m).add(dir.x * e, dir.y * e, dir.z * e); suelo(c); q += 2.2f * Math.min(1, e * l / Math.min(l, 3.2f)) + .8f * e;
            int ta = 0; for (int t = 0; t < 6; t++) { p.c.donde(p.a + (p.b - p.a) * (t + .5f) / 6, s); if (p.cam != FIJA && p.cam != ZOOM && p.cam != GRUA) c.set(s).add(dir.x, dir.y, dir.z); float x = c.x - s.x, y = c.y - s.y, z = c.z - s.z, w = (float) Math.sqrt(x * x + y * y + z * z) + 1e-4f; if (w < 1.3f) q -= .8f; if (pl.w.ray(s.x, s.y, s.z, x / w, y / w, z / w, w - .1f, Atrezo.C_FIJO, null) != null) { q -= .8f; ta++; } else if (t % 2 == 1 && p.c.estorba(p.a + (p.b - p.a) * (t + .5f) / 6, s, c) > 0) q -= 1.1f; }
            if (ult > -9 && Math.abs(V.angDiff(g, ult)) < .6f) q -= 1.1f; if (p.lenta) q += .5f * (float) Math.cos(V.angDiff(p.c.cara(V.clamp(p.c.pico - .3f, p.a, p.b)) + 3.1416f, g)); if (q > best) { best = q; ba = g; tapada = ta; c.set(m).add(dir.x * e, dir.y * e, dir.z * e); suelo(c); bp.set(c); }
        }
        p.ang = ba; p.pos.set(bp); if (tapada > 1 && (p.cam == FIJA || p.cam == ZOOM || p.cam == GRUA)) { p.cam = SIGUE; p.dist = Math.min(p.dist, 6f); } return ba;
    }
    private void suelo(V c) { World.Hit s = pl.w.ray(c.x, c.y + .4f, c.z, 0, -1, 0, 1.2f, Atrezo.C_FIJO, null); if (s != null) c.y = Math.max(c.y, s.y + .30f); if (pl.w.water > -1e8f) c.y = Math.max(c.y, pl.w.water + .30f); }
    /** Speed of the film at the moment t: slower around the blow. */
    private float vel(Parte p, float t) { if (!p.lenta) return 1; float P = p.c.pico, k = V.smooth(P - .85f, P - .45f, t) * (1 - V.smooth(P + .40f, P + .85f, t)); return 1 + (d.lenta - 1) * k; }

    // ------------------------------------------------------------------------------------ projecting ----

    Parte parte() { return partes.get(Math.min(i, partes.size() - 1)); }
    private void empieza() {
        Parte p = parte(); tp = 0; tc = p.a; corte = true; tapado = 0; if (p.c != null) p.c.empieza(tc); if (i == 0 || partes.get(i - 1).c != p.c || p.tipo != TOMA || p.a < partes.get(i - 1).b - .01f) pl.fx.clear();
        if (p.tipo == LOGO) { j.son.musica("nada"); } else if (p.tipo == TITULO) j.son.musica(pl.musica); else if (p.tipo == CREDITOS) j.son.musica("estudio");
    }
    void salta() { visto += Math.max(0, parte().dur - tp); int esc = parte().escena, tipo = parte().tipo; do { i++; if (i >= partes.size()) { i = partes.size() - 1; acabada = true; return; } if (parte().escena == esc && parte().tipo == tipo) visto += parte().dur; } while (tipo == TOMA && parte().tipo == TOMA && parte().escena == esc); empieza(); }
    void calla() { j.son.bucle(0, "motor", 0, .6f); j.son.m.lento = 1; j.son.m.tapado = 0; j.r.cinta = 0; j.r.grano = Renderer.GRANO; j.r.blur = 0; j.r.aberration = 0; j.r.fade[3] = 0; pl.fx.clear(); }

    void cuadro(float dt) {
        Parte p = parte(); if (!pausa) { tCine += dt; tp += dt; visto += dt; pl.t += dt; } float v = p.tipo == TOMA ? vel(p, tc) : 1; if (p.tipo == TOMA) { if (!pausa) tc += dt * v; if (tc >= p.b) { visto += p.dur - tp; if (sigue()) return; p = parte(); v = vel(p, tc); } } else if (tp >= p.dur) { if (sigue()) return; p = parte(); }
        Renderer r = j.r; r.cinta = d.tele ? 1 : 0; r.grano = d.id.equals("greta") ? .085f : (d.tele ? .10f : .034f); r.aberration = d.id.equals("bruno") && p.lenta ? .45f : 0; r.blur = d.tele ? 0 : .55f; float fu = 0; j.son.m.lento = pausa ? .05f : .35f + .65f * v; j.son.m.tapado = V.clamp((1 - v) * .8f, 0, .7f);
        if (!pausa) for (Plato.Vivo z : pl.vivos) z.paso(dt); pl.fx.update(pausa ? 0 : dt * v);
        if (p.tipo == TOMA) { p.c.dibuja(pl, Math.min(tc, p.c.dur), r, pausa ? null : j.son, 1); float m = p.c.motor(tc); j.son.bucle(0, "motor", m > 3 && !pausa ? .34f : 0, .6f + m * .05f); camara(p, pausa ? 0 : dt); if (p.abre) fu = Math.max(fu, 1 - tp / .45f); if (p.cierra) fu = Math.max(fu, 1 - (p.dur - tp) / .5f); }
        else { j.son.bucle(0, "motor", 0, .6f); Toma.Corte c = p.c; if (c != null) { c.empieza(p.tipo == FIN ? 1e9f : 0); c.dibuja(pl, p.tipo == FIN ? c.dur - .02f : 0, r, null, 0); } else { r.statics = pl.fijo; r.begin(); pl.luces(); }
            if (p.tipo == TITULO) { V s = new V(pl.entrada).add(0, 1.4f, 0); float k = V.smooth(0, 1, tp / p.dur), a = pl.entradaYaw + 2.2f - k * 1.1f; for (Toma.Persona q : c.gente) if (q.estrella && q.dib != null) q.dib.oculto = true; gira(s, a, 17 - 6 * k, 8.5f - 5 * k, 1f); fu = Math.max(1 - tp / 1.0f, 1 - (p.dur - tp) / .6f); } else if (p.tipo == FIN) { fu = Math.max(.66f * V.smooth(0, .9f, tp), V.smooth(p.dur - .7f, p.dur, tp)); } else fu = 1; }
        r.env = env; r.fade[0] = r.fade[1] = r.fade[2] = 0; r.fade[3] = V.clamp(fu, 0, 1);
    }
    private boolean sigue() { i++; if (i >= partes.size()) { i = partes.size() - 1; acabada = true; tp = parte().dur; return true; } empieza(); return false; }
    /** Around a point, coming closer when there is a wall. */
    private void gira(V f, float a, float dist, float al, float fov) { V q = new V((float) Math.sin(a) * dist, al, (float) Math.cos(a) * dist); float l = q.len(); World.Hit h = pl.w.ray(f.x, f.y, f.z, q.x / l, q.y / l, q.z / l, l + .3f, Atrezo.C_FIJO, null); float k = h == null ? 1 : Math.max(.7f, h.t - .4f) / l; dEsc = corte ? k : (k < dEsc ? k : dEsc + (k - dEsc) * .06f); ojo.set(f).add(q.x * dEsc, q.y * dEsc, q.z * dEsc); suelo(ojo); j.r.cam.pos.set(ojo); j.r.cam.fov = fov; j.r.cam.lookAt(f); j.r.focus = ojo.dist(f); corte = false; }
    private void camara(Parte p, float dt) {
        Renderer r = j.r; V s = p.c.donde(tc, new V()); s.y += .1f; float k = V.damp(d.id.equals("simon") ? 7 : (d.id.equals("greta") ? 2.2f : 9), dt); float lejos = foco.dist(s), aguanta = d.id.equals("greta") ? 1.8f : 1.1f; if (corte) foco.set(s); else foco.lerp(s, lejos > aguanta ? Math.max(k, 1 - aguanta / lejos) : k); float u = V.clamp((tc - p.a) / Math.max(.1f, p.b - p.a), 0, 1);
        switch (p.cam) {
            case SIGUE: gira(foco, p.ang + .25f * (u - .5f), p.dist, p.alto, p.fov); break;
            case ORBITA: gira(foco, p.ang + (p.ang > 3 ? 1 : -1) * (u - .5f) * 1.3f, p.dist, p.alto, p.fov); break;
            case FRENTE: gira(foco, p.ang, p.dist, p.alto, p.fov); break;
            case CENITAL: ojo.set(foco.x, foco.y + p.dist, foco.z + .02f); r.cam.pos.set(ojo); r.cam.fov = .8f; r.cam.rot.axis(1, 0, 0, -1.5706f); r.focus = p.dist; corte = false; break;
            default: ojo.set(p.pos); if (p.cam == GRUA) ojo.y += 2.6f * V.smooth(0, 1, u); else if (d.id.equals("greta")) { float g = (float) Math.sin(p.ang + 1.5708f), h = (float) Math.cos(p.ang + 1.5708f); ojo.x += g * (u - .5f) * .8f; ojo.z += h * (u - .5f) * .8f; } r.cam.pos.set(ojo); float di = ojo.dist(foco), z = V.clamp(di / Math.max(3, p.dist), .45f, 1.25f); r.cam.fov = p.cam == ZOOM ? 1.0f - .52f * V.smooth(.0f, .28f, u) : V.clamp(p.fov / (float) Math.sqrt(Math.max(.8f, z)), .35f, 1.15f); r.cam.lookAt(foco); r.focus = di; corte = false;
        }
        // when the set hides the star for a while, or it goes too far away, the editor cuts to another camera
        if (dt > 0) { tapado = !seVe(s, r.cam.pos) ? tapado + dt : (p.c.estorba(tc, s, r.cam.pos) > 0 ? tapado + dt * .6f : Math.max(0, tapado - dt)); if (tapado > .3f && p.b - tc > .5f) { tapado = -1.5f; float a = p.a; p.a = tc; if (p.cam == FIJA || p.cam == ZOOM || p.cam == GRUA || p.cam == CENITAL) { p.cam = SIGUE; p.alto = Math.max(p.alto, .9f); } p.dist = Math.min(p.dist, 5.5f); coloca(p, new Random((long) (tc * 1000)), p.ang); p.a = a; corte = true; } }
        float m = d.tiembla * (.012f + (p.lenta ? .010f : 0) + .05f * cerca(p)); if (m > 0) r.cam.rot.mul(r.cam.rot, new Q().euler((float) (Math.sin(tCine * 5.1) + .6 * Math.sin(tCine * 13.7)) * m * .6f, (float) (Math.sin(tCine * 4.3 + 1) + .6 * Math.sin(tCine * 11.9)) * m * .6f, (float) Math.sin(tCine * 3.7 + 2) * m * .5f));
        float osc = env.zenith[0] + env.zenith[1] + env.zenith[2] + env.horizon[0] + env.horizon[1] + env.horizon[2], l = 2.6f * V.clamp(1 - osc, 0, 1); if (l > .1f) { V q = new V(r.cam.pos).sub(foco); float n = Math.max(.1f, q.len()); r.light(foco.x + q.x / n * 1.7f, foco.y + 1.5f, foco.z + q.z / n * 1.7f, 6, l, l * .95f, l * .90f); }      // in the dark sets somebody holds a lamp for the star
        // nobody stands between the camera and the star
        V f = foco; float dx = r.cam.pos.x - f.x, dy = r.cam.pos.y - f.y, dz = r.cam.pos.z - f.z, l2 = dx * dx + dy * dy + dz * dz; for (Toma.Persona q : p.c.gente) { if (q.estrella || q.dib == null) continue; Piel.Dibujo b = q.dib; float px = b.x - f.x, py = b.y - f.y, pz = b.z - f.z, t = (px * dx + py * dy + pz * dz) / Math.max(.01f, l2); if (t < .25f || t > 1.15f) continue; float ex = px - dx * t, ez = pz - dz * t, ey = py - dy * t; b.oculto = ex * ex + ez * ez < .28f && Math.abs(ey) < 1.1f; }
    }
    /** Whether the star is in sight from there: no wall, no water seen from below, and not a dot in the distance. */
    private boolean seVe(V s, V c) { float x = c.x - s.x, y = c.y - s.y, z = c.z - s.z, l = (float) Math.sqrt(x * x + y * y + z * z); return l < 24 && (l < .6f || pl.w.ray(s.x, s.y, s.z, x / l, y / l, z / l, l - .1f, Atrezo.C_FIJO, null) == null); }
    /** For the tests: the star is in the picture. */
    boolean seVe() { Parte p = parte(); if (p.tipo != TOMA) return true; V s = p.c.donde(tc, new V()), q = new V(); j.r.cam.update(16f / 9); j.r.cam.project(s, q); return q.z > 0 && q.x > .02f && q.x < .98f && q.y > .02f && q.y < .98f && seVe(s, j.r.cam.pos); }
    float metros() { Parte p = parte(); return p.tipo != TOMA ? 0 : p.c.donde(tc, new V()).dist(j.r.cam.pos); }
    private float cerca(Parte p) { float x = tc - p.c.pico; return x < 0 || x > .7f ? 0 : 1 - x / .7f; }

    // --------------------------------------------------------------------------- what is written on it ----

    /** Titles, bars and credits over the picture. cartel: texture of the poster, or 0. */
    void encima(Ui u, int cartel) {
        Parte p = parte(); float W = u.w, H = u.h, cx = W / 2, cy = H / 2; boolean cuadrado = d.tele || d.id.equals("simon"); if (cuadrado && p.tipo != CREDITOS) { float m = (W - H * 1.40f) / 2; if (m > 0) { u.caja(0, 0, m, H, 0, 0, 1); u.caja(W - m, 0, m, H, 0, 0, 1); } } float b = p.tipo == CREDITOS || p.tipo == LOGO ? 0 : d.banda * H; if (b > 0) { u.caja(0, 0, W, b, 0, 0, 1); u.caja(0, H - b, W, b, 0, 0, 1); }
        switch (p.tipo) {
            case LOGO: { float z = Ui.muelle(tp / .7f), a = 1 - V.smooth(p.dur - .5f, p.dur, tp); if (d.tele) u.caja(cuadrado ? (W - H * 1.4f) / 2 : 0, 0, H * 1.4f, H, 0, 0x1A2AA8, a); u.gira(cx, cy - 60, 0, z); u.icono("claqueta", cx, cy - 60, 150, d.id.equals("greta") ? 0xE8E8E8 : Hud.AMAR, a); u.quieto(); u.texto(Ui.TITULO, "Estudios Trastazo", cx, cy + 62, 52, Ui.CEN, Hud.CREMA, a * V.smooth(.5f, 1, tp)); u.texto(Ui.TEXTO, d.tele ? "presenta (con el vídeo de un cuñado)" : "presenta", cx, cy + 108, 22, Ui.CEN, 0xC8C0D0, a * V.smooth(1, 1.5f, tp)); break; }
            case TITULO: { float a1 = V.smooth(.7f, 1.2f, tp) * (1 - V.smooth(2.2f, 2.6f, tp)), a2 = V.smooth(2.7f, 3.1f, tp) * (1 - V.smooth(p.dur - .5f, p.dur, tp)); u.texto(Ui.TEXTO, "una película de", cx, cy - 32, 22, Ui.CEN, Hud.CREMA, a1, 0, 2); u.texto(Ui.TITULO, d.nombre, cx, cy + 8, 52, Ui.CEN, d.id.equals("greta") ? 0xFFFFFF : Pantallas.cla(d.color, .25f), a1, 0x120E14, 4); if (a2 > 0) titulo(u, cx, cy, Math.min(W * .8f, cuadrado ? H * 1.2f : 1e9f), a2); break; }
            case ROTULO: { float m = cuadrado ? Math.max(0, (W - H * 1.40f) / 2) : 0, a = 1; u.caja(m, 0, W - 2 * m, H, 0, 0xE8B0A8, 1); u.caja(m + 46, 46, W - 2 * m - 92, H - 92, 6, 0, 0, 0, 0, 0x8A2436, 4); u.caja(m + 58, 58, W - 2 * m - 116, H - 116, 4, 0, 0, 0, 0, 0x8A2436, 1.5f); u.texto(Ui.TITULO, p.txt, cx, cy - 26, 64, Ui.CEN, 0x8A2436, a); u.parrafo(Ui.TEXTO, p.sub, cx, cy + 40, 25, H * 1.05f, Ui.CEN, 0x7A3C1C, a); u.icono("claqueta", cx, cy - 118, 54, 0xC89030, a); break; }
            case TOMA: if (p.txt.length() > 0) { float a = V.smooth(.5f, .9f, tp) * (1 - V.smooth(4.0f, 4.5f, tp)); u.texto(Ui.TEXTO, p.txt, cx, H - b - 34, 24, Ui.CEN, 0xF4F4F0, a, 0, 2.4f); } break;
            case FIN: { float a = V.smooth(.9f, 1.4f, tp) * (1 - V.smooth(p.dur - .4f, p.dur, tp)), z = d.id.equals("greta") ? 1 : Ui.muelle((tp - .9f) / .6f); u.gira(cx, cy, d.id.equals("simon") || d.id.equals("greta") ? 0 : -.05f, z); u.texto(Ui.TITULO, "Fin", cx, cy, d.id.equals("greta") ? 60 : 130, Ui.CEN, d.id.equals("greta") ? 0xFFFFFF : Hud.CREMA, a, Pantallas.osc(d.color, .5f), d.id.equals("greta") ? 0 : 9); u.quieto(); break; }
            default: creditos(u, cartel);
        }
        if (d.tele && p.tipo != CREDITOS) { float m = Math.max(0, (W - H * 1.4f) / 2); int s = (int) visto; u.texto(Ui.TITULO, "PLAY", m + 40, 50, 30, Ui.IZQ, 0xF4F8FF, .9f, 0x1A2A6A, 2.5f); u.icono("play", m + 40 + u.ancho(Ui.TITULO, "PLAY", 30) + 24, 49, 24, 0xF4F8FF, .9f); u.texto(Ui.TITULO, "SP  0:0" + s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60, m + 40, H - 46, 28, Ui.IZQ, 0xF4F8FF, .9f, 0x1A2A6A, 2.5f); }
    }
    private void titulo(Ui u, float cx, float cy, float ancho, float a) {
        String t = e.titulo; float px = 96; int id = d.id.equals("greta") ? 1 : (d.id.equals("simon") ? 2 : 0); if (id == 1) px = 44; else if (id == 2) px = 60; while (px > 20 && u.ancho(Ui.TITULO, t, px) > ancho) px -= 2; float w = u.ancho(Ui.TITULO, t, px);
        if (id == 1) { u.texto(Ui.TITULO, t.toLowerCase(new java.util.Locale("es")), cx, cy + 120, px, Ui.CEN, 0xFFFFFF, a); return; } if (id == 2) { u.caja(cx - w / 2 - 44, cy - 62, w + 88, 124, 6, 0xE8B0A8, a); u.caja(cx - w / 2 - 34, cy - 52, w + 68, 104, 4, 0, 0, 0, 0, 0x8A2436, 3 * a); u.texto(Ui.TITULO, t, cx, cy + 2, px, Ui.CEN, 0x8A2436, a); return; }
        float z = 1 + .25f * (1 - V.smooth(2.7f, 3.2f, tp)); u.gira(cx, cy, d.id.equals("pilar") || d.id.equals("paco") ? -.03f : 0, z); int c = d.id.equals("bruno") ? 0xFFB020 : (d.id.equals("rita") ? 0xFF4A30 : (d.id.equals("paco") ? 0x7AF0A0 : Hud.AMAR)); u.texto(Ui.TITULO, t, cx + 5, cy + 7, px, Ui.CEN, 0x120E14, a * .7f, 0x120E14, px * .11f); u.texto(Ui.TITULO, t, cx, cy, px, Ui.CEN, c, a, 0x120E14, px * .09f); u.quieto();
    }
    private ArrayList<String[]> letras;
    private void creditos(Ui u, int cartel) {
        float W = u.w, H = u.h; u.caja(0, 0, W, H, 0, 0x0A080C, 1); if (letras == null || tp < .05f) letras = lista(); float cx = W * (cartel != 0 ? .66f : .5f), y = H + 30 - tp * 78; if (cartel != 0) { float ph = H * .74f, pw = ph / 1.5f, a = V.smooth(0, 1, tp); u.foto(cartel, W * .30f - pw / 2, (H - ph) / 2, pw, ph, 0, 0, 1, 1, 0xFFFFFF, a); }
        for (String[] l : letras) { if (l.length == 1) { if (y > -40 && y < H + 40) u.texto(Ui.TITULO, l[0], cx, y, 30, Ui.CEN, Hud.AMAR, 1); y += 54; } else { if (y > -60 && y < H + 40) { u.texto(Ui.TEXTO, l[0], cx, y, 16, Ui.CEN, 0xA8A0B4, 1); u.texto(Ui.TITULO, l[1], cx, y + 26, 25, Ui.CEN, Hud.CREMA, 1); } y += 66; } }
        float a = V.smooth(0, .6f, tp) * (1 - V.smooth(parte().dur - .8f, parte().dur, tp)); u.caja(0, 0, W, H, 0, 0, 1 - a);
    }
    private ArrayList<String[]> lista() {
        ArrayList<String[]> l = new ArrayList<>(); String n = e.actor; l.add(new String[]{e.titulo}); l.add(new String[]{"Dirección", d.nombre}); l.add(new String[]{"Especialista", n}); l.add(new String[]{"Doble del especialista", n}); l.add(new String[]{"Doble del doble", "también " + n});
        if (datos.booms > 0) l.add(new String[]{"Explosiones", datos.booms + (datos.booms == 1 ? " (y se notó)" : ", y solo la mitad queriendo")}); if (datos.huesos > 0) l.add(new String[]{"Huesos rotos (de mentira)", datos.huesos + ", todos de " + n}); if (datos.rotos > 0) l.add(new String[]{"Muebles que ya no están con nosotros", Hud.miles(datos.rotos)}); if (datos.tortazos > 0) l.add(new String[]{"Tortazos", datos.tortazos + (datos.tortazos == 1 ? " servido" : " servidos")}); if (datos.altura > 4) l.add(new String[]{"Caída más larga", Estreno.metros(datos.altura)}); if (datos.sandias > 0) l.add(new String[]{"Sandías", datos.sandias + ". Descansen en paz"}); if (datos.cristales > 0) l.add(new String[]{"Cristalería", datos.cristales + (datos.cristales == 1 ? " pieza, devuelta en trozos" : " piezas, devueltas en trozos")});
        l.add(new String[]{"Peluquería", "El viento"}); l.add(new String[]{"Catering", datos.sandias > 0 ? "Lo que quedó de las sandías" : "Bocadillos"}); l.add(new String[]{"Asesora de seguridad", "La abuela de " + n}); l.add(new String[]{"Claquetas", datos.claquetas + " de 12"}); l.add(new String[]{datos.tumbados > 0 ? "Ningún figurante resultó herido." : "Los figurantes se aburrieron."}); if (datos.tumbados > 0) l.add(new String[]{"Se enfadaron un poco", "" + datos.tumbados}); l.add(new String[]{"Rodada con", "motor Wallop"}); return l;
    }
}
