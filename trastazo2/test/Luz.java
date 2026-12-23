import juego.*;
import wallop.gfx.*;
import wallop.math.*;

/** The same corner without and with bounced light. Args: folder set name x y z lookx looky lookz [fov] ... */
public class Luz {
    public static void main(String[] a) throws Exception {
        Sin.open(960, 540); Rebote.espera = true; Renderer r = new Renderer(); r.w = 960; r.h = 540; r.target = Sin.fbo; r.init(); Plato p = null; String set = "";
        for (int i = 1; i + 7 < a.length; i += 8) {
            if (!a[i].equals(set)) { set = a[i]; p = new Plato(r, null); Platos.monta(p, set); p.lista(); for (int k = 0; k < 20; k++) p.paso(1 / 60f); }
            float[] f = new float[6]; for (int k = 0; k < 6; k++) f[k] = Float.parseFloat(a[i + 2 + k]); r.cam.pos.set(f[0], f[1], f[2]); r.cam.fov = 1.1f; r.cam.lookAt(new V(f[3], f[4], f[5]));
            for (int q = 0; q < 2; q++) { r.rebote.activo = q == 1; r.time = p.t; p.dibuja(1 / 60f, 1); r.render(p.fx); r.render(p.fx); Sin.save(a[0] + "/" + a[i + 1] + q + ".png"); }
            if (Boolean.getBoolean("rompe")) { Rebote.espera = false; for (Cosa c : new java.util.ArrayList<>(p.cosas)) { V v = c.b.pos(new V()); if (c.fijo && v.dist(r.cam.pos) < 14) p.golpeCosa(c, 60, v.x, v.y, v.z, 500); } long t = System.nanoTime(); float peor = 0; for (int k = 0; k < 240; k++) { p.paso(1 / 60f); r.time = p.t; p.dibuja(1 / 60f, 1); if (k % 8 == 0) { long q = System.nanoTime(); Mirilla.luz(r); peor = Math.max(peor, (System.nanoTime() - q) / 1e6f); } Thread.sleep(12); } r.render(p.fx); Sin.save(a[0] + "/" + a[i + 1] + "2.png"); System.out.println("lo peor que tarda en preparar la luz: " + peor + " ms"); Rebote.espera = true; }
            System.out.println(a[i + 1] + " ojo " + r.rebote.ojo);
        }
    }
}
