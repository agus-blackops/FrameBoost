import juego.*;
import wallop.anim.*;
import wallop.gfx.*;
import wallop.math.*;

/** Film strips of a person starting, stopping, turning, tripping, landing and being hit. Args: folder [n] */
public class Tira {
    public static void main(String[] a) throws Exception {
        int W = 288, H = 324, C = 10, F = 5; Sin.open(W, H); Renderer r = new Renderer(); r.quality = 1; r.rebote.activo = false; r.w = W; r.h = H; r.target = Sin.fbo; r.init();
        for (int f = 0; f < F; f++) {
            Plato pl = new Plato(r, null); Platos.monta(pl, "oeste"); pl.lista(); pl.actores.clear(); Actor y = new Actor(pl, "vaquero", 0, .04f, 24, 0); y.jugador = true; pl.yo = y; pl.actores.add(y);
            V o = new V(y.pos); if (f == 2) for (int i = 0; i < 3; i++) pl.pon("caja", o.x + (i - 1) * .7f, .1f, o.z - 4, 0); if (f == 3) { y.cap.teleport(o.x, 3.6f, o.z); }
            Actor m = null; if (f == 4) { m = new Actor(pl, "oficinista", o.x, 0, o.z - 1.1f, 3.14f); pl.actores.add(m); }
            for (int i = 0; i < 90; i++) {
                float v = f == 0 ? (i < 40 ? 5.9f : 0) : f == 1 ? (i < 26 ? 5.9f : -5.9f) : f == 2 ? 5.9f : 0; y.quiere.set(0, 0, -v); if (v != 0) y.quiereYaw = v > 0 ? 0 : 3.14159f; if (f == 4 && (i == 8 || i == 45)) y.pega(i == 8 ? 0 : 1);
                pl.paso(1 / 60f); int every = f == 4 ? 7 : 8; boolean foto = i >= 6 && (i - 6) % every == 0 && (i - 6) / every < C; if (!foto) { r.begin(); pl.dibuja(1 / 60f, 1); continue; }
                pl.dibuja(1 / 60f, 1); r.time = pl.t; r.cam.pos.set(y.pos.x + 4.4f, y.pos.y + 1.3f, y.pos.z - (f == 4 ? .5f : 0)); r.cam.fov = .55f; r.cam.lookAt(new V(y.pos.x, y.pos.y + .95f, y.pos.z - (f == 4 ? .5f : 0)));
                r.render(pl.fx); Sin.save(a[0] + "/t" + f + (i - 6) / every + ".png");
            }
        }
    }
}
