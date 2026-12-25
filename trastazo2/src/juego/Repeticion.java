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
    public static final class Pista { Cosa c; Trozo[] foto; boolean[] sin; float[] d = new float[64]; int n, ini; float nace, muere = 1e9f, ult = -9; }
    /** Path of a person: bones and face. */
    public static final class PistaA { Actor a; Piel.Dibujo dib; Cortes.Miembro m1; float muere = 1e9f; final float[] fin = new float[16]; float[][] m = new float[CAP][]; float[] t = new float[CAP]; int n; }
    private final ArrayList<Pista> pistas = new ArrayList<>(); private final ArrayList<PistaA> gente = new ArrayList<>(); private final ArrayList<float[]> efectos = new ArrayList<>();
    public float reloj; private float ac; public boolean graba = true;
    public final ArrayList<float[]> centro = new ArrayList<>();          // time and where the star was

    public void limpia(Plato p) { pistas.clear(); gente.clear(); efectos.clear(); centro.clear(); reloj = 0; ac = 0; viendo = false; ruidos.clear(); mejores.clear(); picoT = -1; picoV = 0; for (Cosa c : p.cosas) c.pista = null; for (Actor a : p.actores) a.pista = null; p.fx.registro = new ArrayList<>(); }

    // ---------------------------------------------------------------------- the good bits, for the film ----

    /** Whether the best moments of this take are being kept (only when there is a script). */
    public boolean monta; private float picoT = -1; private int picoV; final ArrayList<Toma.Corte> mejores = new ArrayList<>(); private final ArrayList<Toma.Ruido> ruidos = new ArrayList<>();
    static final float ANTES = 4.4f, LUEGO = 2.6f;
    void ruido(String s, V p, float vol, float tono) { if (!graba || !monta) return; Toma.Ruido r = new Toma.Ruido(); r.t = reloj; r.s = s; r.vol = vol; r.tono = tono; if (p != null) { r.lugar = true; r.x = p.x; r.y = p.y; r.z = p.z; } ruidos.add(r); }
    /** Something worth v has just happened. */
    void pico(float v) { if (graba && monta && v > picoV) { picoV = (int) v; picoT = reloj; } }
    /** Seconds that are missing after the last good moment. */
    float falta() { return picoT < 0 ? 0 : Math.max(0, LUEGO - (reloj - picoT)); }
    private void cierra(Plato p) {
        float a = Math.max(0, picoT - ANTES), b = Math.min(reloj, picoT + LUEGO), t = picoT; int v = picoV; picoT = -1; picoV = 0;
        for (int i = mejores.size() - 1; i >= 0; i--) { Toma.Corte c = mejores.get(i); float fin = c.cuando + c.dur; if (a > fin - .3f || b < c.cuando + .3f) continue; if (v > c.valor) mejores.remove(i); else if (t - fin > 1.4f) a = fin; else return; }
        Toma.Corte peor = null; if (mejores.size() >= 2) { for (Toma.Corte c : mejores) if (peor == null || c.valor < peor.valor) peor = c; if (v <= peor.valor) return; mejores.remove(peor); } Toma.Corte c = corta(p, a, b, t); c.valor = v; mejores.add(c);
    }
    /** The best moments of the take that has just finished, in order. */
    ArrayList<Toma.Corte> acabada(Plato p) {
        if (picoT >= 0) cierra(p); if (mejores.isEmpty() && reloj > .5f) mejores.add(corta(p, Math.max(0, reloj - 6), reloj, Math.max(0, reloj - 2)));
        java.util.Collections.sort(mejores, new java.util.Comparator<Toma.Corte>() { @Override public int compare(Toma.Corte a, Toma.Corte b) { return Float.compare(a.cuando, b.cuando); } }); monta = false; return new ArrayList<>(mejores);
    }
    /** Copies what happened between a and b so that it can live on its own. */
    private Toma.Corte corta(Plato p, float a, float b, float pico) {
        Toma.Corte k = new Toma.Corte(); k.dur = b - a; k.pico = pico - a; k.cuando = a; java.util.IdentityHashMap<Object, Toma.Modelo> mod = new java.util.IdentityHashMap<>();
        ArrayList<float[]> ce = new ArrayList<>(); for (float[] c : centro) if (c[0] > a - .05f && c[0] < b + .05f) ce.add(new float[]{c[0] - a, c[1], c[2], c[3]}); k.centro = ce.toArray(new float[0][]);
        for (Pista q : pistas) {
            if (q.n == 0 || q.nace > b || q.muere < a) continue; int n = Math.min(q.n, CAP), base = q.n > CAP ? q.n % CAP : 0, i0 = 0, i1 = n - 1; while (i0 + 1 < n && q.d[(base + i0 + 1) % CAP * 8] <= a) i0++; while (i1 > i0 && q.d[(base + i1 - 1) % CAP * 8] >= b) i1--;
            Toma.Objeto o = new Toma.Objeto(); o.nace = q.nace <= a ? -1 : q.nace - a; o.muere = q.muere >= b ? 1e6f : q.muere - a; o.n = i1 - i0 + 1; o.d = new float[o.n * 8]; for (int i = 0; i < o.n; i++) { System.arraycopy(q.d, (base + i0 + i) % CAP * 8, o.d, i * 8, 8); o.d[i * 8] = Math.max(-9, o.d[i * 8] - a); }
            Object cual = q.foto != null ? q.foto : q.c; Toma.Modelo m = mod.get(cual); if (m == null) { m = new Toma.Modelo(); Cosa c = q.c; m.t = q.foto != null ? q.foto : copia(c.t); m.muro = c.panel != null && c.fijo || c.cuelga != null && c.fijo; if (c.luzRadio > 0) m.luz = new float[]{c.luzR, c.luzG, c.luzB, c.luzRadio, c.luzY}; if (c.canon != null) { m.tubo = copia(c.tubo); m.ty = c.canon.yaw; m.tp = c.canon.pitch; } if (c.coche != null) { boolean[] sin = q.foto != null ? q.sin : c.coche.falta; m.radio = c.coche.radius; m.rueda = c.rueda.clone(); m.llanta = c.llanta.clone(); m.at = new float[c.coche.n * 3]; for (int i = 0; i < c.coche.n; i++) { if (sin[i]) continue; int j = m.ruedas++ * 3; m.at[j] = c.coche.at[i].x; m.at[j + 1] = c.coche.at[i].y - c.susp[i]; m.at[j + 2] = c.coche.at[i].z; } m.at = java.util.Arrays.copyOf(m.at, m.ruedas * 3); } mod.put(cual, m); }
            o.m = m; Toma.rueda(o); k.objetos.add(o);
        }
        V s = new V(); int cerca = 0; for (int paso = 0; paso < 2; paso++) for (PistaA q : gente) {
            int n = Math.min(q.n, CAP), base = q.n > CAP ? q.n % CAP : 0; if (n == 0 || q.a == null) continue; boolean yo = q.a == p.yo; if (yo != (paso == 0)) continue; ArrayList<Integer> f = new ArrayList<>(); float lejos = 1e9f;
            for (int i = 0; i < n; i++) { int h = (base + i) % CAP; float t = q.t[h]; if (t < a - .04f || t > b + .04f) continue; f.add(h); float[] m = q.m[h]; k.donde(t - a, s); float x = m[1] * .95f + m[3] - s.x, z = m[9] * .95f + m[11] - s.z; lejos = Math.min(lejos, x * x + z * z); }
            if (f.isEmpty() || !yo && (lejos > 45 * 45 || cerca >= 18)) continue; if (!yo) cerca++; int salto = yo || lejos < 36 ? 1 : 2; ArrayList<Integer> g = new ArrayList<>(); for (int i = 0; i < f.size(); i++) if (i % salto == 0 || i == f.size() - 1) g.add(f.get(i));
            Toma.Persona o = new Toma.Persona(); o.estrella = yo; Piel.Dibujo d = q.a.dib; o.piel = new String[1 + (d.extra == null ? 0 : d.extra.length)]; o.piel[0] = d.piel.name; for (int i = 1; i < o.piel.length; i++) o.piel[i] = d.extra[i - 1].name; o.pal = d.pal.clone(); o.dibujo = (int) d.pattern; o.t = new float[g.size()]; o.m = new float[g.size()][]; for (int i = 0; i < o.t.length; i++) { o.t[i] = q.t[g.get(i)] - a; o.m[i] = q.m[g.get(i)].clone(); } k.gente.add(o);
        }
        for (float[] e : efectos) if (e[0] >= a && e[0] <= b) { float[] x = e.clone(); x[0] -= a; k.efectos.add(x); } for (Toma.Ruido e : ruidos) if (e.t >= a && e.t <= b) { Toma.Ruido x = new Toma.Ruido(); x.t = e.t - a; x.s = e.s; x.x = e.x; x.y = e.y; x.z = e.z; x.vol = e.vol; x.tono = e.tono; x.lugar = e.lugar; k.ruidos.add(x); } return k;
    }
    private static Trozo[] copia(ArrayList<Trozo> t) { Trozo[] o = new Trozo[t.size()]; for (int i = 0; i < o.length; i++) o[i] = t.get(i).copy(); return o; }

    void graba(Plato p, float dt) {
        if (!graba) { if (p.fx.registro != null) p.fx.registro.clear(); return; }
        reloj += dt; ac += dt; if (p.fx.registro != null && !p.fx.registro.isEmpty()) { for (float[] e : p.fx.registro) { float[] x = new float[e.length + 1]; x[0] = reloj; System.arraycopy(e, 0, x, 1, e.length); efectos.add(x); } p.fx.registro.clear(); while (!efectos.isEmpty() && efectos.get(0)[0] < reloj - MAX) efectos.remove(0); }
        if (ac < PASO) return; ac -= PASO;
        for (int i = 0; i < p.cosas.size(); i++) {
            Cosa c = p.cosas.get(i); if (c.muerta) continue; Pista q = c.pista;
            if (q == null) { q = c.pista = new Pista(); q.c = c; q.nace = reloj <= .1f ? -1 : reloj - dt; pistas.add(q); muestra(q, c, reloj); continue; }
            if (c.b.asleep || c.b.type == 0) continue; if (reloj - q.ult > PASO * 3) copia(q, reloj - PASO); muestra(q, c, reloj);
        }
        for (Actor a : p.actores) { PistaA q = a.pista; if (q == null) { q = a.pista = new PistaA(); q.a = a; q.dib = a.dib; gente.add(q); } muestra(q); }
        for (Cortes.Miembro x : p.cortes.sueltos) { PistaA q = x.pista; if (q == null) { q = x.pista = new PistaA(); q.m1 = x; q.dib = x.dib; gente.add(q); } if (!x.hecho || q.n == 0) muestra(q); }
        if (gente.size() > p.actores.size() + 3) for (int i = gente.size() - 1; i >= 0; i--) { PistaA q = gente.get(i); if (q.a == null ? q.muere < reloj - MAX : q.t[(q.n - 1) % CAP] < reloj - MAX) { if (q.a != null) q.a.pista = null; gente.remove(i); } }
        if (p.yo != null) { V c = p.yo.centro(new V()); centro.add(new float[]{reloj, c.x, c.y, c.z}); if (centro.size() > CAP) centro.remove(0); }
        if (picoT >= 0 && reloj - picoT >= LUEGO) cierra(p); while (!ruidos.isEmpty() && ruidos.get(0).t < reloj - MAX) ruidos.remove(0);
        if (pistas.size() > 900) for (int i = 0; i < pistas.size(); i++) if (pistas.get(i).muere < reloj - MAX) { pistas.remove(i--); }
    }
    private void muestra(PistaA q) { int k = q.n++ % CAP; float[] m = q.m[k]; if (m == null) m = q.m[k] = new float[204]; System.arraycopy(q.dib.bones, 0, m, 0, 180); System.arraycopy(q.dib.face, 0, m, 180, 8); System.arraycopy(q.dib.dmg, 0, m, 188, 16); q.t[k] = reloj; }
    /** It is about to look different: what has been recorded keeps the look it had. */
    void cambia(Cosa c) { Pista q = c.pista; if (q == null || !graba) return; muestra(q, c, reloj); q.foto = copia(c.t); q.sin = c.coche == null ? null : c.coche.falta.clone(); q.muere = reloj; Pista n = c.pista = new Pista(); n.c = c; n.nace = reloj; pistas.add(n); muestra(n, c, reloj); }
    private void muestra(Pista q, Cosa c, float t) { float[] d = hueco(q); int o = (q.n - 1) % CAP * 8; d[o] = t; d[o + 1] = c.b.px; d[o + 2] = c.b.py; d[o + 3] = c.b.pz; d[o + 4] = c.b.qx; d[o + 5] = c.b.qy; d[o + 6] = c.b.qz; d[o + 7] = c.b.qw; q.ult = t; }
    private void copia(Pista q, float t) { int p = (q.n - 1) % CAP * 8; float[] v = java.util.Arrays.copyOfRange(q.d, p, p + 8); float[] d = hueco(q); int o = (q.n - 1) % CAP * 8; System.arraycopy(v, 0, d, o, 8); d[o] = t; q.ult = t; }
    private float[] hueco(Pista q) { q.n++; int need = Math.min(q.n, CAP) * 8; if (need > q.d.length) q.d = java.util.Arrays.copyOf(q.d, Math.min(CAP * 8, q.d.length * 2)); return q.d; }

    public float desde() { return Math.max(0, reloj - MAX + 1); }
    public V donde(float t, V o) { if (centro.isEmpty()) return o.set(0, 1, 0); int i = 0; while (i + 1 < centro.size() && centro.get(i + 1)[0] < t) i++; float[] a = centro.get(i), b = centro.get(Math.min(i + 1, centro.size() - 1)); float k = b[0] > a[0] ? V.clamp((t - a[0]) / (b[0] - a[0]), 0, 1) : 0; return o.set(a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k, a[3] + (b[3] - a[3]) * k); }

    private float ultEf = -1; private boolean viendo;
    public void empieza(Plato p, float t) { ultEf = t; p.fx.clear(); if (!viendo) for (PistaA q : gente) System.arraycopy(q.dib.dmg, 0, q.fin, 0, 16); viendo = true; }
    /** Everybody gets back the dirt and bruises of now. */
    public void acaba() { if (viendo) for (PistaA q : gente) { System.arraycopy(q.fin, 0, q.dib.dmg, 0, 16); if (q.m1 != null) q.m1.hecho = false; } viendo = false; }
    /** Draws the take as it was at time t (after repeating the effects since the last call). */
    public void dibuja(Plato p, float t, Renderer r) {
        ArrayList<float[]> reg = p.fx.registro; p.fx.registro = null; for (float[] e : efectos) if (e[0] > ultEf && e[0] <= t) p.fx.repite(e, 1); p.fx.registro = reg; ultEf = t;
        r.statics = p.fijo; r.env = p.env; r.begin(); V a = new V(); Q qa = new Q(), qb = new Q();
        for (Pista q : pistas) {
            if (t < q.nace || t > q.muere || q.n == 0) continue; int n = Math.min(q.n, CAP), lo = 0, hi = n - 1, base = q.n > CAP ? q.n % CAP : 0;
            while (lo < hi) { int m = (lo + hi + 1) / 2; if (q.d[(base + m) % CAP * 8] <= t) lo = m; else hi = m - 1; }
            int o = (base + lo) % CAP * 8, e = (base + Math.min(lo + 1, n - 1)) % CAP * 8; float[] d = q.d; float k = d[e] > d[o] ? V.clamp((t - d[o]) / (d[e] - d[o]), 0, 1) : 0;
            a.set(d[o + 1] + (d[e + 1] - d[o + 1]) * k, d[o + 2] + (d[e + 2] - d[o + 2]) * k, d[o + 3] + (d[e + 3] - d[o + 3]) * k); qa.set(d[o + 4], d[o + 5], d[o + 6], d[o + 7]); qb.set(d[e + 4], d[e + 5], d[e + 6], d[e + 7]); qa.nlerp(qb, k); if (q.c.tapada(r.cam.pos, a.x, a.z)) continue; if (q.foto != null) q.c.draw(r.dyn, r.glass, a, qa, q.foto, q.sin); else q.c.draw(r.dyn, r.glass, a, qa); if (q.c.luzRadio > 0) r.light(a.x, a.y + q.c.luzY, a.z, q.c.luzRadio, q.c.luzR, q.c.luzG, q.c.luzB);
        }
        for (PistaA q : gente) {
            if (q.n == 0 || (q.a == null ? t > q.muere : t > q.t[(q.n - 1) % CAP] + .1f && q.a != p.yo) || t < q.t[q.n > CAP ? q.n % CAP : 0] - .1f && q.a != p.yo) continue; int n = Math.min(q.n, CAP), lo = 0, hi = n - 1, base = q.n > CAP ? q.n % CAP : 0; if (n == 0) continue; while (lo < hi) { int m = (lo + hi + 1) / 2; if (q.t[(base + m) % CAP] <= t) lo = m; else hi = m - 1; }
            int i = (base + lo) % CAP, j = (base + Math.min(lo + 1, n - 1)) % CAP; float k = q.t[j] > q.t[i] ? V.clamp((t - q.t[i]) / (q.t[j] - q.t[i]), 0, 1) : 0; Piel.Dibujo b = q.dib; for (int c = 0; c < 180; c++) b.bones[c] = q.m[i][c] + (q.m[j][c] - q.m[i][c]) * k; for (int c = 0; c < 8; c++) b.face[c] = q.m[i][180 + c]; System.arraycopy(q.m[i], 188, b.dmg, 0, 16); float[] m = b.bones; b.x = m[1] * .95f + m[3]; b.y = m[5] * .95f + m[7]; b.z = m[9] * .95f + m[11]; r.chars.add(b); if (p.gore) Cortes.munones(b, r.dyn, r.cam.pos);
        }
        if (p.gore) p.cortes.repite(t);
        for (Plato.Vivo v : p.vivos) v.dibuja(r.dyn, r.glass); p.luces();
    }
}
