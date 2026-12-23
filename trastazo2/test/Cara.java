import juego.*;
import wallop.anim.*;
import wallop.gfx.*;
import wallop.math.*;

/** Close-ups: faces with every expression, hands and clothes. Args: folder [what: caras gente manos ropa] */
public class Cara {
    static Renderer r; static final Pose p = new Pose();
    static Piel.Dibujo pon(Object quien, float x, float yaw, float[] face, float[] pose) {
        Piel.Dibujo d = new Piel.Dibujo(); if (quien instanceof Vestuario.Look) Vestuario.viste(d, r, (Vestuario.Look) quien); else { Reparto.Ficha f = Reparto.ficha((String) quien); d.piel = r.piel(f.piel); d.pal = Reparto.colores(f, 3); d.pattern = f.dibujo; }
        if (pose != null) System.arraycopy(pose, 0, p.a, 0, Pose.N); else Gestos.quieto(p.a, 1, 1); p.solve(); p.root.set(x, 0, 0); p.rot.axis(0, 1, 0, yaw); p.place(true); p.skin(d.bones); d.x = p.pos[0].x; d.y = p.pos[0].y; d.z = p.pos[0].z; if (face != null) System.arraycopy(face, 0, d.face, 0, 8); r.chars.add(d); return d;
    }
    static void suelo() { r.statics = new Lote(); r.statics.add(Mallas.CAJA, 0, -1, 0, 0, 0, 0, 1, 60, 1, 60, 0, Mat.HORMIGON, 1, 1, 1, 1, 0, 0, 0, 0); r.statics.add(Mallas.CAJA, 0, 2, -3, 0, 0, 0, 1, 8, 2, .2f, 0, Mat.ADOBE, .8f, .75f, .65f, 1, 0, 0, 0, 0); r.begin(); }
    static void foto(String f, float x, float y, float z, float ax, float ay, float fov) { r.cam.pos.set(x, y, z); r.cam.fov = fov; r.cam.near = .02f; r.cam.lookAt(new V(ax, ay, 0)); r.render(null); r.render(null); Sin.save(f); }
    static Vestuario.Look sin(int cuerpo, int pelo, int piel) { Vestuario.Look l = new Vestuario.Look(); l.p[0] = cuerpo; l.p[1] = pelo; l.p[2] = 0; l.p[3] = 0; if (piel >= 0) l.c[4] = piel; return l; }
    public static void main(String[] a) throws Exception {
        Sin.open(1600, 900); Rebote.espera = true; r = new Renderer(); r.quality = 2; r.w = 1600; r.h = 900; r.target = Sin.fbo; r.init(); r.env.sunYaw = .6f; r.env.sunPitch = .75f; String q = a.length > 1 ? a[1] : "caras gente manos ropa"; float pi = 3.1416f;
        // blink, mouth, smile, brow (anger +, fear -) / brows up, wide eyes, look x, look y
        float[][] e = {{0, 0, .45f, 0, 0, 0, 0, 0}, {0, .6f, 1.2f, 0, .5f, 0, 0, 0}, {0, 1, -.6f, -.8f, .9f, 1, 0, 0}, {0, .55f, -.3f, 1, -.4f, 0, .006f, 0}, {1, .25f, -.6f, -.8f, .1f, 0, 0, 0}};
        if (q.contains("caras")) { suelo(); for (int i = 0; i < 5; i++) pon(sin(i == 3 ? 1 : (i == 4 ? 2 : 0), i == 4 ? 4 : (i == 1 ? 1 : 1 + i), i), (i - 2) * .40f, pi - (i - 2) * .10f - (i == 2 ? 0 : .25f), e[i], null); foto(a[0] + "/caras.png", 0, 1.62f, 2.6f, 0, 1.56f, .40f);
            suelo(); for (int i = 0; i < 3; i++) pon(sin(i, i == 2 ? 3 : 1, i * 2), (i - 1) * .52f, pi + (i - 1) * .8f, e[i == 1 ? 0 : 1], null); foto(a[0] + "/perfil.png", 0, 1.64f, 1.9f, 0, 1.58f, .40f); }
        if (q.contains("gente")) { suelo(); String[] g = {"vaquero", "aldeana", "pirata", "oficinista", "punk"}; for (int i = 0; i < 5; i++) pon(g[i], (i - 2) * .46f, pi - (i - 2) * .12f - .2f, e[i == 4 ? 3 : 0], null); foto(a[0] + "/gente.png", 0, 1.62f, 2.9f, 0, 1.55f, .42f);
            suelo(); String[] d = Directores.modelos(); for (int i = 0; i < 6; i++) pon(d[i], (i - 2.5f) * .44f, pi - (i - 2) * .12f - .2f, e[i % 2], null); foto(a[0] + "/dires.png", 0, 1.62f, 3.1f, 0, 1.55f, .44f); }
        if (q.contains("manos")) { suelo(); for (int i = 0; i < 4; i++) { float[] b = new float[Pose.N]; Gestos.quieto(b, 1, 1); if (i == 0) Gestos.arm(b, Pose.BD, 1.5f, .1f, 0, 1.2f, 0); if (i == 1) Gestos.guardia(b, 0); if (i == 2) Gestos.susto(b, .1f, 4, 1); if (i == 3) Gestos.saludo(b, 0); pon(i % 2 == 0 ? "aldeano" : sin(0, 1, 0), (i - 1.5f) * .85f, pi - .5f, i == 1 ? e[3] : (i == 2 ? e[2] : e[0]), b); } foto(a[0] + "/manos.png", 0, 1.5f, 3.1f, 0, 1.42f, .62f); }
        if (q.contains("ropa")) { suelo(); for (int i = 0; i < 5; i++) { float[] b = new float[Pose.N]; if (i == 0) Gestos.quieto(b, 1, 1); if (i == 1) Gestos.andar(b, .15f, 6); if (i == 2) Gestos.agachado(b, 1); if (i == 3) Gestos.guardia(b, 0); if (i == 4) Gestos.sentado(b, 0); pon(i == 1 ? "oficinista" : i == 3 ? "vaquero" : new Vestuario.Look(), (i - 2) * .95f, pi - .6f, e[0], b); } foto(a[0] + "/telas.png", 0, 1.2f, 4.4f, 0, .98f, .58f); }
    }
}
