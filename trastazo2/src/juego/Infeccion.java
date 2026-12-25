package juego;

import static wallop.gfx.Mallas.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;
import wallop.anim.Esq;
import wallop.gfx.Chispas;
import wallop.gfx.Lote;
import wallop.gfx.Mat;
import wallop.math.Q;
import wallop.math.V;
import wallop.phys.World;

/** A pretend plague. Zombies look for healthy people and bite them; people run away or fight back; a good blow or the antidote cures anybody.
 *  With gore on they come apart: the antidote still puts them back together, but whoever is beaten with something missing is gone for good.
 *  Only those near the camera are real people: the rest live in the list, move over a map of squares one metre wide and are drawn with a handful of pieces. */
public final class Infeccion {
    static final int SANO = 0, INCUBA = 1, ZOMBI = 2; private static final float AGUANTE = 4.2f;
    /** Somebody who lives here, whether or not there is a person on the set for them. */
    static final class Vecino {
        String tipo; int semilla, estado, fuera; boolean muerto; float x, z, xa, za, yaw, fase, casaX, casaZ, radio = 8, destX, destZ, espera, reloj, fuelle = AGUANTE, vel, ko, piensa, gime; boolean corre, fijo, mia, bravo; Figurante a; float[] pal; Object presa;
        boolean mala() { return estado == ZOMBI; }
    }
    /** Steps that are missing to get to somebody, for every square; worked out a little at a time. */
    private final class Campo { short[] d = new short[N * N], q = new short[N * N]; int ini, fin; final int max; boolean vale, vacio; Campo(int m) { max = m; } }

    final Plato p; final ArrayList<Vecino> todos = new ArrayList<>(); private final Random az = new Random(31);
    int N; private float L; private byte[] paso; private float[] piso; private int[] cola; private Campo aSanos, aMalos, turno; private int tic;
    int sanos, malos, incuban, curados, mordidos, rematados, censo; public float contagio; public boolean yoZombi; private float tMorder, tCampo;
    /** Whether there is a plague with waves, which one it is, and the best that has been done. */
    public boolean oleadas; public int oleada, record; int fase; float tFase; String cartel = "", debajo = ""; float tCartel;
    private final ArrayList<float[]> nubes = new ArrayList<>(), botes = new ArrayList<>();

    Infeccion(Plato p) { this.p = p; }

    // ---------------------------------------------------------------------------- who is who ----

    /** Somebody who is already on the set. */
    Vecino adopta(Figurante f) { for (Vecino v : todos) if (v.a == f) return v; Vecino v = new Vecino(); v.tipo = f.tipo; v.a = f; v.pal = f.dib.pal; v.x = v.xa = v.casaX = f.pos.x; v.z = v.za = v.casaZ = f.pos.z; v.radio = f.radio; v.fijo = true; v.vel = p.abierto ? 1.6f + az.nextFloat() * .7f : 2.2f + az.nextFloat() * .8f; v.bravo = f.ficha.valiente && az.nextFloat() < .55f; f.vecino = v; todos.add(v); return v; }
    /** Everybody there is, from now on. */
    void adoptaTodos() { for (Actor a : p.actores) if (a instanceof Figurante) adopta((Figurante) a); }
    private void puebla(Valle.Barrio[] bs) { int k = 0; for (Valle.Barrio b : bs) for (int i = 0; i < b.n; i++) nace(b, b.tipos[i % b.tipos.length], 1000 + k++ * 7); }
    private void nace(Valle.Barrio b, String tipo, int semilla) { Vecino v = new Vecino(); v.tipo = tipo; v.semilla = semilla; v.radio = b.r * .6f; v.vel = 1.6f + az.nextFloat() * .7f; float[] q = sitio(b.x, b.z, b.r); v.x = v.xa = v.casaX = q[0]; v.z = v.za = v.casaZ = q[1]; v.espera = az.nextFloat() * 5; v.yaw = az.nextFloat() * 6; v.pal = Reparto.ficha(v.tipo).color(new Random(v.semilla)); v.bravo = Reparto.ficha(v.tipo).valiente && az.nextFloat() < .7f; todos.add(v); }
    /** New neighbours for those who will not come back, away from the camera. */
    private void repuebla() { int k = 0; while (todos.size() < censo && k++ < 200) { Valle.Barrio b = Valle.BARRIOS[az.nextInt(Valle.BARRIOS.length)]; if (Math.hypot(b.x - p.yo.pos.x, b.z - p.yo.pos.z) < b.r + 55) continue; nace(b, b.tipos[az.nextInt(b.tipos.length)], 5000 + az.nextInt(90000)); } }
    /** Gore has just been switched off: everybody in one piece. */
    void cose() { for (Vecino v : todos) { v.fuera = 0; if (v.a != null) v.a.recompone(); } }
    /** In pieces for good. */
    private void remata(Vecino v, boolean mia) {
        v.muerto = true; rematados++; Figurante a = v.a; if (a == null) return; a.ko = true; a.vecino = null; v.a = null; p.cortes.cadaver(a); if (mia) p.esp.suma("rematados", "¡Rematado!", 60, a.centro(new V()));
    }
    private float[] sitio(float x, float z, float r) { for (int i = 0; i < 40; i++) { double a = az.nextFloat() * 6.283; float d = r * (float) Math.sqrt(az.nextFloat()), X = x + (float) Math.cos(a) * d, Z = z + (float) Math.sin(a) * d; if (cabe(X, Z)) return new float[]{X, Z}; } return new float[]{x, z}; }
    /** The people of the valley. */
    void pueblo() { plano(); puebla(Valle.BARRIOS); for (Cosa c : p.cosas) if (c.id.equals("antidoto")) botes.add(new float[]{c.b.px, c.b.py, c.b.pz}); censo = todos.size(); cuenta(); }

    boolean activa() { return malos + incuban > 0 || yoZombi; }
    static boolean infectable(Actor a) { return a.pl.inf != null && a.pl.inf.activa(); }

    /** Bitten: a few seconds of bad stomach and then up again, as one of them. */
    void infecta(Vecino v, float seg) {
        if (v == null || v.estado != SANO) return; v.estado = INCUBA; v.reloj = seg; mordidos++; p.esp.mas("contagiados", 1); if (v.a != null) { v.a.pone("dolor", seg); v.a.miedo = 0; v.a.grito = .8f; p.son("grito", v.a.pos, .7f, v.a.voz); } cuenta();
    }
    private void convierte(Vecino v) { v.estado = ZOMBI; v.reloj = 0; v.presa = null; v.mia = false; if (v.a != null) { v.a.zom = true; v.a.vida = 22; v.a.ko = false; v.a.enemigo = false; v.a.miedo = 0; v.a.pone("quieto", 0); p.son("grunido", v.a.pos, .9f, v.a.voz * (.85f + az.nextFloat() * .2f)); } cuenta(); }
    /** Straight away, without waiting. */
    void hazZombi(Vecino v) { v.estado = SANO; convierte(v); if (v.a != null) v.a.zombi = 1; }
    void cura(Vecino v, boolean mia) {
        if (v.estado == SANO || v.muerto || v.a != null && (v.a.fuera >> Esq.CABEZA & 1) != 0) return; v.fuera = 0; if (v.a != null) v.a.recompone(); v.estado = SANO; v.reloj = 45; v.fuelle = AGUANTE; v.ko = 0; v.presa = null; v.espera = 2; Figurante a = v.a; curados++; V c = new V(v.x, Valle.alto(v.x, v.z) + 1, v.z);
        if (a != null) { a.zom = false; a.ko = false; a.vida = 100; a.golpe = -1; a.miedo = 0; a.pone(az.nextInt(3) == 0 ? "ganar" : "saludo", 2.6f); a.centro(c); for (int i = 0; i < 10; i++) p.fx.put(Chispas.ESTRELLA, c.x + p.fx.rnd(.4f), c.y + p.fx.rnd(.6f), c.z + p.fx.rnd(.4f), p.fx.rnd(.6f), p.fx.rnd(.6f, 2f), p.fx.rnd(.6f), .8f, .07f, .02f).col(.4f, 2.4f, .8f, 1f).luz(0, 1, 0); p.son("cura", c, .6f, .9f + az.nextFloat() * .3f); }
        if (mia) p.esp.suma("curados", "¡Curado!", 130, c); else p.esp.mas("curadosOtros", 1); cuenta();
    }
    private void cuenta() { sanos = malos = incuban = 0; for (Vecino v : todos) { if (v.estado == SANO) sanos++; else if (v.estado == INCUBA) incuban++; else malos++; } }

    // ------------------------------------------------------------------------------- the waves ----

    void empieza() { oleadas = true; oleada = 0; fase = 1; tFase = p.gore ? 7 : 5; dice("Infección zombi", p.gore ? "El antídoto los cura. Las patadas, las bombas y los coches los rompen" : "Cúralos a trastazos o con el antídoto", p.gore ? 7 : 5); }
    private void dice(String a, String b, float t) { cartel = a; debajo = b; tCartel = t; }
    private void lanza() {
        repuebla(); oleada++; int n = Math.min(todos.size() / 3, 3 + oleada * 2); String donde; ArrayList<Vecino> q = new ArrayList<>(); float x, z; V y = p.yo.pos;
        if (oleada == 1) { x = -48; z = -100; donde = "Vienen del cementerio"; } else { int k = 0; for (int i = 0; i < 12; i++) { k = az.nextInt(Valle.SITIOS.length); if (Math.hypot((Float) Valle.SITIOS[k][1] - y.x, (Float) Valle.SITIOS[k][2] - y.z) > 60) break; } x = (Float) Valle.SITIOS[k][1]; z = (Float) Valle.SITIOS[k][2]; donde = "Foco: " + Valle.SITIOS[k][0]; }
        final float X = x, Z = z; for (Vecino v : todos) if (v.estado == SANO) q.add(v); java.util.Collections.sort(q, new java.util.Comparator<Vecino>() { @Override public int compare(Vecino a, Vecino b) { return Float.compare((a.x - X) * (a.x - X) + (a.z - Z) * (a.z - Z), (b.x - X) * (b.x - X) + (b.z - Z) * (b.z - Z)); } });
        for (int i = 0; i < Math.min(n, q.size()); i++) { Vecino v = q.get(i); v.corre = az.nextFloat() < Math.min(.6f, .06f + .08f * (oleada - 1)); if (v.a == null) hazZombi(v); else { infecta(v, 1 + az.nextFloat() * 2); mordidos--; } }
        for (float[] b : botes) { boolean hay = false; for (Cosa c : p.cosas) if (!c.muerta && c.id.equals("antidoto") && Math.abs(c.b.px - b[0]) + Math.abs(c.b.pz - b[2]) < .8f) hay = true; if (!hay) p.pon("antidoto", b[0], b[1] - .14f, b[2], 0); }
        if (oleada > record) record = oleada; fase = 2; dice("Oleada " + oleada, donde, 5); p.son("sirena", null, .55f, 1);
    }
    /** The nearest zombie, or whoever is about to become one. */
    Vecino cercano(V c) { Vecino b = null; float bd = 1e9f; for (Vecino v : todos) { if (v.estado == SANO) continue; float d = (v.x - c.x) * (v.x - c.x) + (v.z - c.z) * (v.z - c.z); if (d < bd) { bd = d; b = v; } } return b; }
    private void ronda(float dt) {
        if (fase == 1 || fase == 3) { tFase -= dt; if (tFase <= 0) lanza(); return; }
        if (fase == 2) {
            if (malos + incuban == 0) { fase = 3; tFase = 14; dice("¡Valle limpio!", "Oleada " + oleada + " superada. Respira…", 6); p.esp.suma("oleadas", "¡Valle limpio!", 400 + oleada * 100, p.yo.pos); p.son("fanfarria", null, .8f, 1); yoZombi = false; contagio = 0; }
            else if (sanos == 0) { fase = 4; tFase = 12; dice("El valle ha caído", "Has llegado a la oleada " + oleada + ". Vuelta a empezar", 9); p.son("sirena", null, .6f, .7f); }
        } else if (fase == 4) { tFase -= dt; if (tFase <= 0) { for (Vecino v : todos) if (v.estado != SANO) { cura(v, false); curados--; } yoZombi = false; contagio = 0; oleada = 0; fase = 1; tFase = 6; dice("Ha llegado el antídoto", "Todos curados. Otra vez desde la primera", 5); } }
    }

    // ------------------------------------------------------------------------------- each step ----

    void paso(float dt) {
        if (paso == null) plano(); tic++; if (tCartel > 0) tCartel -= dt; if (tMorder > 0) tMorder -= dt; if (oleadas) ronda(dt); boolean act = activa(); Actor y = p.yo;
        if (act) campos(dt); if (nTumbas > 0) brota(dt);
        for (int i = 0; i < todos.size(); i++) {
            Vecino v = todos.get(i); if (v.estado == INCUBA) { v.reloj -= dt; if (v.a != null) { v.a.zombi = Math.max(v.a.zombi, Math.min(.7f, 1 - v.reloj / 5)); if (v.reloj < 1.5f && v.a.estado == Actor.PIE && v.a.enSuelo) v.a.cae(p.az.nextFloat() - .5f, 1.4f, p.az.nextFloat() - .5f, 1, 0, 1); } if (v.reloj <= 0) convierte(v); } else if (v.reloj > 0) v.reloj -= dt;
            Figurante a = v.a; if (v.muerto) { todos.remove(i--); cuenta(); continue; } if (a == null) { if ((i + tic) % 15 == 0) lejos(v, .25f, act); continue; }
            if (!p.actores.contains(a)) { todos.remove(i--); cuenta(); continue; } if (a.pos.y > -20) { v.x = v.xa = a.pos.x; v.z = v.za = a.pos.z; } v.yaw = a.yaw; float o = v.estado == ZOMBI ? 1 : v.estado == INCUBA ? a.zombi : 0; a.zombi += V.clamp(o - a.zombi, -dt * 1.4f, dt * 1.4f);
            if (a.culpa > 0 && a.estado == Actor.MUNECO) v.mia = true; else if (a.estado == Actor.PIE) v.mia = false;
            v.fuera = a.fuera; if (a.ko) { v.ko += dt; if (v.estado != SANO) { if (a.fuera != 0) { if (v.ko > .25f) remata(v, v.mia || a.culpa > 0); } else if (v.ko > .9f) cura(v, v.mia || a.culpa > 0); } else if (v.ko > 5) { a.ko = false; a.vida = 100; v.ko = 0; } } else v.ko = 0;
        }
        if (!nubes.isEmpty()) for (int i = nubes.size() - 1; i >= 0; i--) { float[] n = nubes.get(i); n[3] -= dt; if (n[3] <= 0) { nubes.remove(i); continue; } if (tic % 6 == 0) for (Vecino v : todos) { if (v.estado == SANO || Math.abs(v.x - n[0]) > 3.4f || Math.abs(v.z - n[2]) > 3.4f) continue; if (v.a != null && Math.abs(v.a.pos.y + 1 - n[1]) > 3) continue; if (Math.hypot(v.x - n[0], v.z - n[2]) < 3.4f) { cura(v, n[4] > 0); if (n[4] > 0 && v.estado == SANO) p.esp.maximo("deGolpe", ++n[5]); } } if (y != null && y.pos.distXZ(new V(n[0], 0, n[2])) < 3.2f && Math.abs(y.pos.y + 1 - n[1]) < 3) alivia(70 * dt); if (tic % 3 == 0) verde(n[0], n[1] - .6f, n[2], 1.7f); }
        if (y != null) { if (yoZombi) { contagio -= dt * 2.4f; if (contagio <= 0) { yoZombi = false; contagio = 0; tMorder = 4; dice("Se te ha pasado", "Vuelves a ser tú", 3); p.son("cura", y.pos, .8f, 1); } } else if (contagio > 0) contagio = Math.max(0, contagio - dt * .9f); y.zom = yoZombi; float o = yoZombi ? 1 : contagio * .006f; y.zombi += V.clamp(o - y.zombi, -dt * 1.5f, dt * 1.5f); }
        if (p.abierto && tic % 12 == 0) reparte();
    }
    private int nTumbas, maxTumbas; private float tTumba = 6;
    /** The graves of the set open now and then: never more than max walking at once, nor more than total in one take. */
    void tumbas(int max, int total) { maxTumbas = max; nTumbas = total; }
    private void brota(float dt) {
        tTumba -= dt; if (tTumba > 0 || malos >= maxTumbas || p.tumbas.isEmpty() || p.yo == null) return; tTumba = 2.6f; V b = null; float bd = 1e9f; for (int i = 0; i < 6; i++) { V v = p.tumbas.get(az.nextInt(p.tumbas.size())); float d = Math.abs(v.distXZ(p.yo.pos) - 12) + az.nextFloat() * 5; if (v.distXZ(p.yo.pos) > 3.5f && d < bd) { bd = d; b = v; } } if (b == null) return; nTumbas--;
        for (int i = 0; i < 3; i++) p.fx.polvo(b.x, b.y + .2f, b.z, 1.2f, .42f, .33f, .24f); p.fx.trozos(wallop.gfx.Chispas.ASTILLA, b.x, b.y + .15f, b.z, 26, 4, .07f, .30f, .23f, .16f, b.y); p.son("blando", b, 1, .7f); Actor a = p.gente("zombi", b.x, b.y + .05f, b.z, az.nextFloat() * 6); a.cae(az.nextFloat() - .5f, 4.2f, az.nextFloat() - .5f, 2, 0, 1); p.esp.mas("tumbas", 1);
    }
    private void alivia(float k) { contagio = Math.max(0, contagio - k); if (yoZombi && contagio < 5) { yoZombi = false; contagio = 0; tMorder = 4; } }

    /** Who becomes a real person and who goes back to the list. */
    private void reparte() {
        int tope = p.r.quality == 0 ? 12 : p.r.quality == 1 ? 18 : 24, n = 0; V c = p.yo.pos; for (Vecino v : todos) if (v.a != null) n++;
        for (Vecino v : todos) { if (v.a == null || v.fijo) continue; float d = v.a.pos.distXZ(c); if (d > 54 || d > 40 && n > tope || v.a.pos.y < -15) { if (p.yo.llevaA == v.a) continue; if (v.a.ko && v.estado != SANO) { if (v.a.fuera != 0) v.muerto = true; else cura(v, false); } p.actores.remove(v.a); v.a.quita(); v.a.vecino = null; v.a = null; n--; } }
        for (int k = p.t < 1 ? 99 : 3; n < tope && k > 0; k--) { Vecino b = null; float bd = 44; for (Vecino v : todos) if (v.a == null) { float d = (float) Math.hypot(v.x - c.x, v.z - c.z) - (v.estado != SANO ? 6 : 0); if (d < bd) { bd = d; b = v; } } if (b == null) break; n++; encarna(b); }
    }
    private void encarna(Vecino v) {
        float y0 = suelo(v.x, v.z); World.Hit h = p.w.ray(v.x, y0 + 2.2f, v.z, 0, -1, 0, 5, Atrezo.C_FIJO, null); float y = h == null ? y0 : h.y; Figurante a = new Figurante(p, v.tipo, v.x, y + .03f, v.z, v.yaw); System.arraycopy(v.pal, 0, a.dib.pal, 0, Math.min(v.pal.length, a.dib.pal.length)); a.casa.set(v.casaX, 0, v.casaZ); a.radio = v.radio; a.vecino = v; a.destino.set(v.destX, 0, v.destZ); a.espera = v.espera; v.a = a; if (v.fuera != 0) a.mutila(v.fuera); v.xa = v.x; v.za = v.z; if (v.estado == ZOMBI) { a.zom = true; a.zombi = 1; a.vida = 22; } else if (v.estado == INCUBA) { a.zombi = .4f; a.pone("dolor", v.reloj); } p.actores.add(a);
    }

    // ---------------------------------------------------------------- what the people on the set do ----

    /** True when it decides for them; false to let them stroll. */
    boolean piensa(Figurante f, float dt) {
        Vecino v = f.vecino; if (v == null) return false; if (p.yo == null) { f.quiere.set(0, 0, 0); return true; } if (v.estado == INCUBA) { f.quiere.set(0, 0, 0); if (f.gesto.equals("quieto")) f.pone("dolor", 1); return true; } if (v.estado == ZOMBI) { zombi(f, v, dt); return true; } if (!activa()) return false; return sano(f, v, dt);
    }
    private static final V D = new V();
    private void zombi(Figurante f, Vecino v, float dt) {
        v.piensa -= dt; v.gime -= dt; if (v.gime <= 0) { v.gime = 3 + az.nextFloat() * 7; if (p.yo.pos.distXZ(f.pos) < 30) p.son("grunido", f.pos, .45f, f.voz * (.75f + az.nextFloat() * .3f)); }
        if (v.piensa <= 0) { v.piensa = .22f + az.nextFloat() * .1f; Actor b = null; float bd = v.corre ? 14 : 10; for (Actor a : p.actores) { if (!presa(a)) continue; float d = a.pos.distXZ(f.pos) + Math.abs(a.pos.y - f.pos.y) * 1.5f + (a == p.yo ? -1.5f : 0); if (d < bd && ve(f, a)) { bd = d; b = a; } } v.presa = b; }
        Actor b = (Actor) v.presa; if (b != null && !presa(b)) b = null; float vel = v.corre ? 3.9f : v.vel * (oleadas ? 1 + Math.min(.4f, .04f * oleada) : 1); if (f.repta()) vel = v.corre ? 1.5f : .95f; if (p.paz) { f.quiere.set(0, 0, 0); return; }
        if (b != null) {
            V c = b.centro(D); float d = (float) Math.hypot(c.x - f.pos.x, c.z - f.pos.z), dy = Math.abs(c.y - f.pos.y - 1); if (d < 1.2f && dy < 1.1f) { f.quiere.set(0, 0, 0); f.quiereYaw = (float) Math.atan2(f.pos.x - c.x, f.pos.z - c.z); if (f.golpe < 0 && f.golpeCd <= 0 && b.estado != Actor.COCHE) { f.pega(4); f.golpeCd = 1.3f + az.nextFloat() * .7f; } return; }
            f.camina(c.x, c.z, d < 4.5f && !f.repta() ? Math.max(vel, 2.3f) : vel, dt, true); return;
        }
        if (rumbo(aSanos, f.pos.x, f.pos.z, true, D)) f.camina(D.x, D.z, vel, dt, false); else { if (f.pos.distXZ(f.destino) < 1 || v.espera <= 0) { v.espera = 6; float[] q = sitio(v.x, v.z, 9); f.destino.set(q[0], 0, q[1]); } v.espera -= dt; f.camina(f.destino.x, f.destino.z, vel * .7f, dt, false); }
    }
    /** Whoever is worth biting. */
    private boolean presa(Actor a) { if (a.zom || a.ko || a.estado == Actor.CANON || a.pos.y < -10) return false; if (a == p.yo) return !yoZombi && !p.paz; return a instanceof Figurante && ((Figurante) a).vecino != null && ((Figurante) a).vecino.estado == SANO && ((Figurante) a).vecino.reloj < 4; }
    private boolean ve(Actor a, Actor b) { V c = b.centro(D); float x = c.x - a.pos.x, y = c.y - a.pos.y - 1.4f, z = c.z - a.pos.z, l = (float) Math.sqrt(x * x + y * y + z * z) + 1e-3f; return p.w.ray(a.pos.x, a.pos.y + 1.4f, a.pos.z, x / l, y / l, z / l, l, Atrezo.C_FIJO, a) == null; }

    private boolean sano(Figurante f, Vecino v, float dt) {
        v.piensa -= dt; if (v.piensa <= 0) { v.piensa = .18f + az.nextFloat() * .1f; Actor b = null; float bd = 12; for (Actor a : p.actores) { if (!a.zom || a.ko || a == f) continue; float d = a.pos.distXZ(f.pos); if (d < bd && (d < 3 || (v.presa == a || (a.pos.x - f.pos.x) * -Math.sin(f.yaw) + (a.pos.z - f.pos.z) * -Math.cos(f.yaw) > -.2f * d) && ve(f, a))) { bd = d; b = a; } } v.presa = b; }
        Actor b = (Actor) v.presa; if (b != null && (!b.zom || b.ko)) b = null; float d = b == null ? 99 : b.pos.distXZ(f.pos), lej = lejosDe(aMalos, f.pos.x, f.pos.z); if (b == null && lej > 9) { v.fuelle = Math.min(AGUANTE, v.fuelle + dt * .16f); f.miedo = Math.min(f.miedo, .5f); return false; }
        if (v.bravo && b != null && d < 8 && Math.abs(b.pos.y - f.pos.y) < 1.5f) {           // the brave ones roll up their sleeves
            f.miedo = 0; f.gesto = "guardia"; if (b.estado != Actor.PIE) { f.quiere.set(0, 0, 0); f.quiereYaw = (float) Math.atan2(f.pos.x - b.pos.x, f.pos.z - b.pos.z); if (d < 2) f.camina(2 * f.pos.x - b.pos.x, 2 * f.pos.z - b.pos.z, 1.6f, dt, false); return true; }
            if (d > 1.2f) f.camina(b.pos.x, b.pos.z, d > 3 ? 3.6f : 2.4f, dt, true); else { f.quiere.set(0, 0, 0); f.quiereYaw = (float) Math.atan2(f.pos.x - b.pos.x, f.pos.z - b.pos.z); if (f.golpeCd <= 0) { f.pega(az.nextInt(4) == 0 ? 2 : az.nextInt(2)); f.golpeCd = .7f + az.nextFloat() * .7f; } } return true;
        }
        if (f.miedo <= 0 && f.grito <= 0) { f.grito = 1; if (az.nextInt(2) == 0) p.son("grito", f.pos, .5f, f.voz * (.9f + az.nextFloat() * .2f)); } f.miedo = Math.max(f.miedo, .6f); f.gesto = "quieto"; v.fuelle = Math.max(0, v.fuelle - dt); float vel = v.fuelle > 0 ? 4.5f : 1.9f;
        if (!rumbo(aMalos, f.pos.x, f.pos.z, false, D) || b != null && d < 2.2f) { float x = b == null ? f.pos.x + 1 : b.pos.x, z = b == null ? f.pos.z : b.pos.z; D.set(2 * f.pos.x - x, 0, 2 * f.pos.z - z); } f.camina(D.x, D.z, vel, dt, d < 4); return true;
    }

    /** The teeth close on whoever is in front. */
    void muerde(Actor z) {
        float fx = (float) -Math.sin(z.yaw), fz = (float) -Math.cos(z.yaw); Actor b = null; float bd = z == p.yo ? 1.95f : 1.55f; for (Actor a : p.actores) { if (a == z || a.estado == Actor.COCHE || (z == p.yo ? !(a instanceof Figurante) || ((Figurante) a).vecino == null || ((Figurante) a).vecino.estado != SANO || a.ko : !presa(a))) continue; V c = a.centro(D); float dx = c.x - z.pos.x, dz = c.z - z.pos.z, d = (float) Math.sqrt(dx * dx + dz * dz); if (d < bd && Math.abs(c.y - z.pos.y - 1) < 1.2f && dx * fx + dz * fz > d * .2f) { bd = d; b = a; } } if (b == null) return;
        V c = b.centro(new V()); p.son("mordisco", c, .9f, .9f + az.nextFloat() * .2f); if (p.gore) { p.cortes.mordida(b, new V(c)); Cortes.ensucia(z, Esq.CABEZA, 2); Cortes.ensucia(z, Esq.PECHO, 1); }
        if (b == p.yo) { if (tMorder > 0) return; tMorder = .7f; contagio += 22; p.esp.mas("mordiscos", 1); p.tiembla(.35f); b.tropieza(3, az.nextFloat() * 6 - 3); b.grito = .6f; p.son("ay", c, .8f, b.voz); if (contagio >= 100) { contagio = 100; yoZombi = true; b.suelta(false); dice("¡Eres un zombi!", "Muerde a los sanos hasta que se te pase", 5); p.son("grunido", c, 1, .9f); } return; }
        Vecino v = ((Figurante) b).vecino; if (v == null) return; b.tropieza(4, 0); if (z == p.yo) p.esp.suma("mordidas", "¡Ñam!", 90, c); infecta(v, 3.5f + az.nextFloat() * 3);
    }

    /** A flask has broken. */
    private void verde(float x, float y, float z, float r) { wallop.gfx.Chispas f = p.fx; f.put(Chispas.HUMO + (tic / 3) % 4, x + f.rnd(r), y + f.rnd(.4f), z + f.rnd(r), f.rnd(.5f), f.rnd(.1f, .6f), f.rnd(.5f), f.rnd(1.0f, 1.9f), .5f, 1.5f).col(.12f, .75f, .26f, .30f).fis(.1f, .8f, f.rnd(.5f)).luz(1f, .35f, 0f); }
    void nube(V c, boolean mia) { for (int i = 0; i < 14; i++) verde(c.x, c.y - .1f, c.z, .8f); nubes.add(new float[]{c.x, c.y, c.z, 2.6f, mia ? 1 : 0, 0}); }
    /** Down in one. */
    void bebe(Actor y) { Cosa c = y.lleva; if (c == null || !c.id.equals("antidoto")) return; y.suelta(false); p.quita(c); boolean malo = yoZombi || contagio > 30; yoZombi = false; contagio = 0; tMorder = 6; y.pone("ganar", 1.2f); p.son("trago", y.pos, .9f, 1); if (malo) p.esp.suma("antidoto", "¡Antídoto a tiempo!", 80, y.pos); }

    // ------------------------------------------------------------------------------ the map of steps ----

    float suelo(float x, float z) { if (p.abierto) return Valle.alto(x, z); if (piso == null) return 0; int i = casilla(x), j = casilla(z); float y = piso[j * N + i]; return y < -90 ? 0 : y; }
    private int casilla(float x) { int i = (int) Math.floor(x + L); return i < 0 ? 0 : i >= N ? N - 1 : i; }
    /** Looks at the whole set and notes where a person fits, and from which square one can go to which. */
    void plano() {
        L = (float) Math.ceil(p.limite) + 1; N = (int) (2 * L); paso = new byte[N * N]; piso = new float[N * N]; cola = new int[N * N]; aSanos = new Campo(30000); aMalos = new Campo(34); turno = aSanos; World w = p.w;
        for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) { float x = i + .5f - L, z = j + .5f - L, y; if (p.abierto) y = Valle.alto(x, z); else { World.Hit h = w.ray(x, p.entrada.y + 2.3f, z, 0, -1, 0, 6, Atrezo.C_FIJO, null); y = h == null || h.ny < .6f || h.y < w.water - 1 ? -99 : h.y; } piso[j * N + i] = y; if (y > -90 && Math.abs(x) < p.limite - .5f && Math.abs(z) < p.limite - .5f && cabe(w, x, y, z, .27f)) paso[j * N + i] = 1; }
        for (int j = 0; j < N - 1; j++) for (int i = 0; i < N - 1; i++) { int k = j * N + i; if ((paso[k] & 1) == 0) continue; float x = i + .5f - L, z = j + .5f - L, y = piso[k]; if ((paso[k + 1] & 1) != 0 && Math.abs(piso[k + 1] - y) < .48f && cabe(w, x + .5f, (y + piso[k + 1]) / 2, z, .16f)) paso[k] |= 2; if ((paso[k + N] & 1) != 0 && Math.abs(piso[k + N] - y) < .48f && cabe(w, x, (y + piso[k + N]) / 2, z + .5f, .16f)) paso[k] |= 4; }
    }
    private static boolean cabe(World w, float x, float y, float z, float r) { return !w.ocupa(x, y + .74f, z, r) && !w.ocupa(x, y + 1.3f, z, r * .8f); }
    boolean cabe(float x, float z) { return (paso[casilla(z) * N + casilla(x)] & 1) != 0; }
    private boolean va(int k, int dx, int dz) { return dx > 0 ? (paso[k] & 2) != 0 : dx < 0 ? k % N > 0 && (paso[k - 1] & 2) != 0 : dz > 0 ? (paso[k] & 4) != 0 : k >= N && (paso[k - N] & 4) != 0; }

    private boolean enMarcha; private int nCola;
    private void campos(float dt) {
        tCampo -= dt; if (!enMarcha) { if (tCampo > 0) return; tCampo = N > 150 ? .05f : .12f; siembra(turno); enMarcha = true; }
        Campo c = turno; int n = 7000; short[] q = c.q; while (c.ini < c.fin && n-- > 0) { int k = cola[c.ini++]; short d = (short) (q[k] + 1); if (d > c.max) continue; if ((paso[k] & 2) != 0 && q[k + 1] > d) { q[k + 1] = d; cola[c.fin++] = k + 1; } if ((paso[k] & 4) != 0 && q[k + N] > d) { q[k + N] = d; cola[c.fin++] = k + N; } if (k % N > 0 && (paso[k - 1] & 2) != 0 && q[k - 1] > d) { q[k - 1] = d; cola[c.fin++] = k - 1; } if (k >= N && (paso[k - N] & 4) != 0 && q[k - N] > d) { q[k - N] = d; cola[c.fin++] = k - N; } }
        if (c.ini >= c.fin) { short[] t = c.d; c.d = c.q; c.q = t; c.vale = true; c.vacio = nCola == 0; enMarcha = false; turno = c == aSanos ? aMalos : aSanos; }
    }
    private void siembra(Campo c) { Arrays.fill(c.q, Short.MAX_VALUE); c.ini = c.fin = 0; boolean s = c == aSanos; for (Vecino v : todos) if (s ? v.estado == SANO && v.reloj < 4 : v.estado == ZOMBI) pon(c, v.x, v.z); Actor y = p.yo; if (y != null && yoZombi != s) pon(c, y.pos.x, y.pos.z); nCola = c.fin; }
    /** For tests: the squares, with what is missing to get to somebody healthy. */
    String dibujo() { StringBuilder o = new StringBuilder(); for (int j = 0; j < N; j += 2) { for (int i = 0; i < N; i++) { char c = (paso[j * N + i] & 1) == 0 ? '#' : aSanos.d[j * N + i] > 30000 ? '?' : '.'; for (Vecino v : todos) if (casilla(v.x) == i && casilla(v.z) / 2 == j / 2) c = v.estado == ZOMBI ? 'Z' : 'o'; o.append(c); } o.append('\n'); } return o.toString(); }
    /** From the square it is in, or the nearest one where one can stand. */
    private int cerca(float x, float z) { int i = casilla(x), j = casilla(z), k = j * N + i; if ((paso[k] & 1) != 0) return k; int b = -1; float bd = 9; for (int e = -2; e <= 2; e++) for (int a = -2; a <= 2; a++) { int ii = i + a, jj = j + e; if (ii < 0 || jj < 0 || ii >= N || jj >= N || (paso[jj * N + ii] & 1) == 0) continue; float dx = ii + .5f - L - x, dz = jj + .5f - L - z, d = dx * dx + dz * dz; if (d < bd) { bd = d; b = jj * N + ii; } } return b; }
    private void pon(Campo c, float x, float z) { int k = cerca(x, z); if (k >= 0 && c.q[k] > 0) { c.q[k] = 0; cola[c.fin++] = k; } }
    /** Steps to the nearest one, or a lot. */
    private float lejosDe(Campo c, float x, float z) { if (!c.vale || c.vacio) return 99; int k = cerca(x, z); return k < 0 || c.d[k] > 30000 ? 99 : c.d[k]; }
    /** Where to go next: a few squares down (or up) the slope. False if there is no way. */
    private boolean rumbo(Campo c, float x, float z, boolean baja, V o) {
        if (!c.vale || c.vacio) return false; int k = cerca(x, z); if (k < 0 || c.d[k] == Short.MAX_VALUE) return false; int k0 = k; for (int s = 0; s < 3; s++) { int b = k; float bv = baja ? c.d[k] : -c.d[k]; for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) { if (dx == 0 && dz == 0) continue; int q = k + dz * N + dx; if (dx == 0 || dz == 0) { if (!va(k, dx, dz)) continue; } else if (!va(k, dx, 0) || !va(k, 0, dz) || !va(k + dx, 0, dz) || !va(k + dz * N, dx, 0)) continue; float d = c.d[q] == Short.MAX_VALUE ? 40 : c.d[q], u = (baja ? d : -d) + (dx != 0 && dz != 0 ? -.25f : 0); if (u < bv - .01f) { bv = u; b = q; } } if (b == k) break; k = b; if (s == 0) k0 = b; if (s == 0 && (paso[casilla(z) * N + casilla(x)] & 1) == 0) break; }
        if (k == k0 && k0 == cerca(x, z)) { if (baja) return false; o.set(x, 0, z); return false; } o.set(k % N + .5f - L, 0, k / N + .5f - L); return true;
    }

    // -------------------------------------------------------------------------- those who are far away ----

    private void lejos(Vecino v, float dt, boolean act) {
        v.xa = v.x; v.za = v.z; if (v.estado == INCUBA) return; float vel = 0, tx = v.x, tz = v.z;
        if (v.estado == ZOMBI) {
            if (rumbo(aSanos, v.x, v.z, true, D)) { tx = D.x; tz = D.z; vel = v.fuera >> Esq.MUSLO_I != 0 ? .95f : v.corre ? 3.9f : v.vel; } for (Vecino o : todos) { if (o.estado != SANO || o.reloj > 4) continue; float dx = o.x - v.x, dz = o.z - v.z, d = dx * dx + dz * dz; if (d < 9) { tx = o.x; tz = o.z; if (v.fuera >> Esq.MUSLO_I == 0) vel = Math.max(vel, 2.3f); } if (d > 1.4f) continue; if (o.bravo && az.nextFloat() < .55f) { if (v.a == null) cura(v, false); return; } infecta(o, 3.5f + az.nextFloat() * 3); break; }
        } else {
            float d = act ? lejosDe(aMalos, v.x, v.z) : 99; if (d < 6 && rumbo(aMalos, v.x, v.z, false, D)) { v.fuelle = Math.max(0, v.fuelle - dt); vel = v.fuelle > 0 ? 4.3f : 1.5f; tx = D.x; tz = D.z; v.espera = 0; }
            else { v.fuelle = Math.min(AGUANTE, v.fuelle + dt * .16f); if (v.espera > 0) { v.espera -= dt; if (v.espera <= 0) { float[] q = sitio(v.casaX, v.casaZ, v.radio); v.destX = q[0]; v.destZ = q[1]; } } else { vel = 1.3f; tx = v.destX; tz = v.destZ; if (Math.hypot(tx - v.x, tz - v.z) < .6f) { v.espera = 2 + az.nextFloat() * 7; vel = 0; } } }
        }
        if (vel <= 0) return; float dx = tx - v.x, dz = tz - v.z, l = (float) Math.sqrt(dx * dx + dz * dz); if (l < .05f) return; float s = Math.min(l, vel * dt), nx = v.x + dx / l * s, nz = v.z + dz / l * s; if (!cabe(nx, nz)) { if (cabe(nx, v.z)) nz = v.z; else if (cabe(v.x, nz)) nx = v.x; else { v.espera = .5f; int k = cerca(v.x, v.z); if (k >= 0) { v.x = k % N + .5f - L; v.z = k / N + .5f - L; } return; } } v.x = nx; v.z = nz; v.yaw = (float) Math.atan2(-dx, -dz); v.fase += s * 1.1f;
    }
    private static final Q G = new Q(), H = new Q(), K = new Q(); private static final V W = new V();
    private void trozo(Lote s, wallop.gfx.Mesh m, float x, float y, float z, float lx, float ly, float lz, float giro, float sx, float sy, float sz, float[] c, int i, float verde) { G.rot(lx, ly, lz, W); if (giro != 0) K.mul(G, H.axis(1, 0, 0, giro)); else K.set(G); float r = c[i * 4], g = c[i * 4 + 1], b = c[i * 4 + 2]; if (verde > 0) { r += (.16f - r) * verde; g += (.27f - g) * verde; b += (.10f - b) * verde; } s.add(m, x + W.x, y + W.y, z + W.z, K.x, K.y, K.z, K.w, sx, sy, sz, 0, Mat.LISO, r, g, b, 1, 0, 0, 0, .1f); }
    void dibuja(Lote s, float k) {
        V c = p.r.cam.pos; for (int i = 0; i < todos.size(); i++) {
            Vecino v = todos.get(i); if (v.a != null) continue; float u = V.clamp((((i + tic) % 15) + k) / 15f, 0, 1), x = v.xa + (v.x - v.xa) * u, z = v.za + (v.z - v.za) * u, d = (float) Math.hypot(x - c.x, z - c.z); if (d > 150) continue; float y = suelo(x, z) + (v.fuera >> Esq.MUSLO_I != 0 ? -.72f : .04f), anda = Math.min(1, (float) Math.hypot(v.x - v.xa, v.z - v.za) * 4), t = p.t * 5.2f + i, w = (float) Math.sin(t) * .55f * anda, zo = v.estado == ZOMBI ? 1 : v.estado == INCUBA ? .5f : 0; G.axis(0, 1, 0, v.yaw); boolean huye = v.estado == SANO && anda > .95f && v.fuelle < AGUANTE - .2f && activa();
            trozo(s, CAPSULA, x, y, z, 0, 1.17f, 0, zo * -.18f, .17f, .35f, .12f, v.pal, 1, zo * .25f); trozo(s, ESFERA, x, y, z, 0, 1.62f, zo * -.09f, 0, .115f, .145f, .125f, v.pal, 0, zo); trozo(s, ESFERA, x, y, z, 0, 1.68f, .03f + zo * -.09f, 0, .122f, .115f, .125f, v.pal, 5, 0);
            for (int e = -1; e <= 1; e += 2) { trozo(s, CAPSULA, x, y, z, e * .09f, .47f, -e * w * .22f, e * w, .08f, .48f, .085f, v.pal, 2, zo * .2f); if (d > 110 || (v.fuera >> (e < 0 ? Esq.BRAZO_I : Esq.BRAZO_D) & 1) != 0) continue; if (zo > .6f) trozo(s, CAPSULA, x, y, z, e * .19f, 1.36f, -.30f, -1.45f + e * .08f, .045f, .31f, .045f, v.pal, 0, 1); else if (huye) trozo(s, CAPSULA, x, y, z, e * .23f, 1.62f, 0, .2f * w, .045f, .31f, .045f, v.pal, 1, 0); else trozo(s, CAPSULA, x, y, z, e * .22f, 1.12f, e * w * .14f, -e * w * .8f, .045f, .31f, .045f, v.pal, 1, 0); }
        }
    }
}
