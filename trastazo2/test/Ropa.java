import juego.*;
import wallop.anim.*;
import wallop.gfx.*;
import wallop.math.*;

/** Contact sheets of the wardrobe: every garment, every suit and the directors. Args: folder [which: 0 garments, 1 suits, 2 directors, 3 cape in the wind] */
public class Ropa {
    static Renderer r; static final Pose p = new Pose();
    static Piel.Dibujo pon(Vestuario.Look l, float x, float z, float yaw) { Piel.Dibujo d = new Piel.Dibujo(); Vestuario.viste(d, r, l); pose(d, x, z, yaw); return d; }
    static void pose(Piel.Dibujo d, float x, float z, float yaw) { Gestos.quieto(p.a, 1, 1); p.solve(); p.root.set(x, 0, z); p.rot.axis(0, 1, 0, yaw); p.place(true); p.skin(d.bones); d.x = p.pos[0].x; d.y = p.pos[0].y; d.z = p.pos[0].z; d.face[2] = .6f; r.chars.add(d); }
    static void suelo() { r.statics = new Lote(); r.statics.add(Mallas.CAJA, 0, -1, 0, 0, 0, 0, 1, 60, 1, 60, 0, Mat.HORMIGON, 1, 1, 1, 1, 0, 0, 0, 0); r.begin(); }
    static void foto(String f, float dist, float y, float fov) { r.cam.pos.set(0, y, dist); r.cam.fov = fov; r.cam.lookAt(new V(0, y - .1f, 0)); r.render(null); r.render(null); Sin.save(f); }
    public static void main(String[] a) throws Exception {
        Sin.open(1600, 900); r = new Renderer(); r.quality = 2; r.w = 1600; r.h = 900; r.target = Sin.fbo; r.init(); Mallas.make(); int q = a.length > 1 ? Integer.parseInt(a[1]) : -1;
        if (q < 0 || q == 0) for (int c = 0; c < 5; c++) { suelo(); int n = Vestuario.TODO[c].length; float w = 1.02f; for (int i = 0; i < n; i++) { Vestuario.Look l = new Vestuario.Look(); if (c == 1 || c == 3) l.p[2] = 0; l.p[c] = i; if (c == 3) l.p[1] = 1; pon(l, (i - (n - 1) * .5f) * (c == 4 ? 1.15f : c == 0 ? 1.1f : .62f), 0, c == 4 ? .5f : 3.1416f - .35f); } foto(a[0] + "/ropa" + c + ".png", c == 4 ? 6.4f : c == 0 ? 3.4f : 5.0f, c == 4 ? 1.2f : c == 0 ? 1.1f : 1.62f, c == 0 ? .75f : c == 4 ? .5f : (n > 9 ? .52f : .40f)); }
        if (q < 0 || q == 1) for (int k = 0; k < 2; k++) { suelo(); for (int i = 0; i < 6; i++) { Vestuario.Look l = new Vestuario.Look(); l.p[5] = k * 6 + i; if (k == 1 && i > 3) { l.c[0] = i == 4 ? 13 : 5; } if (k == 1 && i == 3) l.c[0] = 13; l.c[1] = i % 2 == 0 ? 2 : 7; pon(l, (i - 2.5f) * 1.12f, 0, 3.1416f - .3f); } foto(a[0] + "/traje" + k + ".png", 5.4f, 1.1f, .62f); }
        if (q < 0 || q == 2) { suelo(); String[] d = Directores.modelos(); for (int i = 0; i < d.length; i++) { Reparto.Ficha f = Reparto.ficha(d[i]); Piel.Dibujo t = new Piel.Dibujo(); t.piel = r.piel(f.piel); t.pal = Reparto.colores(f, 3); t.pattern = f.dibujo; pose(t, (i - 2.5f) * 1.12f, 0, 3.1416f - .3f); } foto(a[0] + "/directores.png", 5.4f, 1.1f, .62f); }
        if (q == 3) { suelo(); Vestuario.Look l = new Vestuario.Look(); l.p[4] = 1; Piel.Dibujo d = pon(l, -8, 0, -1.5708f); for (int i = 0; i < 60; i++) { r.time = i / 60f; r.begin(); pose(d, -8 + i * .133f, 0, -1.5708f); r.cam.pos.set(0, 1.3f, 3.6f); r.cam.lookAt(new V(0, 1, 0)); r.render(null); } Sin.save(a[0] + "/capa.png"); }
    }
}
