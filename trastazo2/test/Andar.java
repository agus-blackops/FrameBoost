import juego.*;
import wallop.anim.*;
import wallop.gfx.*;
import wallop.math.*;

/** The gait and getting up, frame by frame, and how much the feet slide. Args: folder */
public class Andar {
    static Renderer r;
    static void draw(Pose p, String who) { Piel.Dibujo d = new Piel.Dibujo(); d.piel = r.piel(who); p.skin(d.bones); d.x = p.pos[0].x; d.y = p.pos[0].y; d.z = p.pos[0].z; Muestra.pal(d, 0); d.pattern = 1; d.principal = true; d.face[2] = .4f; r.chars.add(d); }
    public static void main(String[] a) throws Exception {
        Sin.open(1800, 1000); r = new Renderer(); r.quality = 0; r.rebote.activo = false; r.w = 1800; r.h = 1000; r.target = Sin.fbo; r.init(); r.env.sunYaw = 2.6f;
        Pose p = new Pose(); r.begin(); r.statics = new Lote(); r.statics.add(Mallas.CAJA, 0, -1, 0, 0, 0, 0, 1, 60, 1, 60, 0, Mat.HORMIGON, 1, 1, 1, 1, 0, 0, 0, 0);
        for (int f = 0; f < 4; f++) { r.statics.add(Mallas.CAJA, 0, f * 2.1f - .05f, -f * .02f, 0, 0, 0, 1, 8, .05f, .5f, 0, Mat.HORMIGON, .7f, .7f, .7f, 1, 0, 0, 0, 0); for (int i = 0; i < 10; i++) {
            float t = i / 10f; if (f == 3) Gestos.andar(p.a, t, 1.4f); else if (f == 2) Gestos.andar(p.a, t, 5.9f); else Gestos.levantarse(p.a, i / 9f, f == 1); p.solve(); p.root.set((i - 4.5f) * 1.45f, f * 2.1f, 0); p.rot.axis(0, 1, 0, -1.5708f + .25f); p.place(true); draw(p, "cuerpo1"); } }
        r.cam.pos.set(0, 4.1f, 13.2f); r.cam.fov = .66f; r.cam.lookAt(new V(0, 4.05f, 0)); r.render(null); Sin.save(a[0] + "/andar.png");
        // on the floor: how fast the foot that carries the body moves
        Plato pl = new Plato(r, null); Platos.monta(pl, "oeste"); pl.lista(); Actor y = new Actor(pl, "trasto", 0, 0, 26, 0); y.jugador = true; pl.yo = y; pl.actores.add(y);
        for (float v : new float[]{1.4f, 3f, 5.9f}) {
            y.pos.set(0, .05f, 26); y.cap.teleport(0, 1.1f, 26); float s = 0, peor = 0, hund = 9; int n = 0; V[] u = {new V(), new V()}; float hm = 9, hM = 0;
            for (int i = 0; i < 150; i++) {
                y.quiere.set(0, 0, -v); y.quiereYaw = 0; pl.paso(1 / 60f); pl.dibuja(1 / 60f, 1); if (y.estado != 0) System.out.println("estado " + y.estado);
                for (int k = 0; k < 2; k++) { V t = y.pose.point(k == 0 ? Esq.PIE_I : Esq.PIE_D, k == 0 ? -.098f : .098f, 0, -.17f, new V()), h = y.pose.point(k == 0 ? Esq.PIE_I : Esq.PIE_D, k == 0 ? -.098f : .098f, 0, .07f, new V()); V m = t.y < h.y ? t : h; float q = m.y - y.pos.y; if (i > 60) { hund = Math.min(hund, q); if (q < .012f && u[k].y < .012f && u[k].x == (t.y < h.y ? 1 : 2)) { float d = Math.abs(m.z - u[k].z) * 60; s += d; peor = Math.max(peor, d); n++; } } u[k].set(t.y < h.y ? 1 : 2, q, m.z); }
                if (i > 60) { hm = Math.min(hm, y.pose.pos[0].y - y.pos.y); hM = Math.max(hM, y.pose.pos[0].y - y.pos.y); }
            }
            System.out.printf("a %.1f m/s: el pie apoyado resbala %.2f m/s de media, %.2f como mucho (%d apoyos), pie mas bajo %.3f, cadera %.2f-%.2f%n", v, s / Math.max(n, 1), peor, n, hund, hm, hM);
        }
    }
}
