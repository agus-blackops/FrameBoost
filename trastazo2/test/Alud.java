import juego.*;
import wallop.gfx.*;
import wallop.math.*;

/** Blows up the dam of the snow set and follows the snowballs down the slope: Alud folder. */
public class Alud {
    public static void main(String[] a) throws Exception {
        int w = Integer.getInteger("w", 960), h = w * 9 / 16; Sin.open(w, h); new java.io.File(a[0]).mkdirs(); Renderer r = new Renderer(); r.quality = 1; r.w = w; r.h = h; r.target = Sin.fbo; r.init(); Plato p = new Plato(r, null); Platos.monta(p, "nieve"); p.lista(); for (int i = 0; i < 60; i++) p.paso(1 / 60f);
        System.out.println("quietas: " + di(p)); Puente.explota(p, 28, 13.8f, -36.2f, 1.2f); double peor = 0; int f = 0;
        for (int i = 1; i <= 600; i++) { long u = System.nanoTime(); p.paso(1 / 60f); peor = Math.max(peor, (System.nanoTime() - u) / 1e6); if (i > 100 && i < 420) p.dibuja(1 / 60f, 1); if (i % 60 == 0) System.out.printf("%d s: %s, peor %.1f ms%n", i / 60, di(p), peor); if (i == 130 || i == 190 || i == 250 || i == 400) { if (f == 3) r.cam.pos.set(24, 17, -30); else r.cam.pos.set(21, 3.4f, 2); r.cam.fov = 1.1f; r.cam.lookAt(f == 3 ? new V(29, 13.5f, -38) : new V(28, 4, -24)); r.time = p.t; r.render(p.fx); Sin.save(a[0] + "/a" + f++ + ".png"); } }
        System.exit(0);
    }
    static String di(Plato p) { return bolas(p) + ", presa " + Puente.presa(p); }
    static String bolas(Plato p) { int n = 0, abajo = 0; float z = 0, y = 0; for (Cosa c : p.cosas) if (c.id.equals("bolon")) { V v = c.b.pos(new V()); n++; z += v.z; y += v.y; if (v.y < 3 && v.z > -18) abajo++; } return n + " bolones, " + abajo + " abajo, media z " + z / Math.max(1, n) + " y " + y / Math.max(1, n) + ", cuenta " + p.esp.vale("alud"); }
}
