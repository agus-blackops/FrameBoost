package juego;

import java.util.ArrayList;
import wallop.gfx.Piel;
import wallop.gfx.Renderer;
import wallop.math.Q;
import wallop.math.V;

/** Remembers the last seconds of the take so that they can be seen again from other cameras. */
public final class Repeticion {
    static final float PASO = 1 / 30f, MAX = 22f; private static final int CAP = 660;

    /** Path of a prop: time, position, rotation. */
    public static final class Pista { Cosa c; float[] d = new float[64]; int n, ini; float nace, muere = 1e9f, ult = -9; }
    /** Path of a person: bones and face. */
    public static final class PistaA { Actor a; final float[] fin = new float[16]; float[][] m = new float[CAP][]; float[] t = new float[CAP]; int n; }
    private final ArrayList<Pista> pistas = new ArrayList<>(); private final ArrayList<PistaA> gente = new ArrayList<>(); private final ArrayList<float[]> efectos = new ArrayList<>();
    public float reloj; private float ac; public boolean graba = true;
    public final ArrayList<float[]> centro = new ArrayList<>();          // time and where the star was

    public void limpia(Plato p) { pistas.clear(); gente.clear(); efectos.clear(); centro.clear(); reloj = 0; ac = 0; viendo = false; for (Cosa c : p.cosas) c.pista = null; for (Actor a : p.actores) a.pista = null; p.fx.registro = new ArrayList<>(); }

    void graba(Plato p, float dt) {
        if (!graba) { if (p.fx.registro != null) p.fx.registro.clear(); return; }
        reloj += dt; ac += dt; if (p.fx.registro != null && !p.fx.registro.isEmpty()) { for (float[] e : p.fx.registro) { float[] x = new float[e.length + 1]; x[0] = reloj; System.arraycopy(e, 0, x, 1, e.length); efectos.add(x); } p.fx.registro.clear(); while (!efectos.isEmpty() && efectos.get(0)[0] < reloj - MAX) efectos.remove(0); }
        if (ac < PASO) return; ac -= PASO;
        for (int i = 0; i < p.cosas.size(); i++) {
            Cosa c = p.cosas.get(i); if (c.muerta) continue; Pista q = c.pista;
            if (q == null) { q = c.pista = new Pista(); q.c = c; q.nace = reloj <= .1f ? -1 : reloj - dt; pistas.add(q); muestra(q, c, reloj); continue; }
            if (c.b.asleep || c.b.type == 0) continue; if (reloj - q.ult > PASO * 3) copia(q, reloj - PASO); muestra(q, c, reloj);
        }
        for (Actor a : p.actores) { PistaA q = a.pista; if (q == null) { q = a.pista = new PistaA(); q.a = a; gente.add(q); } int k = q.n++ % CAP; float[] m = q.m[k]; if (m == null) m = q.m[k] = new float[204]; System.arraycopy(a.dib.bones, 0, m, 0, 180); System.arraycopy(a.dib.face, 0, m, 180, 8); System.arraycopy(a.dib.dmg, 0, m, 188, 16); q.t[k] = reloj; }
        if (p.yo != null) { V c = p.yo.centro(new V()); centro.add(new float[]{reloj, c.x, c.y, c.z}); if (centro.size() > CAP) centro.remove(0); }
        if (pistas.size() > 900) for (int i = 0; i < pistas.size(); i++) if (pistas.get(i).muere < reloj - MAX) { pistas.remove(i--); }
    }
    private void muestra(Pista q, Cosa c, float t) { float[] d = hueco(q); int o = (q.n - 1) % CAP * 8; d[o] = t; d[o + 1] = c.b.px; d[o + 2] = c.b.py; d[o + 3] = c.b.pz; d[o + 4] = c.b.qx; d[o + 5] = c.b.qy; d[o + 6] = c.b.qz; d[o + 7] = c.b.qw; q.ult = t; }
    private void copia(Pista q, float t) { int p = (q.n - 1) % CAP * 8; float[] v = java.util.Arrays.copyOfRange(q.d, p, p + 8); float[] d = hueco(q); int o = (q.n - 1) % CAP * 8; System.arraycopy(v, 0, d, o, 8); d[o] = t; q.ult = t; }
    private float[] hueco(Pista q) { q.n++; int need = Math.min(q.n, CAP) * 8; if (need > q.d.length) q.d = java.util.Arrays.copyOf(q.d, Math.min(CAP * 8, q.d.length * 2)); return q.d; }

    public float desde() { return Math.max(0, reloj - MAX + 1); }
    public V donde(float t, V o) { if (centro.isEmpty()) return o.set(0, 1, 0); int i = 0; while (i + 1 < centro.size() && centro.get(i + 1)[0] < t) i++; float[] a = centro.get(i), b = centro.get(Math.min(i + 1, centro.size() - 1)); float k = b[0] > a[0] ? V.clamp((t - a[0]) / (b[0] - a[0]), 0, 1) : 0; return o.set(a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k, a[3] + (b[3] - a[3]) * k); }

    private float ultEf = -1; private boolean viendo;
    public void empieza(Plato p, float t) { ultEf = t; p.fx.clear(); if (!viendo) for (PistaA q : gente) System.arraycopy(q.a.dib.dmg, 0, q.fin, 0, 16); viendo = true; }
    /** Everybody gets back the dirt and bruises of now. */
    public void acaba() { if (viendo) for (PistaA q : gente) System.arraycopy(q.fin, 0, q.a.dib.dmg, 0, 16); viendo = false; }
    /** Draws the take as it was at time t (after repeating the effects since the last call). */
    public void dibuja(Plato p, float t, Renderer r) {
        ArrayList<float[]> reg = p.fx.registro; p.fx.registro = null; for (float[] e : efectos) if (e[0] > ultEf && e[0] <= t) p.fx.repite(e, 1); p.fx.registro = reg; ultEf = t;
        r.statics = p.fijo; r.env = p.env; r.begin(); V a = new V(); Q qa = new Q(), qb = new Q();
        for (Pista q : pistas) {
            if (t < q.nace || t > q.muere || q.n == 0) continue; int n = Math.min(q.n, CAP), lo = 0, hi = n - 1, base = q.n > CAP ? q.n % CAP : 0;
            while (lo < hi) { int m = (lo + hi + 1) / 2; if (q.d[(base + m) % CAP * 8] <= t) lo = m; else hi = m - 1; }
            int o = (base + lo) % CAP * 8, e = (base + Math.min(lo + 1, n - 1)) % CAP * 8; float[] d = q.d; float k = d[e] > d[o] ? V.clamp((t - d[o]) / (d[e] - d[o]), 0, 1) : 0;
            a.set(d[o + 1] + (d[e + 1] - d[o + 1]) * k, d[o + 2] + (d[e + 2] - d[o + 2]) * k, d[o + 3] + (d[e + 3] - d[o + 3]) * k); qa.set(d[o + 4], d[o + 5], d[o + 6], d[o + 7]); qb.set(d[e + 4], d[e + 5], d[e + 6], d[e + 7]); qa.nlerp(qb, k); q.c.draw(r.dyn, r.glass, a, qa); if (q.c.luzRadio > 0) r.light(a.x, a.y + q.c.luzY, a.z, q.c.luzRadio, q.c.luzR, q.c.luzG, q.c.luzB);
        }
        for (PistaA q : gente) {
            int n = Math.min(q.n, CAP), lo = 0, hi = n - 1, base = q.n > CAP ? q.n % CAP : 0; if (n == 0) continue; while (lo < hi) { int m = (lo + hi + 1) / 2; if (q.t[(base + m) % CAP] <= t) lo = m; else hi = m - 1; }
            int i = (base + lo) % CAP, j = (base + Math.min(lo + 1, n - 1)) % CAP; float k = q.t[j] > q.t[i] ? V.clamp((t - q.t[i]) / (q.t[j] - q.t[i]), 0, 1) : 0; Piel.Dibujo b = q.a.dib; for (int c = 0; c < 180; c++) b.bones[c] = q.m[i][c] + (q.m[j][c] - q.m[i][c]) * k; for (int c = 0; c < 8; c++) b.face[c] = q.m[i][180 + c]; System.arraycopy(q.m[i], 188, b.dmg, 0, 16); float[] m = b.bones; b.x = m[1] * .95f + m[3]; b.y = m[5] * .95f + m[7]; b.z = m[9] * .95f + m[11]; r.chars.add(b);
        }
        for (Plato.Vivo v : p.vivos) v.dibuja(r.dyn, r.glass); p.luces();
    }
}
