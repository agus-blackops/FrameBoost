import juego.*;
import wallop.gfx.*;

/** Pictures of the plague: PesteFotos folder (-Dnoche=true). */
public class PesteFotos {
    public static void main(String[] a) throws Exception { Rebote.espera = true; int w = Integer.getInteger("w", 960), h = w * 9 / 16; Sin.open(w, h); new java.io.File(a[0]).mkdirs(); Renderer r = new Renderer(); r.quality = 2; r.w = w; r.h = h; r.target = Sin.fbo; r.init(); PuentePeste.fotos(r, a[0], Boolean.getBoolean("noche")); }
}
