import juego.*;
import wallop.gfx.*;
import wallop.math.*;

/** Pictures of a set: from the entrance, from above and from one side. */
public class Decorados {
    public static void main(String[] a) throws Exception {
        Sin.open(1280, 720); Rebote.espera = true; Renderer r = new Renderer(); if (Boolean.getBoolean("sinRebote")) r.rebote.activo = false; r.w = 1280; r.h = 720; r.target = Sin.fbo; r.init();
        for (int s = 1; s < a.length; s++) {
            long t = System.nanoTime(); Plato p = new Plato(r, null); Platos.monta(p, a[s]); p.lista(); long t1 = System.nanoTime(); for (int i = 0; i < 90; i++) p.paso(1 / 60f); int awake = 0, dyn = 0; for (Cosa c : p.cosas) if (c.b.dynamic()) { dyn++; if (!c.b.asleep) awake++; }
            System.out.printf("%s: montaje %d ms, paso %.2f ms, %d piezas fijas, %d cosas (%d despiertas), %d contactos%n", a[s], (t1 - t) / 1000000, (System.nanoTime() - t1) / 90e6, p.fijo.size(), dyn, awake, p.w.nContacts);
            float[][] c = {{p.entrada.x + 1.5f, p.entrada.y + 2.6f, p.entrada.z + 6, 0, 2.5f, -10}, {30, 26, 38, 0, 0, -4}, {-6, 3, 4, 8, 4, -26}};
            for (int i = 0; i < 3; i++) { r.cam.pos.set(c[i][0], c[i][1], c[i][2]); r.cam.fov = 1.05f; r.cam.lookAt(new V(c[i][3], c[i][4], c[i][5])); r.time = p.t; p.dibuja(1 / 60f, 1); long q = System.nanoTime(); r.render(p.fx); GL.gl.finish(); System.out.printf("   vista %d: %d ms, %d objetos, %d llamadas%n", i, (System.nanoTime() - q) / 1000000, r.drawn, r.calls); if (i == 0) System.out.printf("   luz: %.0f ms la primera pasada, %.1f M rayos%n", r.rebote.msPrimera, r.rebote.rayos / 1e6); Sin.save(a[0] + "/" + a[s] + i + ".png"); }
            p.w.clear();
        }
    }
}
