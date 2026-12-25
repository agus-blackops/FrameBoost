package juego;

import java.util.ArrayList;
import wallop.gfx.Chispas;
import wallop.gfx.Mat;
import wallop.math.Q;
import wallop.math.V;
import wallop.phys.Body;
import wallop.phys.Panel;

/**
 * Fire that spreads. Walls burn in zones of half a metre, props burn whole, and people for a moment. Whatever burns warms what is near it,
 * above all what is over it; what gets hot enough catches fire; and what has burnt out is no longer there to hold the roof. Water puts it out.
 */
final class Fuego {
    private final Plato p; Fuego(Plato p) { this.p = p; }
    private static final float LADO = .5f;

    /** A sheet that has been near a fire. For each zone: how hot it is, and since when it burns (-1: it does not, -2: nothing left). */
    static final class Hoja {
        final Cosa c; final Panel a; final int nx, ny; final float ax, ay; final float[] calor, edad, dura; final int[] n; final float prende; int vivas; float vista, cerca = -9; boolean sucia, mia;
        final ArrayList<Cosa> muros = new ArrayList<>(), cosas = new ArrayList<>(); final ArrayList<Integer> fuera = new ArrayList<>();
        Hoja(Cosa c) {
            this.c = c; a = c.panel; nx = Math.max(1, Math.round(a.hx * 2 / LADO)); ny = Math.max(1, Math.round(a.hy * 2 / LADO)); ax = a.hx * 2 / nx; ay = a.hy * 2 / ny; calor = new float[nx * ny]; edad = new float[calor.length]; dura = new float[calor.length]; n = new int[calor.length]; prende = arde(a.mat); cuenta(); for (int z = 0; z < n.length; z++) edad[z] = n[z] == 0 ? -2 : -1;
        }
        void cuenta() { java.util.Arrays.fill(n, 0); for (int k = 0; k < a.cel.length; k++) if (a.cel[k] != 0) n[zona(a.cx(k), a.cy(k))]++; }
        int zona(float x, float y) { return Math.max(0, Math.min(ny - 1, (int) ((y + a.hy) / ay))) * nx + Math.max(0, Math.min(nx - 1, (int) ((x + a.hx) / ax))); }
        float zx(int z) { return -a.hx + (z % nx + .5f) * ax; }
        float zy(int z) { return -a.hy + (z / nx + .5f) * ay; }
    }
    private final ArrayList<Hoja> hojas = new ArrayList<>(); private final ArrayList<Cosa> arden = new ArrayList<>(); private final ArrayList<float[]> charcos = new ArrayList<>(), hogueras = new ArrayList<>();
    private float t, tRuido, tPrende = -9, tPuntos = -9; private int vivas;
    private final V v = new V(), l = new V(), ex = new V(), ey = new V();

    /** How easily each thing burns: 0 = never. */
    static float arde(int mat) { return mat == Mat.TABLA || mat == Mat.MADERA ? 1 : mat == Mat.PAJA ? 2.2f : mat == Mat.CARTON ? 1.7f : mat == Mat.TELA ? 2f : 0; }
    static float arde(Cosa c) {
        if (c.coche != null && c.coche.power > 0 || c.canon != null || c.panel != null || c.t.isEmpty()) return 0; if (c.explosion > 0) return .8f; if (c.id.equals("adorno") || c.id.equals("coche")) return arde(c.t.get(0).mat);
        return c.sup == Cosa.MADERA ? c.escombro && arde(c.t.get(0).mat) == 0 ? 0 : 1 : c.sup == Cosa.PAJA ? 2.2f : c.sup == Cosa.TELA ? 1.6f : 0;
    }
    /** No air, no fire; and none under the water. */
    private boolean aire(float x, float y, float z) { return y > p.w.water && (p.vacio == null || p.vacio.dentro(new V(x, y, z))); }
    private int tope() { return (int) (16 + 44 * Math.min(1, p.fx.amount)); }
    private float az() { return p.az.nextFloat(); }
    private Hoja hoja(Cosa c) { if (c.hoja == null) { c.hoja = new Hoja(c); } if (!hojas.contains(c.hoja)) hojas.add(c.hoja); return c.hoja; }

    // ---------------------------------------------------------------------------------- what others ask for ----

    /** A camp fire that is part of the set: always lit, and it lights what gets into it. */
    void hoguera(float x, float y, float z) { hogueras.add(new float[]{x, y, z}); }
    /** Burning oil on the floor. */
    void charco(float x, float y, float z, boolean mia) { if (!aire(x, y + .1f, z)) return; float g = p.piso(new V(x, y + .3f, z)); if (g < -40) g = y; charcos.add(new float[]{x, g, z, 6.5f, .65f, mia ? 1 : 0}); foco(x, g + .4f, z, 1.5f, 1.3f, mia); ruido("prende", x, y, z, .9f); }
    /** A blast lights what is left around it. */
    void explosion(float x, float y, float z, float k, boolean mia) { if (aire(x, y + .3f, z)) foco(x, y, z, 4.1f * k, 2.1f, mia); }
    /** Something burning hot at a point: warms everything within R. */
    void foco(float x, float y, float z, float R, float q, boolean mia) {
        for (Body b : p.w.nearStatic(x, y, z, R, new ArrayList<Body>())) if (b.user instanceof Cosa) calienta((Cosa) b.user, x, y, z, R, q, mia);
        for (Body b : p.w.near(x, y, z, R, new ArrayList<Body>())) if (b.user instanceof Cosa) calienta((Cosa) b.user, x, y, z, R, q, mia);
        gente(x, y, z, R * .7f, q, mia);
    }
    private void calienta(Cosa c, float x, float y, float z, float R, float q, boolean mia) {
        if (c.muerta) return; if (c.panel == null) { float e = arde(c); if (e > 0 && c.fuego <= 0) { float d = lejos(c, x, y, z); if (d < R) tuesta(c, q * e * (1.1f - d / R) * (.4f + az()), mia); } return; }
        c.b.toLocal(x, y, z, l); float lx = l.x + c.despX, ly = l.y + c.despY, lz = Math.max(0, Math.abs(l.z) - c.panel.hz); if (lz > R || Math.abs(lx) > c.panel.hx + R || Math.abs(ly) > c.panel.hy + R) return; Hoja h = hoja(c);
        for (int k = 0; k < h.n.length; k++) { if (h.edad[k] != -1) continue; float dx = h.zx(k) - lx, dy = h.zy(k) - ly, d = (float) Math.sqrt(dx * dx + dy * dy + lz * lz); if (d < R) sube(h, k, q * (1.1f - d / R) * (.35f + .85f * az()), mia); }
    }
    /** How far a thing is; of a post, only the pole counts. */
    private float lejos(Cosa c, float x, float y, float z) { if (!c.id.equals("poste")) return lejos(c.b.caja(), x, y, z); Trozo t = c.t.get(0); c.b.toLocal(x, y, z, l); float dy = Math.max(0, Math.abs(l.y) - t.sy); return Math.max(0, (float) Math.sqrt(l.x * l.x + dy * dy + l.z * l.z) - t.sx); }
    private static float lejos(float[] b, float x, float y, float z) { float dx = Math.max(0, Math.max(b[0] - x, x - b[3])), dy = Math.max(0, Math.max(b[1] - y, y - b[4])), dz = Math.max(0, Math.max(b[2] - z, z - b[5])); return (float) Math.sqrt(dx * dx + dy * dy + dz * dz); }
    /** Warms a zone, which may catch fire. What does not burn only gets sooty. */
    private void sube(Hoja h, int z, float q, boolean mia) {
        if (h.edad[z] != -1) return; if (h.prende == 0) { float a = h.calor[z]; h.calor[z] = Math.min(1, a + q * .30f); if ((int) (a * 4) != (int) (h.calor[z] * 4)) h.sucia = true; return; }
        h.calor[z] += q * h.prende; if (h.calor[z] < 1 || vivas >= tope()) return; h.edad[z] = 0; h.calor[z] = 1; h.dura[z] = (7 + 5 * az()) / (float) Math.sqrt(h.prende) * (.7f + h.a.hz * 4); h.vivas++; vivas++; h.mia |= mia; h.sucia = true; h.c.b.toWorld(h.zx(z) - h.c.despX, h.zy(z) - h.c.despY, 0, v); empieza(v.x, v.y, v.z, h.mia);
    }
    /** Warms a prop, which may catch fire. */
    void tuesta(Cosa c, float q, boolean mia) {
        if (c.fuego > 0 || c.muerta) return; c.calor += q; if (mia && c.culpa < 3) c.culpa = 3; if (c.calor < 1 || !c.escombro && vivas >= tope() || c.escombro && arden.size() > 14) return; V m = c.b.pos(v); if (!aire(m.x, m.y + .2f, m.z)) return;
        if (c.explosion > 0) { if (c.mecha < 0) c.mecha = .6f + az() * 1.2f; return; }
        c.fuego = c.fuego0 = (c.escombro ? 2.5f + 2.5f * az() : 4.5f + (float) Math.sqrt(Math.min(200, c.b.mass)) * .45f + 2 * az() + (c.id.equals("poste") ? 1.5f + c.t.get(0).sy : 0)) / (float) Math.sqrt(arde(c)); c.culpaFuego = mia; arden.add(c); if (!c.escombro) empieza(m.x, m.y, m.z, mia);
    }
    private void empieza(float x, float y, float z, boolean mia) { if (t - tPrende > .45f) { tPrende = t; ruido("prende", x, y, z, .55f); } if (mia && t - tPuntos > 2.2f) { tPuntos = t; p.esp.suma("incendio", "¡Esto arde!", 70, new V(x, y, z)); } }
    private void ruido(String s, float x, float y, float z, float vol) { p.son(s, new V(x, y, z), vol, .88f + Plato.AZV.nextFloat() * .24f); }

    /** Water: puts out everything within r, and it takes a while to dry. */
    void apaga(float x, float y, float z, float r, boolean mia) {
        int n = 0; for (int i = 0; i < hojas.size(); i++) { Hoja h = hojas.get(i); if (h.c.muerta) continue; for (int k = 0; k < h.edad.length; k++) { if (h.edad[k] < -1) continue; h.c.b.toWorld(h.zx(k) - h.c.despX, h.zy(k) - h.c.despY, 0, v); if (v.dist(new V(x, y, z)) > r) continue; h.calor[k] = -2.5f; if (h.edad[k] >= 0) { h.edad[k] = -1; h.vivas--; vivas--; h.sucia = true; if (n++ % 2 == 0) vapor(v.x, v.y, v.z); } } }
        for (int i = arden.size() - 1; i >= 0; i--) { Cosa c = arden.get(i); if (lejos(c, x, y, z) > r) continue; c.fuego = 0; c.calor = -2.5f; arden.remove(i); vapor(c.b.px, c.b.py, c.b.pz); n += 3; }
        for (int i = charcos.size() - 1; i >= 0; i--) { float[] c = charcos.get(i); if (Math.hypot(c[0] - x, c[2] - z) < r && Math.abs(c[1] - y) < r) { charcos.remove(i); n += 3; vapor(c[0], c[1], c[2]); } }
        for (Actor a : p.actores) if (a.llamas > 0 && a.centro(v).dist(new V(x, y, z)) < r + .4f) { apaga(a); n += 3; }
        if (n > 0) { ruido("apaga", x, y, z, Math.min(1, .4f + n * .05f)); if (mia) p.esp.suma("apagado", "¡Fuego apagado!", 60 + Math.min(12, n) * 10, new V(x, y, z)); }
    }
    private void vapor(float x, float y, float z) { p.fx.polvo(x, y + .2f, z, 1.1f, .86f, .88f, .90f); }

    // ---------------------------------------------------------------------------------------------- people ----

    private void gente(float x, float y, float z, float R, float q, boolean mia) { for (int i = 0; i < p.actores.size(); i++) { Actor a = p.actores.get(i); if (a.llamas > 0 || a.estado == Actor.COCHE || a.estado == Actor.CANON) continue; V m = a.centro(v); float dx = m.x - x, dy = m.y - y, dz = m.z - z, d = (float) Math.sqrt(dx * dx + dy * dy * .35f + dz * dz); if (d > R) continue; a.calor += q * (1.1f - d / R); if (a.calor > 1) quema(a, mia); } }
    /** Catches fire: a lot of running about, nothing serious. */
    void quema(Actor a, boolean mia) {
        if (a.llamas > 0 || a.calor < 0) return; a.llamas = a.jugador ? 5f : 3.4f; a.calor = 0; V m = a.centro(new V()); ruido("prende", m.x, m.y, m.z, .8f); p.son("ay", m, .9f, a.voz); a.grito = .8f;
        if (a.jugador) p.esp.suma("llamas", "¡En llamas!", 150, m); else { if (mia) { a.culpa = 5; p.esp.suma("figurantes", "¡" + a.ficha.nombre + " echa humo!", 90, m); } if (a instanceof Figurante) ((Figurante) a).asusta(new V(m.x + az() * 2 - 1, m.y, m.z + az() * 2 - 1), 3.2f); }
    }
    private void apaga(Actor a) { a.llamas = 0; a.calor = -2.5f; V m = a.centro(v); p.fx.polvo(m.x, m.y + .3f, m.z, .9f, .30f, .29f, .28f); }
    private void persona(Actor a, float dt) {
        if (a.calor > 0) a.calor = Math.max(0, a.calor - dt * .55f); else if (a.calor < 0) a.calor = Math.min(0, a.calor + dt); if (a.llamas <= 0) return;
        V m = a.centro(new V()); boolean rueda = a.estado == Actor.MUNECO && a.mu != null && a.mu.velocity(ex).len() > 1.1f; a.llamas -= dt * (rueda ? 2.6f : 1); a.hollin = Math.min(1, a.hollin + dt * .35f); if (m.y < p.w.water) { a.llamas = 0; a.calor = -2.5f; ruido("apaga", m.x, m.y, m.z, .7f); vapor(m.x, p.w.water, m.z); return; }
        if (a.llamas <= 0) { apaga(a); if (rueda && a.jugador) p.esp.suma("rueda", "¡Apagado rodando!", 80, m); return; }
        a.tLlama -= dt; if (a.tLlama > 0) return; a.tLlama = .075f; int i = p.az.nextInt(wallop.anim.Esq.N); if (a.mu != null && a.mu.b[i] == null) i = 0; if (a.mu != null) v.set(a.mu.b[i].px, a.mu.b[i].py, a.mu.b[i].pz); else v.set(a.pose.pos[i]); p.fx.llama(v.x, v.y - .08f, v.z, .46f); if (p.az.nextInt(4) == 0) foco(m.x, m.y - .2f, m.z, 1.0f, .16f, a.jugador || a.culpa > 0);
    }

    // ------------------------------------------------------------------------------------------ every step ----

    void paso(float dt) {
        t += dt; vivas = 0; p.esp.solo = true; for (Hoja h : hojas) if (!h.c.muerta) vivas += h.vivas; for (Cosa c : arden) if (!c.escombro) vivas += 2;
        for (int i = hojas.size() - 1; i >= 0; i--) { if (i >= hojas.size()) continue; Hoja h = hojas.get(i); if (h.c.muerta) { hojas.remove(h); continue; } if (h.vivas > 0) arde(h, dt); if (h.sucia && t > h.vista) rehaz(h); if (h.vivas == 0 && !h.sucia || h.c.muerta) hojas.remove(h); }
        for (int i = arden.size() - 1; i >= 0; i--) { if (i >= arden.size()) continue; Cosa c = arden.get(i); if (!cosa(c, dt)) arden.remove(c); }        // breaking one can put out or take away others
        for (int i = charcos.size() - 1; i >= 0; i--) { float[] c = charcos.get(i); float a = c[3]; if ((c[3] -= dt) <= 0) { charcos.remove(i); continue; } if ((int) (a * 9) == (int) (c[3] * 9)) continue; double g = az() * 6.28; float r = c[4] * (float) Math.sqrt(az()); p.fx.llama(c[0] + r * (float) Math.cos(g), c[1] - .05f, c[2] + r * (float) Math.sin(g), .75f * Math.min(1, c[3] * .6f)); if (p.az.nextInt(3) == 0) foco(c[0], c[1] + .4f, c[2], 1.25f, .22f, c[5] > 0); }
        if (!hogueras.isEmpty() && (int) (t * 3) != (int) ((t - dt) * 3)) for (float[] c : hogueras) foco(c[0], c[1] + .45f, c[2], .95f, .5f, false);
        p.esp.solo = false; for (int i = 0; i < p.actores.size(); i++) persona(p.actores.get(i), dt);
        if ((tRuido -= dt) <= 0) { tRuido = .8f; suena(); }
    }
    /** Crackling from two or three of the places that burn; and whoever is near one had better go. */
    private void suena() {
        int n = 0; for (int i = 0; i < hojas.size() && n < 3; i++) { Hoja h = hojas.get((i + (int) (t * 7)) % hojas.size()); if (h.vivas == 0 || h.c.muerta) continue; int z = viva(h); if (z < 0) continue; h.c.b.toWorld(h.zx(z) - h.c.despX, h.zy(z) - h.c.despY, 0, ex); ruido("llamas", ex.x, ex.y, ex.z, Math.min(1, .28f + h.vivas * .05f)); n++; for (Actor a : p.actores) if (a instanceof Figurante && a.llamas <= 0 && a.pos.dist(ex) < 3.8f) ((Figurante) a).asusta(ex, 1.8f); }
        if (n == 0 && (!arden.isEmpty() || !charcos.isEmpty())) { if (!charcos.isEmpty()) ruido("llamas", charcos.get(0)[0], charcos.get(0)[1], charcos.get(0)[2], .35f); else { Cosa c = arden.get(arden.size() - 1); ruido("llamas", c.b.px, c.b.py, c.b.pz, .32f); } }
    }
    private int viva(Hoja h) { int s = p.az.nextInt(h.edad.length); for (int i = 0; i < h.edad.length; i++) { int z = (s + i) % h.edad.length; if (h.edad[z] >= 0) return z; } return -1; }

    private void arde(Hoja h, float dt) {
        Cosa c = h.c; Panel a = h.a; if (t - h.cerca > 1.4f) busca(h); c.b.dir(1, 0, 0, ex); c.b.dir(0, 1, 0, ey); float ux = ex.y, uy = ey.y;
        for (int z = 0; z < h.edad.length; z++) {
            float e = h.edad[z]; if (e < 0) continue; float e2 = h.edad[z] = e + dt, D = h.dura[z]; if (e < D * .16f && e2 >= D * .16f || e < D * .38f && e2 >= D * .38f) h.sucia = true;
            if (e2 >= D) { h.edad[z] = -2; h.vivas--; h.fuera.add(z); h.sucia = true; continue; } float des = z * .37f; if ((int) (e * 5 + des) == (int) (e2 * 5 + des)) continue;
            // five times a second: a flame, and heat for the neighbours
            float k = Math.min(1, .25f + e2 * .5f) * Math.min(1, (D - e2) * .45f), x = h.zx(z) + (az() - .5f) * h.ax, y = h.zy(z) + (az() - .5f) * h.ay; int q = a.en(x, y); if (q < 0 || a.cel[q] == 0) { if (h.n[z] == 0) { h.edad[z] = -2; h.vivas--; continue; } q = -1; }
            c.b.toWorld(x - c.despX, y - c.despY, (az() < .5f ? 1 : -1) * (a.hz + .07f), v); if (!aire(v.x, v.y, v.z)) { h.edad[z] = -1; h.calor[z] = -2.5f; h.vivas--; h.sucia = true; vapor(v.x, v.y, v.z); continue; }
            float fx = v.x, fy = v.y, fz = v.z; if (q >= 0 && az() < .30f + .45f * k) p.fx.llama(fx, fy - .1f, fz, .45f + .65f * k);
            for (int i = 0; i < 4; i++) { int zx = z % h.nx + (i == 0 ? 1 : i == 1 ? -1 : 0), zy = z / h.nx + (i == 2 ? 1 : i == 3 ? -1 : 0); if (zx < 0 || zy < 0 || zx >= h.nx || zy >= h.ny) continue; float s = i == 0 ? ux : i == 1 ? -ux : i == 2 ? uy : -uy; sube(h, zy * h.nx + zx, k * (s > 0 ? .045f + .085f * s : .045f + .028f * s) * (.3f + 1.4f * az()), h.mia); }
            float dx = az() * 2 - 1, dy = az() * 1.7f - .35f, dz = az() * 2 - 1, r = .25f + az() * 1.0f; dx = fx + dx * r; dy = fy + dy * r * 1.3f; dz = fz + dz * r;
            for (int i = 0; i < h.muros.size(); i++) { Cosa m = h.muros.get(i); if (m.muerta) continue; m.b.toLocal(dx, dy, dz, l); float lx = l.x + m.despX, ly = l.y + m.despY; if (Math.abs(l.z) > m.panel.hz + .26f || Math.abs(lx) > m.panel.hx + .1f || Math.abs(ly) > m.panel.hy + .1f) continue; Hoja o = hoja(m); sube(o, o.zona(lx, ly), .42f * k, h.mia); }
            for (int i = 0; i < h.cosas.size(); i++) { Cosa m = h.cosas.get(i); if (m.muerta || m.fuego > 0) continue; float d = lejos(m, dx, dy, dz); if (d < .55f) tuesta(m, .20f * k * arde(m), h.mia); }
            gente(fx, fy, fz, .95f, .22f * k, h.mia);
            if (p.az.nextInt(1100) == 0) { pavesa(fx, fy, fz, h.mia); }
        }
    }
    /** A spark that the wind takes to something else. */
    private void pavesa(float x, float y, float z, boolean mia) { double g = az() * 6.28; float r = 2 + 3 * az(), a = x + r * (float) Math.cos(g), b = z + r * (float) Math.sin(g); p.fx.put(Chispas.LUZ, x, y + .5f, z, (a - x) * .7f, 2.4f, (b - z) * .7f, 1.5f, .035f, .02f).col(9f, 3.4f, .7f, 1f).fis(-2.4f, .1f, 0).luz(0, 1, .03f); foco(a, y + .3f, b, .7f, .9f, mia); }
    /** What is close enough to be reached by its flames. */
    private void busca(Hoja h) {
        h.cerca = t + az() * .3f; h.muros.clear(); h.cosas.clear(); float[] b = h.c.b.caja().clone(); for (Cosa c : p.cosas) { if (c == h.c || c.muerta) continue; if (c.panel == null && arde(c) == 0) continue; float[] o = c.b.caja(); if (o[0] > b[3] + 1.2f || o[3] < b[0] - 1.2f || o[1] > b[4] + 1.9f || o[4] < b[1] - .5f || o[2] > b[5] + 1.2f || o[5] < b[2] - 1.2f) continue; (c.panel != null ? h.muros : h.cosas).add(c); }
    }

    /** Takes away what has burnt out and paints the rest as black as it is. */
    private void rehaz(final Hoja h) {
        final Cosa c = h.c; final Panel a = h.a; h.sucia = false; h.vista = t + .45f + .012f * vivas; if (a.negro == null) a.negro = new byte[a.cel.length]; p.rep.cambia(c);
        for (int k = 0; k < a.cel.length; k++) { if (a.cel[k] == 0) continue; int z = h.zona(a.cx(k), a.cy(k)), n = Math.min(100, a.negro[k]); float e = h.edad[z], D = h.dura[z]; if (e >= 0) n = e < D * .16f ? Math.max(n, 35) : e < D * .38f ? Math.max(n, 82) : 127; else if (h.prende == 0) n = Math.max(n, (int) (h.calor[z] * 4) * 20); else if (e == -2 && n > 0) n = 100; a.negro[k] = (byte) n; }
        if (!h.fuera.isEmpty()) {
            final int[] z = new int[h.fuera.size()]; for (int i = 0; i < z.length; i++) z[i] = h.fuera.get(i); h.fuera.clear(); final float mx = h.ax * .5f + .02f, my = h.ay * .5f + .02f;
            p.rot.consume(c, new Panel.Forma() { @Override public float d(float x, float y) { float d = 9; for (int k : z) { float dx = Math.abs(x - h.zx(k)) - mx, dy = Math.abs(y - h.zy(k)) - my; d = Math.min(d, dx > 0 && dy > 0 ? (float) Math.hypot(dx, dy) : Math.max(dx, dy)); } return d; } }); h.cuenta(); if (h.mia && p.az.nextInt(3) == 0) p.esp.suma("incendio", "", 0, c.b.pos(v)); return;
        }
        p.rot.pinta(c);
    }
    /** A piece of a burning wall goes on burning. */
    void hereda(Cosa de, Cosa c) { Hoja o = de.hoja; if (o == null || c.panel == null) return; Hoja h = c.hoja = new Hoja(c); for (int z = 0; z < h.edad.length; z++) { h.calor[z] = o.calor[z]; h.dura[z] = o.dura[z]; if (h.n[z] > 0) { h.edad[z] = o.edad[z] == -2 ? -1 : o.edad[z]; if (o.edad[z] == -2) h.calor[z] = -9; if (h.edad[z] >= 0) h.vivas++; } } h.mia = o.mia; if (h.vivas > 0) hojas.add(h); }
    /** A board that comes from there: how black, and whether it still burns. */
    void tabla(Cosa de, Panel a, int celda, Cosa t) { if (a.negro == null) return; float k = 1 - .9f * Math.min(100, a.negro[celda]) * .01f; for (Trozo x : t.t) { x.r *= k; x.g *= k; x.b *= k; } Hoja h = de.hoja; if (h != null && h.edad[h.zona(a.cx(celda), a.cy(celda))] >= 0 && arden.size() < 14) { t.calor = 1; tuesta(t, .1f, h.mia); } }

    /** A prop on fire. False when it is over. */
    private boolean cosa(Cosa c, float dt) {
        if (c.muerta || c.fuego <= 0) return false; float a = c.fuego; c.fuego -= dt; float[] b = c.b.caja(); if (!aire(c.b.px, c.b.py + .1f, c.b.pz)) { c.fuego = 0; c.calor = -2.5f; vapor(c.b.px, c.b.py, c.b.pz); return false; }
        float F = c.fuego0, sx = b[3] - b[0], sy = b[4] - b[1], sz = b[5] - b[2], g = V.clamp((sx + sy + sz) / 3, .2f, 1.3f); if (a > F * .55f && c.fuego <= F * .55f) tizna(c, .22f);
        float ritmo = c.escombro ? 4 : 5 + 5 * g; if ((int) (a * ritmo) != (int) (c.fuego * ritmo)) {
            float k = Math.min(1, .35f + (F - c.fuego) * .5f) * Math.min(1, c.fuego * .8f + .2f), x = b[0] + sx * (.15f + .7f * az()), y = b[1] + sy * (.25f + .65f * az()), z = b[2] + sz * (.15f + .7f * az()); if (!c.escombro && Math.max(sx, Math.max(sy, sz)) > 1.7f && !c.t.isEmpty()) { Trozo q = c.t.get(c.id.equals("poste") && az() < .4f ? 0 : p.az.nextInt(c.t.size())); q.q.rot(q.sx * (az() * 1.6f - .8f), q.sy * (az() * 1.7f - .85f), q.sz * (az() * 1.6f - .8f), v); c.b.toWorld(q.x + v.x, q.y + v.y, q.z + v.z, v); x = v.x; y = v.y; z = v.z; } p.fx.llama(x, y - .05f, z, (c.escombro ? .30f : .42f + .5f * g) * k); if (p.az.nextInt(c.escombro ? 6 : 3) == 0) foco(x, y + .15f, z, .75f + .35f * g, .20f * k, c.culpaFuego);
        }
        if (c.fuego > 0) return true; if (c.culpaFuego) c.culpa = Math.max(c.culpa, .5f);
        if (c.escombro) { c.vida = Math.min(c.vida, .59f); return false; } if (c.id.equals("adorno")) { tizna(c, .5f); p.rot.suelta(c); } else if (c.id.equals("poste")) { c.calor = -99; if (c.aguante > 0) { c.b.toWorld(0, c.t.get(0).sy * (az() * .9f - .7f), 0, v); p.romper(c, v.x, v.y, v.z, 1.2f); } } else if (!c.fijo || c.aguante > 0) p.romper(c, c.b.px, c.b.py, c.b.pz, 1.2f); return false;
    }
    /** Darkens a prop for good. */
    private void tizna(Cosa c, float k) { p.rep.cambia(c); for (Trozo x : c.t) if (!x.glass) { x.r *= k; x.g *= k; x.b *= k; x.glow = 0; x.gloss = 0; } }
    /** For the tests. */
    int zonas() { return vivas; }
    float quemado() { float s = 0; for (Cosa c : p.cosas) if (c.panel != null && c.panel.negro != null) for (int k = 0; k < c.panel.cel.length; k++) if (c.panel.cel[k] != 0 && c.panel.negro[k] > 60) s += c.panel.area(k); return s; }
}
