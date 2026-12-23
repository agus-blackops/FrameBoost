package wallop.gfx;

/** Lets the tests reach inside the renderer. */
public final class Mirilla {
    public static void luz(Renderer r) { r.rebote.camX = r.cam.pos.x; r.rebote.camY = r.cam.pos.y; r.rebote.camZ = r.cam.pos.z; r.rebote.mira(r); }
}
