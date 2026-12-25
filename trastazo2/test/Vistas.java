import juego.*;
import wallop.gfx.*;
import wallop.math.*;

/** Looks at a set from anywhere: Vistas set folder name,x,y,z,tx,ty,tz ... (-Dw= -Dh= size, -Dq= quality, -Dn= steps before looking, -Dnoche=true). */
public class Vistas {
    public static void main(String[] a) throws Exception {
        int w = Integer.getInteger("w", 960), h = Integer.getInteger("h", 540); Rebote.espera = true; Sin.open(w, h); new java.io.File(a[1]).mkdirs(); Renderer r = new Renderer(); r.quality = Integer.getInteger("q", 2); r.w = w; r.h = h; r.target = Sin.fbo; r.init();
        long t0 = System.nanoTime(); Plato p = new Plato(r, null); Platos.monta(p, a[0]); long t1 = System.nanoTime(); p.lista(); long t2 = System.nanoTime(); int n = Integer.getInteger("n", 30); double peor = 0; for (int i = 0; i < n; i++) { long u = System.nanoTime(); p.paso(1 / 60f); if (i > 5) peor = Math.max(peor, (System.nanoTime() - u) / 1e6); }
        System.out.printf("%s: montar %.0f ms, asentar %.0f ms, paso peor %.1f ms, cosas %d, gente %d, fijos %d, instancias %d%n", a[0], (t1 - t0) / 1e6, (t2 - t1) / 1e6, peor, p.cosas.size(), p.actores.size(), p.w.fijos().size(), p.fijo.size());
        for (int i = 2; i < a.length; i++) { String[] s = a[i].split(","); float[] f = new float[6]; for (int k = 0; k < 6; k++) f[k] = Float.parseFloat(s[k + 1]); r.cam.pos.set(f[0], f[1], f[2]); r.cam.fov = 1.05f; r.cam.lookAt(new V(f[3], f[4], f[5])); double ms = 0; for (int k = 0; k < 3; k++) { r.time = p.t; p.dibuja(1 / 60f, 1); long q = System.nanoTime(); r.render(p.fx); GL.gl.finish(); ms = (System.nanoTime() - q) / 1e6; } Sin.save(a[1] + "/" + s[0] + ".png"); System.out.printf("  %s %.0f ms, %d instancias, %d llamadas%n", s[0], ms, r.drawn, r.calls); }
    }
}
