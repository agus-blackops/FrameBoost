package juego;

import java.util.Locale;
import wallop.gfx.Renderer;

public final class PuentePeste {
    /** The valley with its people and the plague about to start. */
    public static Plato valle(Renderer r, boolean noche) { Plato p = new Plato(r, null); Platos.monta(p, "valle"); if (noche) Valle.hora(p.env, true); Actor y = new Actor(p, "trasto", p.entrada.x, p.entrada.y, p.entrada.z, 0); y.jugador = true; p.actores.add(y); p.yo = y; p.lista(); p.inf = new Infeccion(p); p.inf.pueblo(); return p; }
    public static void corre(Renderer r, int seg, int ola) {
        long u = System.nanoTime(); Plato p = valle(r, false); Infeccion f = p.inf; System.out.printf(Locale.ROOT, "montar %.0f ms, vecinos %d%n", (System.nanoTime() - u) / 1e6, f.todos.size()); u = System.nanoTime(); f.plano(); System.out.printf(Locale.ROOT, "mapa de pasos %d casillas, %.0f ms%n", f.N * f.N, (System.nanoTime() - u) / 1e6);
        f.empieza(); f.oleada = ola - 1; double peor = 0, suma = 0; int n = 0, quietos = 0; int[] parado = new int[f.todos.size()];
        for (int i = 0; i < seg * 60; i++) {
            u = System.nanoTime(); p.paso(1 / 60f); double ms = (System.nanoTime() - u) / 1e6; suma += ms; n++; if (i > 120) peor = Math.max(peor, ms); p.rep.limpia(p);
            if (i % 600 == 599) { int reales = 0, ko = 0; for (Actor a : p.actores) { reales++; if (a.ko) ko++; } System.out.printf(Locale.ROOT, "%3d s: ola %d, sanos %d, incuban %d, zombis %d, curados %d, mordidos %d | gente %d, ko %d, contagio %.0f, yo %s vida %.0f | paso %.2f ms, peor %.1f%n", i / 60 + 1, f.oleada, f.sanos, f.incuban, f.malos, f.curados, f.mordidos, reales, ko, f.contagio, f.yoZombi ? "zombi" : "sano", p.yo.vida, suma / n, peor); suma = 0; n = 0; peor = 0; if (Boolean.getBoolean("z")) { StringBuilder o = new StringBuilder("     "); for (Infeccion.Vecino v : f.todos) if (v.estado == Infeccion.ZOMBI) o.append(String.format(Locale.ROOT, " %s(%.0f,%.0f%s)", v.a == null ? "l" : "r", v.x, v.z, v.a == null ? "" : ",e" + v.a.estado + (v.presa != null ? ",presa " + ((Actor) v.presa).tipo : ""))); System.out.println(o); } }
        }
    }
    private static void foto(Plato p, Renderer r, String f, float x, float y, float z, float a, float b, float c, float fov) { r.cam.pos.set(x, y, z); r.cam.fov = fov; r.cam.lookAt(new wallop.math.V(a, b, c)); for (int i = 0; i < 2; i++) { r.time = p.t; p.dibuja(1 / 60f, 1); r.render(p.fx); } guarda(f); }
    private static void guarda(String f) { try { java.lang.reflect.Method m = Class.forName("Sin").getDeclaredMethod("save", String.class); m.setAccessible(true); m.invoke(null, f); } catch (Exception e) { throw new RuntimeException(e); } }
    private static void pasa(Plato p, float s) { for (int i = 0; i < s * 60; i++) { p.paso(1 / 60f); for (Actor a : p.actores) a.anima(1 / 60f, 1); } }
    public static void fotos(Renderer r, String d, boolean noche) {
        Plato p = valle(r, noche); Infeccion f = p.inf; f.empieza(); f.tFase = 999; pasa(p, .5f); f.malos = 0;
        // five faces, sick and well
        String[] t = {"urbano", "oficinista", "vaquero", "aldeana", "afro"}; Figurante[] q = new Figurante[5]; for (int i = 0; i < 5; i++) { q[i] = (Figurante) p.gente(t[i], -1.6f + i * .8f, .05f, 57, 3.14f); q[i].hace("quieto"); if (i % 2 == 0) f.hazZombi(q[i].vecino); } p.yo.cap.teleport(0, 1, 100); p.yo.pos.set(0, 0, 100); p.paz = true; pasa(p, 1.2f); foto(p, r, d + "/p0.png", 0, 1.7f, 60.6f, 0, 1.15f, 57, .75f); foto(p, r, d + "/p1.png", q[2].pos.x + .25f, 1.65f, q[2].pos.z + 1.1f, q[2].pos.x, 1.5f, q[2].pos.z, .6f); p.paz = false; for (Figurante e : q) { p.actores.remove(e); e.quita(); }
        // a street with a crowd coming
        p.yo.cap.teleport(0, 1.1f, 40); p.yo.pos.set(0, 0, 40); for (int i = 0; i < 9; i++) { Figurante e = (Figurante) p.gente(t[i % 5], -3 + (i % 5) * 1.5f, .1f, 26 - (i / 5) * 2.2f, 3.14f); f.hazZombi(e.vecino); e.vecino.corre = false; } pasa(p, 3.2f); foto(p, r, d + "/p2.png", .8f, 1.9f, 43.5f, 0, 1.1f, 32, .95f); pasa(p, 2.6f); foto(p, r, d + "/p3.png", 2.6f, 1.7f, 43.0f, 0, 1.1f, 38.5f, .95f); pasa(p, 1.2f); foto(p, r, d + "/p4.png", -3.2f, 2.0f, 42.0f, 0, 1.0f, 39.5f, .95f); f.nube(new wallop.math.V(0, 1.2f, 38.5f), true); pasa(p, .8f); foto(p, r, d + "/p5.png", 3.2f, 2.4f, 44.0f, 0, 1.0f, 38.5f, .95f);
    }
}
