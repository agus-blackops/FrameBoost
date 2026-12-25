package juego;

import java.util.ArrayList;
import java.util.HashMap;
import wallop.anim.Esq;
import wallop.math.V;

/** The show: every spectacular thing gives points, and things that follow each other multiply. */
public final class Espectaculo {
    public static final class Letrero { public String txt; public int pts; public final V p = new V(); public float vida = 1.6f, ux, uy; public boolean grande, gusta; }
    Plato pl;
    public int total, serie, mult; public float calma;
    /** Points of the last series, to show them going into the total. */
    public int cobrado; public float tCobro;
    public final ArrayList<Letrero> letreros = new ArrayList<>();
    private final HashMap<String, Float> cuenta = new HashMap<>(); private final HashMap<String, Float> repetido = new HashMap<>();
    /** The multiplier: one for every different thing in the series, and one more for every five repeated ones. */
    private final java.util.HashSet<String> variedad = new java.util.HashSet<>(); private int repes;
    public float mejorT = -1, mejorV; private float ventana;
    public boolean activo = true;
    public final ArrayList<String> parte = new ArrayList<>();

    public void limpia() { total = serie = mult = 0; calma = 0; cuenta.clear(); repetido.clear(); letreros.clear(); mejorT = -1; mejorV = 0; ventana = 0; parte.clear(); }
    public float vale(String k) { if (k.equals("total")) return total + serie * Math.max(1, mult); Float f = cuenta.get(k); return f == null ? 0 : f; }
    public void mas(String k, float n) { cuenta.put(k, vale(k) + n); }
    public void maximo(String k, float v) { if (v > vale(k)) cuenta.put(k, v); }

    /** While a fire goes on by itself: it is worth less, and it does not keep the combo of the star alive. */
    boolean solo;
    public void suma(String clave, String txt, int pts, V p) {
        mas(clave, 1); if (!activo || pts <= 0) return; boolean gusta = pl.director.gusta(clave); if (gusta) { pts += pts / 2; mas("gusto", 1); }
        // the same thing again and again is worth less
        Float r = repetido.get(clave); float k = r == null ? 1 : Math.max(.2f, 1 - r * .16f); repetido.put(clave, (r == null ? 0 : r) + 1); int n = Math.max(5, Math.round(pts * k * (solo ? .4f : 1) / 5) * 5); boolean abre = mult == 0;
        if (mult == 0) { mult = 1; variedad.clear(); repes = 0; } if (!variedad.add(clave) && !solo) repes++; mult = Math.min(12, variedad.size() + repes / 5); serie += n; if (!solo) calma = 3.2f; else if (abre) calma = 1.2f; ventana += n; if (ventana > mejorV) { mejorV = ventana; mejorT = pl.rep.reloj; } pl.rep.pico(ventana);
        if (txt.length() > 0) { Letrero l = null; for (Letrero o : letreros) if (o.txt.equals(txt) && o.vida > .9f) l = o; if (l == null) { l = new Letrero(); l.txt = txt; letreros.add(l); if (letreros.size() > 7) letreros.remove(0); } l.pts += n; l.p.set(p).add(0, .6f, 0); l.vida = 1.7f; l.grande = pts >= 150; l.gusta = gusta; }
    }
    /** Everything that has been counted, to keep it with the take. */
    void apunta(java.util.Map<String, Float> o) { o.putAll(cuenta); o.put("total", (float) total); }
    void paso(float dt) {
        ventana *= 1 - dt * .55f; if (tCobro > 0) tCobro -= dt;
        for (int i = letreros.size() - 1; i >= 0; i--) { Letrero l = letreros.get(i); l.vida -= dt; l.p.y += dt * .7f; if (l.vida <= 0) letreros.remove(i); }
        for (String k : new ArrayList<>(repetido.keySet())) { float v = repetido.get(k) - dt * .12f; if (v <= 0) repetido.remove(k); else repetido.put(k, v); }
        Actor y = pl.yo; if (y != null) { maximo("aire", y.aire); if (y.estado == Actor.COCHE && y.coche != null && y.coche.coche != null) { maximo("velocidad", Math.abs(y.coche.coche.forwardSpeed()) * 3.6f); if (y.coche.coche.onGround == 0) { vuela += dt; if (vuela > .55f) maximo("saltoCoche", vuela); } else { if (vuela > .7f) suma("vuelo", "¡Coche volador!", (int) (vuela * 170), y.pos); vuela = 0; } } boolean fly = y.estado == Actor.MUNECO && (y.aire > .1f || y.vel.len2() > 2); if (fly) { calma = Math.max(calma, 1.2f); return; } }
        if (calma > 0) { calma -= dt; if (calma <= 0) cobra(); }
    }
    private float vuela;
    public void cobra() { if (serie <= 0) return; cobrado = serie * Math.max(1, mult); total += cobrado; tCobro = 1.6f; maximo("serie", cobrado); maximo("combo", mult); serie = 0; mult = 0; calma = 0; }

    // --------------------------------------------------------------------------- what counts ----

    void roto(Cosa c, boolean mia) { if (!mia || c.escombro) return; mas("roto:" + c.id, 1); if (c.id.equals("cristal")) { suma("cristales", "¡Cristal!", c.puntos, c.b.pos(new V())); if (pl.yo != null && pl.yo.centro(new V()).dist(c.b.pos(new V())) < 1.9f) suma("atraviesa", "¡A través del cristal!", 140, c.b.pos(new V())); } else if (c.puntos > 0) suma("rotos", c.nombre.length() > 0 ? c.nombre + " a la basura" : "Destrozo", c.puntos, c.b.pos(new V())); }
    /** Somebody has gone through a wall and left their outline in it. */
    void silueta(Actor a, String que, boolean mia) { V c = a.centro(new V()); if (a.jugador) { mas("boquetes", 1); suma("silueta", "¡Silueta de Trasto!", 260, c); } else if (mia) suma("silueta", "¡Silueta de " + a.ficha.nombre.toLowerCase() + "!", 170, c); }
    void boquete(String que, float x, float y, float z) { if (que.equals("Hielo")) mas("hielo", 1); suma("boquetes", que.equals("Hielo") ? "¡Al agua, patos!" : "¡Boquete!", 70, new V(x, y, z)); }
    void explosion(V p, boolean mia) { if (mia) suma("explosiones", "¡Explosión!", 160, p); if (pl.yo != null) { float d = pl.yo.centro(new V()).dist(p); if (d > 5 && d < 10 && pl.yo.estado != Actor.MUNECO) suma("pelos", "¡Por los pelos!", 120, pl.yo.pos); } }
    void volado(Actor a, boolean mia) { if (mia) suma("figurantes", "¡" + a.ficha.nombre + " volando!", 130, a.pos); }
    void atropello(Actor a, Cosa c) { if (a.culpa > 0) suma("figurantes", c != null && c.coche != null ? "¡Atropello de mentira!" : "¡Figurante al suelo!", 120, a.pos); }
    void fuera(Actor a) { if (a.culpa > 0) { suma("ko", "¡Fuera de combate!", 150, a.pos); } }
    /** Rounded down, so that "4 m" is never less than four. */
    private static String metros(float h) { return h < 10 ? (int) h + "," + (int) (h * 10) % 10 + " m" : (int) h + " m"; }
    void salto(float h, float aire, V p) { maximo("altura", h); if (h > 3f) suma("caidas", "Salto de " + metros(h), (int) (h * 14), p); }
    void giros(float n, V p) { int k = (int) (n + .2f); if (k < 1) return; mas("giros", k); maximo("girosMax", k); suma("volteretas", k == 1 ? "¡Voltereta!" : "¡" + k + " volteretas!", 110 * k, p); }
    void chapuzon(float h, V p) { maximo("altura", h); if (h > 2.5f) suma("chapuzon", "¡Chapuzón de " + metros(h) + "!", (int) (h * 20), p); }
    private float tBlando = -9;
    void blando(Actor a) { if (pl.t - tBlando < 1.5f) return; tBlando = pl.t; suma("blando", "¡Aterrizaje mullido!", 60, a.pos); }
    private float tHueso;
    void hueso(Actor a, int h, float x, float y, float z) { if (!a.jugador) return; mas("huesos", 1); String n = HUESOS[h]; if (!parte.contains(n)) parte.add(n); suma("hueso", "¡Crac! " + n, 80, new V(x, y, z)); }
    void trastazo(float d, float x, float y, float z) { maximo("trastazo", d); if (d > 5 && pl.t - tHueso > .3f) { tHueso = pl.t; suma("trastazos", d > 11 ? "¡¡TRASTAZO!!" : "¡Trastazo!", (int) (d * 14), new V(x, y, z)); } }
    /** Back on his feet: how far he fell counts now. */
    void enPie(Actor a) { float h = a.alturaCaida - a.pos.y; if (h > 2.5f) { maximo("altura", h); suma("caidas", "Caída de " + metros(h), (int) (h * 22), a.pos); } if (a.tMuneco > 1.2f) suma("enPie", "¡Estoy bien!", 25, a.pos); }
    static final String[] HUESOS = new String[Esq.N];
    static { String[] n = {"la rabadilla", "seis costillas", "la cabezonería", "el húmero izquierdo", "la muñeca izquierda", "", "el húmero derecho", "la muñeca derecha", "", "el fémur izquierdo", "la espinilla izquierda", "el dedo gordo izquierdo", "el fémur derecho", "la espinilla derecha", "el dedo gordo derecho"}; System.arraycopy(n, 0, HUESOS, 0, n.length); }
}
