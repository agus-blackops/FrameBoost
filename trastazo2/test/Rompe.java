import juego.*;
import wallop.gfx.*;
import wallop.math.*;

/** Breaks a set on purpose and takes pictures: Rompe folder what... */
public class Rompe {
    static Renderer r; static Plato p; static String d;
    static void foto(String n, float x, float y, float z, float ax, float ay, float az, float fov) { r.cam.pos.set(x, y, z); r.cam.fov = fov; r.cam.lookAt(new V(ax, ay, az)); r.time = p.t; p.dibuja(1 / 60f, 1); r.render(p.fx); GL.gl.finish(); Sin.save(d + "/" + n + ".png"); }
    static double pasa(int n) { long t = System.nanoTime(), m = 0; for (int i = 0; i < n; i++) { long a = System.nanoTime(); p.paso(1 / 60f); m = Math.max(m, System.nanoTime() - a); } peor = m / 1e6; return (System.nanoTime() - t) / 1e6 / n; } static double peor;
    static void plato(String id) { if (p != null) p.w.clear(); long t = System.nanoTime(); p = new Plato(r, null); Platos.monta(p, id); long u = System.nanoTime(); p.lista(); System.out.println(id + ": montar " + (u - t) / 1000000 + " ms, rematar " + (System.nanoTime() - u) / 1000000 + " ms, " + Puente.cuenta(p) + ", sin apoyo " + Puente.vuelan(p)); p.rep.limpia(p); }
    public static void main(String[] a) throws Exception {
        d = a[0]; Sin.open(1280, 720); r = new Renderer(); r.w = 1280; r.h = 720; r.target = Sin.fbo; r.init(); java.util.List<String> q = java.util.Arrays.asList(a).subList(1, a.length);
        if (q.contains("montar")) for (String s : new String[]{"oeste", "neon", "castillo", "luna", "pirata"}) plato(s);
        if (q.contains("silueta")) { plato("oeste"); Actor y = Puente.estrella(p, 2, 1.0f, -10.1f); p.paso(1 / 60f); foto("sil0", 2.5f, 2.6f, -6f, 9, 1.8f, -10.6f, .9f); Puente.lanza(y, 17, 2.4f, 0); for (int i = 0; i < 7; i++) { pasa(i < 4 ? 6 : 40); System.out.printf("  %.2f s: x %.2f, %s, peor %.1f ms%n", p.t, y.pos.x, Puente.cuenta(p), peor); foto("sil" + (i + 1), 2.5f, 2.6f, -6f, 9, 1.8f, -10.6f, .9f); } }
        if (q.contains("derrumbe")) { plato("oeste"); foto("der0", -1, 3.0f, 7, 12, 2.4f, 0, 1.0f); float[][] b = {{8.4f, 1, 3.5f}, {8.4f, 1, -2.5f}, {15.2f, 1, 3.5f}, {15.2f, 1, -2.5f}, {8.4f, 1, .5f}, {15.2f, 1, .5f}, {11.8f, 1, 5}, {11.8f, 1, -4}}; for (int i = 0; i < 8; i++) { Puente.explota(p, b[i][0], b[i][1], b[i][2], 1.1f); pasa(5); if (i == 3) foto("der1", 2, 3.4f, 10, 13, 2.4f, 1, 1.0f); } for (int i = 2; i < 8; i++) { double m = pasa(i < 6 ? 22 : 80); System.out.printf("  %.2f s: %s, paso %.1f ms, peor %.1f%n", p.t, Puente.cuenta(p), m, peor); foto("der" + i, -1, 3.0f, 7, 12, 2.4f, 0, 1.0f); } }
        if (q.contains("cosas")) { plato("castillo"); String[] id = {"caja", "barril", "mesa", "silla", "piano", "valla", "tablon", "baranda", "cofre", "cajon", "maceta"}; java.util.ArrayList<Cosa> l = new java.util.ArrayList<>(); for (int i = 0; i < id.length; i++) l.add(p.pon(id[i], -5f + (i % 6) * 2.0f + (i > 5 ? .8f : 0), 1.2f, 0 + (i / 6) * 2.4f, .2f)); foto("cos0", 0, 4.4f, 7.5f, 0, .8f, .6f, .9f); for (int i = 0; i < l.size(); i++) { Cosa c = l.get(i); c.b.wake(); p.romper(c, c.b.px + (i % 2 == 0 ? .15f : -.1f), c.b.py, c.b.pz + .3f, 4); } for (int i = 1; i < 5; i++) { pasa(i < 3 ? 7 : 60); System.out.printf("  %.2f s: %s%n", p.t, Puente.cuenta(p)); foto("cos" + i, 0, 4.4f, 7.5f, 0, .8f, .6f, .9f); } }
        if (q.contains("bomba")) { plato("oeste"); foto("bom0", 2, 4, 10, -8, 3, 8, 1.1f); Puente.explota(p, -7.2f, 1.2f, 9.5f, 1.2f); for (int i = 0; i < 7; i++) { double m = pasa(i < 3 ? 8 : 40); System.out.printf("  %.2f s: %s, paso %.1f ms, peor %.1f%n", p.t, Puente.cuenta(p), m, peor); foto("bom" + (i + 1), 2, 4, 10, -8, 3, 8, 1.1f); } }
    }
}
