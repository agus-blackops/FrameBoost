import wallop.gfx.*;
import wallop.math.*;
import wallop.phys.*;

/** Broken walls on their own: whole, with a round hole, with the outline of somebody, and in other materials. */
public class Paneles {
    static float cap(float x, float y, float ax, float ay, float bx, float by, float r) { float dx = bx - ax, dy = by - ay, k = Math.max(0, Math.min(1, ((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy + 1e-9f))); return (float) Math.hypot(x - ax - dx * k, y - ay - dy * k) - r; }
    static Panel panel(int mat, boolean veta) { float[] p = {-1.15f, 0, .85f, 1.4f, .25f, -1f, .55f, .4f, .25f, 1.05f, .55f, .35f, 1.4f, 0, .6f, 1.4f}; return new Panel(2, 1.4f, .09f, p, mat, veta, false, .11f); }
    public static void main(String[] a) throws Exception {
        Sin.open(1600, 900); Renderer r = new Renderer(); r.rebote.activo = false; r.w = 1600; r.h = 900; r.target = Sin.fbo; r.init(); Lote s = r.statics; s.add(Mallas.CAJA, 0, -1, 0, 0, 0, 0, 1, 60, 1, 60, 0, Mat.ARENA, 1, 1, 1, 1, 0, 0, 0, 0);
        int[] mt = {Mat.TABLA, Mat.TABLA, Mat.TABLA, Mat.ADOBE, Mat.LADRILLO, Mat.TABLA}; Panel.Forma persona = new Panel.Forma() { @Override public float d(float x, float y) { x += 1.15f; float d = cap(x, y, 0, .75f, 0, .75f, .21f); d = Math.min(d, cap(x, y, 0, -.05f, 0, .35f, .22f)); d = Math.min(d, cap(x, y, .1f, .38f, .62f, .66f, .11f)); d = Math.min(d, cap(x, y, -.1f, .38f, -.60f, .72f, .11f)); d = Math.min(d, cap(x, y, .08f, -.1f, .35f, -.85f, .13f)); return Math.min(d, cap(x, y, -.08f, -.1f, -.42f, -.8f, .13f)); } };
        for (int i = 0; i < 6; i++) {
            Panel p = panel(mt[i], i < 3 || i == 5); final float cx = -1.1f, R = i == 5 ? .8f : .62f; long t = System.nanoTime(); if (i == 1 || i == 3 || i == 4) p.rompe(new Panel.Forma() { @Override public float d(float x, float y) { return (float) Math.hypot(x - cx, y - .1f) - R; } }, 1, 5); if (i == 2) p.rompe(persona, .12f, 3);
            if (i == 5) for (int k = 0; k < 4; k++) { final float q = -1.3f + k * .9f, w = .5f - .4f * (k % 2); p.rompe(new Panel.Forma() { @Override public float d(float x, float y) { return (float) Math.hypot(x - q, y - w) - .45f; } }, 1, k); }
            float x = (i % 3 - 1) * 4.5f, z = i < 3 ? -3 : 0, y = i < 3 ? 4.3f : 1.4f; int col = 0; float cr = .5f, cg = .16f, cb = .06f; if (i == 3) { cr = .9f; cg = .85f; cb = .7f; } if (i == 4) cr = cg = cb = 1;
            if (i == 0) for (int k = 0; k < p.piezas.length; k += 4) s.add(Mallas.CAJA, x + p.piezas[k], y + p.piezas[k + 1], z, 0, 0, 0, 1, p.piezas[k + 2], p.piezas[k + 3], .09f, .012f, mt[i], cr, cg, cb, 1, 0, 0, 0, 0);
            else { Mesh m = MallaPanel.haz(Panel.lee(p.guarda())); System.out.println(i + ": " + m.count / 3 + " triangulos, " + m.cajas.length / 6 + " cajas, " + (System.nanoTime() - t) / 1000 + " us, " + p.guarda().length + " bytes, casillas " + p.nx + "x" + p.ny); s.add(m, x, y, z, 0, 0, 0, 1, 2, 1.4f, .09f, 0, mt[i], cr, cg, cb, 1, 0, 0, 0, 0); }
        }
        r.cam.pos.set(1.5f, 3.2f, 10.5f); r.cam.fov = .85f; r.cam.lookAt(new V(0, 2.7f, -1.5f)); r.begin(); r.render(new Chispas()); GL.gl.finish(); Sin.save(a[0] + "/paneles.png");
        r.cam.pos.set(3.2f, 4.6f, .6f); r.cam.fov = .8f; r.cam.lookAt(new V(3.6f, 4.3f, -3)); r.begin(); r.render(new Chispas()); GL.gl.finish(); Sin.save(a[0] + "/paneles2.png");
    }
}
