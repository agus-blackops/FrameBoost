import juego.*;
import wallop.gfx.*;
import wallop.math.*;

/** Explosion, fire, dust and splashes at several moments, on a real set. Args: folder set x y z lookx looky lookz what quality times... */
public class Humos {
    public static void main(String[] a) throws Exception {
        int W = 960, H = 540; Sin.open(W, H); Renderer r = new Renderer(); r.quality = Integer.parseInt(a[9]); r.w = W; r.h = H; r.target = Sin.fbo; r.init(); r.rebote.espera = true;
        Plato pl = new Plato(r, null); Platos.monta(pl, a[1]); pl.lista(); Actor y = new Actor(pl, "trasto", pl.entrada.x, pl.entrada.y, pl.entrada.z, 0); y.jugador = true; pl.yo = y; pl.actores.add(y);
        V p = new V(f(a[2]), f(a[3]), f(a[4])), m = new V(f(a[5]), f(a[6]), f(a[7])); pl.fx.amount = r.quality == 0 ? .5f : r.quality == 1 ? .8f : 1; int k = 10; float t = 0; r.cam.fov = .9f;
        for (int i = 0; i < 90; i++) pl.paso(1 / 60f);
        for (String q : a[8].split("\\+")) { if (q.equals("explosion")) pl.fx.explosion(m.x, m.y, m.z, 1); else if (q.equals("agua")) pl.fx.agua(m.x, pl.env.water, m.z, 1.2f); else if (q.equals("polvo")) pl.fx.polvo(m.x, m.y, m.z, 1.2f, .7f, .55f, .4f); }
        boolean arde = a[8].contains("fuego"), cae = a[8].contains("cae"); if (cae) { y.cap.teleport(m.x, m.y + 5, m.z); }
        for (int n = 0; k < a.length; k++) { float s = f(a[k]); while (t < s) { if (arde && ++n % 3 == 0) pl.fx.fuego(m.x, m.y, m.z, 1); pl.paso(1 / 60f); t += 1 / 60f; } pl.dibuja(1 / 60f, 1); r.time = pl.t; r.cam.pos.set(p); r.cam.lookAt(m); long t0 = System.nanoTime(); r.render(pl.fx); Sin.save(a[0] + "/" + a[1] + "_" + a[8] + (k - 10) + ".png"); System.out.printf("%d particulas, %.0f ms%n", pl.fx.count(), (System.nanoTime() - t0) / 1e6); }
    }
    static float f(String s) { return Float.parseFloat(s); }
}
