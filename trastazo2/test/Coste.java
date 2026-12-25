import java.util.Arrays;
import juego.*;
import wallop.gfx.*;
import wallop.math.*;

/** What a frame costs to draw, by software: the median of several per view, with the light already worked out. Coste quality set... */
public class Coste {
    public static void main(String[] a) throws Exception {
        Sin.open(1280, 720); Renderer r = new Renderer(); r.quality = Integer.parseInt(a[0]); r.w = 1280; r.h = 720; r.target = Sin.fbo; r.init(); StringBuilder o = new StringBuilder("calidad " + a[0]); double suma = 0;
        for (int s = 1; s < a.length; s++) {
            Plato p = new Plato(r, null); Platos.monta(p, a[s]); p.lista(); for (int i = 0; i < 90; i++) p.paso(1 / 60f); o.append(" | ").append(a[s]);
            float[][] c = {{p.entrada.x + 1.5f, p.entrada.y + 2.6f, p.entrada.z + 6, 0, 2.5f, -10}, {30, 26, 38, 0, 0, -4}, {-6, 3, 4, 8, 4, -26}};
            for (int i = 0; i < 3; i++) {
                double[] ms = new double[5]; for (int k = -1; k < ms.length; k++) {
                    r.cam.pos.set(c[i][0], c[i][1], c[i][2]); r.cam.fov = 1.05f; r.cam.lookAt(new V(c[i][3], c[i][4], c[i][5])); r.time = p.t; p.dibuja(1 / 60f, 1); long q = System.nanoTime(); r.render(p.fx); GL.gl.finish(); if (k >= 0) ms[k] = (System.nanoTime() - q) / 1e6; else if (i == 0) Thread.sleep(2500);
                }
                Arrays.sort(ms); suma += ms[2]; o.append(String.format(java.util.Locale.ROOT, " %.0f", ms[2])); if (Boolean.getBoolean("cuenta")) o.append("(" + r.drawn + "/" + r.calls + ")");
            }
            p.w.clear();
        }
        System.out.println(o + String.format(java.util.Locale.ROOT, " | media %.0f ms", suma / ((a.length - 1) * 3)));
    }
}
