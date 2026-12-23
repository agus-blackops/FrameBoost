import wallop.gfx.*;
import wallop.math.*;

/** Renderer preview: materials, meshes and characters in their rest pose. */
public class Muestra {
    public static void main(String[] a) throws Exception {
        Sin.open(1280, 720); Renderer r = new Renderer(); r.w = 1280; r.h = 720; r.target = Sin.fbo; long t = System.nanoTime(); r.init(); System.out.println(r.info + " hdr " + r.hdr + " init " + (System.nanoTime() - t) / 1000000 + " ms");
        Chispas fx = new Chispas(); Lote s = r.statics; Mallas.make();
        s.add(Mallas.CAJA, 0, -1, 0, 0, 0, 0, 1, 60, 1, 60, 0, Mat.ARENA, 1, 1, 1, 1, 0, 0, 0, 0);
        for (int i = 0; i < 23; i++) { float x = (i % 12) * 1.25f - 6.9f, y = i / 12 * 1.25f + .55f; s.add(Mallas.CAJA, x, y, -4, 0, 0, 0, 1, .55f, .55f, .55f, .05f, i, i == 11 || i == 22 ? .8f : 1, i == 11 ? .15f : 1, i == 11 ? .1f : 1, 1, 0, 0, 0, 0); }
        Mesh[] ms = {Mallas.ESFERA, Mallas.CILINDRO, Mallas.CONO, Mallas.TORO, Mallas.RUEDA, Mallas.PENA, Mallas.COPA, Mallas.PALMA, Mallas.CAPSULA, Mallas.BARRIL, Mallas.BOTELLA, Mallas.CUPULA, Mallas.HOJA, Mallas.VELA, Mallas.TEJADO, Mallas.MEDIO, Mallas.CACTUS, Mallas.CASCO, Mallas.CUNA, Mallas.TUBO};
        int[] mt = {12, 2, 3, 17, 17, 19, 10, 10, 11, 1, 0, 6, 10, 16, 14, 16, 10, 1, 6, 12};
        for (int i = 0; i < ms.length; i++) s.add(ms[i], (i % 10) * 1.3f - 6f, .5f, -1.8f + i / 10 * 1.4f, 0, 0, 0, 1, .5f, .5f, .5f, .03f, mt[i], .9f, .8f, .6f, 1, 0, 0, 0, 0);
        String[] ps = {"cuerpo1", "vaquero", "bandido", "vaquera", "tabernero", "urbano", "oficinista", "punk", "afro", "caballero", "aldeana", "aldeano", "astronauta", "marciano", "pirata", "pirata2", "directora", "tecnico"};
        r.cam.pos.set(0, 3.2f, 6.5f); r.cam.lookAt(new V(0, .8f, -1.5f)); r.begin(); fx.explosion(4, .5f, -8, 1); for (int i = 0; i < 9; i++) fx.update(.016f);
        t = System.nanoTime(); r.render(fx); GL.gl.finish(); System.out.println("frame " + (System.nanoTime() - t) / 1000000 + " ms, " + r.drawn + " objetos " + r.calls + " llamadas"); Sin.save(a[0] + "/materiales.png");
        r.statics = new Lote(); r.statics.add(Mallas.CAJA, 0, -1, 0, 0, 0, 0, 1, 60, 1, 60, 0, Mat.LOSA, 1, 1, 1, 1, 0, 0, 0, 0);
        for (int k = 0; k < 2; k++) {
            r.begin();
            for (int i = 0; i < 9; i++) { Piel.Dibujo d = new Piel.Dibujo(); d.piel = r.piel(ps[k * 9 + i]); d.x = (i - 4) * 1.15f; d.y = 1; d.r = 2; Q q = new Q().axis(0, 1, 0, 3.1416f + (i - 4) * -.12f); float[] m = new float[16]; M4.trs(m, d.x, 0, 0, q.x, q.y, q.z, q.w, 1, 1, 1); for (int b = 0; b < 15; b++) for (int j = 0; j < 3; j++) for (int c = 0; c < 4; c++) d.bones[b * 12 + j * 4 + c] = m[c * 4 + j]; pal(d, k * 9 + i); d.pattern = k == 0 && i == 0 ? 1 : 0; r.chars.add(d); }
            r.cam.pos.set(0, 1.5f, 6.2f); r.cam.fov = .75f; r.cam.lookAt(new V(0, 1.0f, 0)); t = System.nanoTime(); r.render(fx); GL.gl.finish(); System.out.println("frame " + (System.nanoTime() - t) / 1000000 + " ms"); Sin.save(a[0] + "/personajes" + k + ".png");
        }
        r.cam.pos.set(-4.6f, 1.6f, 1.9f); r.cam.fov = .6f; r.cam.lookAt(new V(-4.6f, 1.45f, 0)); r.begin(); Piel.Dibujo d = new Piel.Dibujo(); d.piel = r.piel("cuerpo1"); d.x = -4.6f; float[] m = new float[16]; M4.trs(m, -4.6f, 0, 0, 0, 1, 0, 0, 1, 1, 1); for (int b = 0; b < 15; b++) for (int j = 0; j < 3; j++) for (int c = 0; c < 4; c++) d.bones[b * 12 + j * 4 + c] = m[c * 4 + j]; pal(d, 0); d.pattern = 1; d.face[2] = .8f; r.chars.add(d); r.render(fx); Sin.save(a[0] + "/trasto.png");
    }
    static void pal(Piel.Dibujo d, int i) { float[][] c = {{.86f, .55f, .38f}, {1f, .62f, .06f}, {.80f, .07f, .05f}, {.95f, .93f, .88f}, {.05f, .05f, .06f}, {.25f, .12f, .05f}, {.12f, .3f, .4f}, {.15f, .35f, .55f}}; for (int k = 0; k < 8; k++) { for (int j = 0; j < 3; j++) d.pal[k * 4 + j] = c[k][j]; d.pal[k * 4 + 3] = .25f; } }
}
