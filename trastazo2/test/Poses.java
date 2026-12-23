import wallop.anim.*;
import wallop.gfx.*;
import wallop.math.*;
import wallop.phys.*;

/** Contact sheet of the moves, and a ragdoll thrown down some stairs. */
public class Poses {
    static Renderer r;
    static Piel.Dibujo draw(Pose p, String who, int pat) { Piel.Dibujo d = new Piel.Dibujo(); d.piel = r.piel(who); p.skin(d.bones); d.x = p.pos[0].x; d.y = p.pos[0].y; d.z = p.pos[0].z; Muestra.pal(d, 0); d.pattern = pat; d.face[2] = .6f; r.chars.add(d); return d; }
    public static void main(String[] a) throws Exception {
        Sin.open(1500, 800); r = new Renderer(); r.w = 1500; r.h = 800; r.target = Sin.fbo; r.init(); Chispas fx = new Chispas();
        r.statics.add(Mallas.CAJA, 0, -1, 0, 0, 0, 0, 1, 60, 1, 60, 0, Mat.HORMIGON, 1, 1, 1, 1, 0, 0, 0, 0);
        Pose p = new Pose(); int k = 0; r.begin();
        for (int row = 0; row < 3; row++) for (int i = 0; i < 10; i++, k++) {
            float[] q = p.a;
            if (k == 0) Gestos.quieto(q, 1, 1); else if (k < 5) Gestos.andar(q, (k - 1) / 4f, 1.4f); else if (k < 10) Gestos.andar(q, (k - 5) / 5f, 6f);
            else if (k == 10) Gestos.salto(q, 5, 1); else if (k == 11) Gestos.salto(q, -8, 1); else if (k < 15) { Gestos.quieto(q, 0, 0); Gestos.golpe(q, 0, new float[]{.2f, .42f, .7f}[k - 12]); } else if (k == 15) { Gestos.quieto(q, 0, 0); Gestos.golpe(q, 1, .42f); } else if (k == 16) { Gestos.quieto(q, 0, 0); Gestos.golpe(q, 2, .42f); } else if (k == 17) Gestos.guardia(q, 0); else if (k == 18) { Gestos.quieto(q, 0, 0); Gestos.llevar(q, 1, 0); } else if (k == 19) Gestos.conducir(q, 0);
            else if (k == 20) Gestos.plancha(q); else if (k == 21) Gestos.bola(q); else if (k == 22) Gestos.susto(q, .2f, 5, 1); else if (k == 23) Gestos.ganar(q, .3f); else if (k == 24) Gestos.saludo(q, 0); else if (k == 25) Gestos.baile(q, .4f); else if (k == 26) Gestos.megafono(q, 1); else if (k == 27) Gestos.sentado(q, 0); else if (k == 28) Gestos.levantarse(q, .3f, true); else Gestos.levantarse(q, .3f, false);
            p.solve(); p.root.set((i - 4.5f) * 1.15f, 0, (row - 1) * 2.3f); p.rot.axis(0, 1, 0, 2.2f); p.place(k != 19 && k != 27 && k != 20); draw(p, k % 7 == 3 ? "vaquero" : "cuerpo1", 1);
        }
        r.cam.pos.set(0, 5.2f, 9.6f); r.cam.fov = .78f; r.cam.lookAt(new V(0, .5f, .2f)); r.render(fx); Sin.save(a[0] + "/poses.png");

        // stairs
        World w = new World(); w.add(new Body(Body.STATIC).add(Shape.box(60, 1, 60)).at(0, -1, 0).build()); r.statics = new Lote(); r.statics.add(Mallas.CAJA, 0, -1, 0, 0, 0, 0, 1, 60, 1, 60, 0, Mat.LOSA, 1, 1, 1, 1, 0, 0, 0, 0);
        for (int i = 0; i < 9; i++) { float h = (9 - i) * .14f; w.add(new Body(Body.STATIC).add(Shape.box(.2f, h, 1.4f)).at(-3 + i * .4f, h, 0).build()); r.statics.add(Mallas.CAJA, -3 + i * .4f, h, 0, 0, 0, 0, 1, .2f, h, 1.4f, .02f, Mat.PIEDRA, 1, 1, 1, 1, 0, i, 0, 0); }
        Gestos.andar(p.a, .1f, 5); p.solve(); p.root.set(-3.1f, 2.55f, 0); p.rot.axis(0, 1, 0, -1.5708f); p.place(true); Muneco m = new Muneco(w, "yo", 2, -1); m.start(p, new V(3.4f, 1.6f, 0), new V(0, 0, -2)); Pose tgt = new Pose(); Gestos.plancha(tgt.a); tgt.solve();
        r.begin(); Pose o = new Pose();
        long t0 = System.nanoTime(); float worst = 0;
        for (int i = 0; i < 240; i++) {
            m.aim(tgt, i < 14 ? 1 : .12f); w.step(1 / 60f);
            for (int h : new int[]{1, 2, 3, 4, 6, 7, 9, 10, 11, 12, 13, 14}) { Joint j = m.j[h]; worst = Math.max(worst, j.a.toWorld(j.la.x, j.la.y, j.la.z, new V()).dist(j.b.toWorld(j.lb.x, j.lb.y, j.lb.z, new V()))); }
            if (i == 0 || i == 16 || i == 30 || i == 44 || i == 60 || i == 239) { m.read(o, 1); draw(o, "cuerpo1", 1); }
        }
        System.out.println("240 pasos " + (System.nanoTime() - t0) / 1000000 + " ms, separacion maxima " + worst + ", dormido " + m.asleep());
        r.cam.pos.set(-.6f, 2.0f, 6.8f); r.cam.fov = .8f; r.cam.lookAt(new V(-.6f, .9f, 0)); r.render(fx); Sin.save(a[0] + "/escalera.png");
    }
}
