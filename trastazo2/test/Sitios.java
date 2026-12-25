import juego.*;
import wallop.audio.*;
import wallop.gfx.*;
import wallop.math.*;

/** How each place sounds: what the engine works out from the walls around, and the same crack recorded in every one (Sitios folder). */
public class Sitios {
    public static void main(String[] a) throws Exception {
        Sin.open(320, 180); Renderer r = new Renderer(); r.rebote.activo = false; r.w = 320; r.h = 180; r.target = Sin.fbo; r.init(); Ondas on = new Ondas(); on.hace(); int mal = 0; Object[][] q = {{"oeste", "calle", 0f, 1.8f, 10f}, {"oeste", "salon", -12.6f, 1.9f, 8f}, {"oeste", "iglesia", 0f, 2f, -34f}, {"neon", "calle", 0f, 1.8f, 0f}, {"castillo", "patio", 0f, 1.8f, 0f}, {"luna", "fuera", 0f, 1.8f, 20f}, {"luna", "cupula", -13f, 1.8f, 4f}, {"pirata", "playa", 4f, 3.2f, 26f}, {"pirata", "bajo el agua", 0f, -1.5f, -40f}, {"tiesos", "cementerio", -20f, 1.8f, 6f}, {"tiesos", "vestibulo", 0f, 1.9f, -14f}, {"nieve", "pueblo", 0f, 1.8f, 12f}, {"valle", "plaza", 0f, 1.8f, 0f}}; double[] cola = new double[q.length], agudo = new double[q.length], nivel = new double[q.length];
        Plato p = null; String de = ""; for (int i = 0; i < q.length; i++) {
            if (!de.equals(q[i][0])) { if (p != null) p.w.clear(); p = new Plato(r, null); de = (String) q[i][0]; Platos.monta(p, de); p.lista(); p.w.water = p.env.water; }
            Sonido s = new Sonido(); s.cam = r.cam; r.cam.pos.set((Float) q[i][2], (Float) q[i][3], (Float) q[i][4]); r.cam.lookAt(new V(r.cam.pos.x, r.cam.pos.y, r.cam.pos.z - 5)); s.entorno(p, 1, true); short[] o = new short[1024], all = new short[2 * 44100 * 4]; int n = 0; s.m.volMusica = 0; s.m.volumen = .9f; while (n < 60 * 1024) { s.m.bloque(o, 512); n += 1024; } n = 0; s.m.bucle(3, on.s.get("respira"), 0, 1);     // time for the place to settle
            s.prueba(on.s); s.toca("choque", new V(r.cam.pos.x + 1, r.cam.pos.y, r.cam.pos.z - 4), 1, 1); while (n + 1024 <= all.length) { s.m.bloque(o, 512); System.arraycopy(o, 0, all, n, 1024); n += 1024; }
            double e1 = 0, e2 = 0, hf = 0, tot = 0; for (int k = 2; k < all.length; k += 2) { double v = all[k], d = all[k] - all[k - 2]; tot += v * v; hf += d * d; if (k < 2 * 44100 * .7) e1 += v * v; else if (k > 2 * 44100 * .8) e2 += v * v; } cola[i] = e2 / (e1 + 1); agudo[i] = hf / (tot + 1); nivel[i] = Math.sqrt(tot / (all.length / 2)); System.out.printf(java.util.Locale.ROOT, "%-9s %-13s %s | cola %.5f, agudos %.4f, nivel %.0f%n", q[i][0], q[i][1], s.sitio(), cola[i], agudo[i], nivel[i]); if (a.length > 0) Oido.wav(new java.io.File(a[0], "sitio_" + i + "_" + q[i][1].toString().replace(' ', '_') + ".wav"), all, 2);
        }
        String[] n = {"el patio del castillo resuena mas que la playa", "la iglesia resuena mas que el salon", "fuera, en la Luna, casi no se oye", "en la cupula si se oye", "bajo el agua no hay agudos"}; boolean[] ok = {cola[4] > cola[7] * 3, cola[2] > cola[1] * 1.5, nivel[5] < nivel[6] * .35 && agudo[5] < agudo[6] * .1, nivel[6] > nivel[0] * .5, agudo[8] < agudo[7] * .15}; for (int i = 0; i < 5; i++) { System.out.println((ok[i] ? "PASS " : "FAIL ") + n[i]); if (!ok[i]) mal++; } System.out.println(mal == 0 ? "CADA SITIO SUENA A LO SUYO" : "SITIOS: " + mal + " MAL");
    }
}
